package com.foodscan.ai.data

import com.foodscan.ai.data.local.CachedProductEntity
import com.foodscan.ai.data.local.FavoriteEntity
import com.foodscan.ai.data.local.HistoryEntity
import com.foodscan.ai.data.local.ProductDao
import com.foodscan.ai.data.local.ShoppingItemEntity
import com.foodscan.ai.data.remote.OffParser
import com.foodscan.ai.data.remote.OpenFoodFactsApi
import com.foodscan.ai.domain.analysis.GlutenAnalyzer
import com.foodscan.ai.domain.analysis.HealthScorer
import com.foodscan.ai.domain.model.GlutenStatus
import com.foodscan.ai.domain.model.Product
import com.foodscan.ai.domain.model.ProductReport
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import retrofit2.HttpException
import java.io.IOException
import java.util.Locale

sealed interface ProductResult {
    data class Found(val product: Product, val fromCache: Boolean, val offline: Boolean) : ProductResult
    data object NotFound : ProductResult
    data class Failure(val kind: FailureKind) : ProductResult
}

enum class FailureKind { NO_CONNECTION, SERVER, RATE_LIMITED, UNKNOWN }

sealed interface ListResult {
    data class Ok(val products: List<Product>) : ListResult
    data class Failure(val kind: FailureKind) : ListResult
}

/** Catalog categories (Open Food Facts English category tags). */
enum class FoodCategory(val tag: String) {
    BREAKFAST_CEREALS("breakfast-cereals"),
    BREADS("breads"),
    PASTAS("pastas"),
    BISCUITS("biscuits"),
    SNACKS("salty-snacks"),
    CHOCOLATES("chocolates"),
    DAIRIES("dairies"),
    BEVERAGES("beverages"),
    SAUCES("sauces"),
    FLOURS("flours"),
    PLANT_MILKS("plant-based-milk-alternatives"),
    FROZEN("frozen-foods"),
}

class ProductRepository(
    private val api: OpenFoodFactsApi,
    private val dao: ProductDao,
    private val json: Json,
) {
    private val lang: String get() = Locale.getDefault().language.takeIf { it in setOf("en", "fr", "ar", "es") } ?: "en"

    /** Small in-memory cache for searches (OFF allows only 10 searches per minute). */
    private val searchCache = object : LinkedHashMap<String, Pair<Long, List<Product>>>(32, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Pair<Long, List<Product>>>) = size > 40
    }
    private val searchMutex = Mutex()

    suspend fun getProduct(code: String, forceRefresh: Boolean = false): ProductResult = withContext(Dispatchers.IO) {
        val cached = dao.cached(code)
        val cachedProduct = cached?.let { decode(it.json) }
        if (!forceRefresh && cached != null && cachedProduct != null && System.currentTimeMillis() - cached.fetchedAt < FRESH_MS) {
            return@withContext ProductResult.Found(cachedProduct, fromCache = true, offline = false)
        }
        try {
            val response = api.product(code)
            val body = response.body()
            when {
                response.code() == 404 -> ProductResult.NotFound
                response.code() == 429 -> cachedProduct?.let { ProductResult.Found(it, true, true) }
                    ?: ProductResult.Failure(FailureKind.RATE_LIMITED)
                !response.isSuccessful || body == null -> cachedProduct?.let { ProductResult.Found(it, true, true) }
                    ?: ProductResult.Failure(FailureKind.SERVER)
                body["status"]?.toString()?.trim('"') == "0" || body["product"] == null -> ProductResult.NotFound
                else -> {
                    val product = OffParser.parseProduct(body["product"] as kotlinx.serialization.json.JsonObject, code, lang)
                    dao.cache(CachedProductEntity(code, json.encodeToString(Product.serializer(), product), System.currentTimeMillis()))
                    ProductResult.Found(product, fromCache = false, offline = false)
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: IOException) {
            cachedProduct?.let { ProductResult.Found(it, fromCache = true, offline = true) }
                ?: ProductResult.Failure(FailureKind.NO_CONNECTION)
        } catch (e: Exception) {
            cachedProduct?.let { ProductResult.Found(it, fromCache = true, offline = true) }
                ?: ProductResult.Failure(FailureKind.UNKNOWN)
        }
    }

    suspend fun cachedProduct(code: String): Product? = withContext(Dispatchers.IO) { dao.cached(code)?.let { decode(it.json) } }

    private fun decode(text: String): Product? = runCatching { json.decodeFromString(Product.serializer(), text) }.getOrNull()

    suspend fun searchByName(query: String, page: Int = 1): ListResult =
        cachedSearch("name:$query:$page") { OffParser.parseList(api.searchByName(query, page), lang) }

    suspend fun searchCatalog(category: FoodCategory?, glutenFreeOnly: Boolean, page: Int = 1): ListResult {
        val filters = buildMap {
            category?.let { put("categories_tags_en", it.tag) }
            if (glutenFreeOnly) put("labels_tags", "en:no-gluten")
            put("sort_by", "popularity_key")
        }
        return cachedSearch("cat:${category?.tag}:$glutenFreeOnly:$page") {
            OffParser.parseList(api.search(filters, page), lang)
        }
    }

    /**
     * Better options from the same (most specific) category: gluten-free when the scanned product
     * has a gluten issue, otherwise a higher health score. Every candidate is analysed locally with
     * the same rules — nothing is claimed without data.
     */
    suspend fun alternatives(report: ProductReport): ListResult {
        val categories = report.product.categoriesTags.filter { it.startsWith("en:") }
        if (categories.isEmpty()) return ListResult.Ok(emptyList())
        val glutenIssue = report.gluten.status != GlutenStatus.GLUTEN_FREE
        val baseScore = report.health.score ?: 0
        for (cat in categories.takeLast(3).reversed()) {
            val filters = buildMap {
                put("categories_tags", cat)
                if (glutenIssue) put("labels_tags", "en:no-gluten")
                put("sort_by", "popularity_key")
            }
            val res = cachedSearch("alt:$cat:$glutenIssue") { OffParser.parseList(api.search(filters, 1, 40), lang) }
            if (res is ListResult.Failure) return res
            val candidates = (res as ListResult.Ok).products
                .filter { it.barcode != report.product.barcode }
                .map { it to (GlutenAnalyzer.analyze(it).status to HealthScorer.score(it).score) }
                .filter { (_, a) ->
                    val (status, score) = a
                    if (glutenIssue) status == GlutenStatus.GLUTEN_FREE && (score == null || score >= baseScore - 10)
                    else score != null && score > baseScore
                }
                .sortedByDescending { it.second.second ?: -1 }
                .map { it.first }
                .take(8)
            if (candidates.size >= 2 || cat == categories.takeLast(3).first()) return ListResult.Ok(candidates)
        }
        return ListResult.Ok(emptyList())
    }

    private suspend fun cachedSearch(key: String, block: suspend () -> List<Product>): ListResult = withContext(Dispatchers.IO) {
        searchMutex.withLock {
            searchCache[key]?.let { (t, list) -> if (System.currentTimeMillis() - t < SEARCH_TTL_MS) return@withContext ListResult.Ok(list) }
        }
        try {
            val list = block()
            searchMutex.withLock { searchCache[key] = System.currentTimeMillis() to list }
            ListResult.Ok(list)
        } catch (e: CancellationException) {
            throw e
        } catch (e: IOException) {
            ListResult.Failure(FailureKind.NO_CONNECTION)
        } catch (e: HttpException) {
            ListResult.Failure(if (e.code() == 429) FailureKind.RATE_LIMITED else FailureKind.SERVER)
        } catch (e: Exception) {
            ListResult.Failure(FailureKind.UNKNOWN)
        }
    }

    // ------------------------------------------------------------------ history & lists

    fun history(): Flow<List<HistoryEntity>> = dao.history()
    fun favorites(): Flow<List<FavoriteEntity>> = dao.favorites()
    fun isFavorite(code: String): Flow<Boolean> = dao.isFavorite(code)
    fun shoppingItems(): Flow<List<ShoppingItemEntity>> = dao.shoppingItems()

    suspend fun recordScan(report: ProductReport) = withContext(Dispatchers.IO) {
        val p = report.product
        val previous = dao.historyItem(p.barcode)
        dao.upsertHistory(
            HistoryEntity(
                barcode = p.barcode, name = p.name, brand = p.brand, imageUrl = p.imageUrl,
                glutenStatus = report.gluten.status.name, healthScore = report.health.score,
                hasConflict = report.conflicts.isNotEmpty(), scannedAt = System.currentTimeMillis(),
                scanCount = (previous?.scanCount ?: 0) + 1,
            ),
        )
        dao.prune(System.currentTimeMillis() - PRUNE_MS)
    }

    suspend fun setFavorite(report: ProductReport, favorite: Boolean) = withContext(Dispatchers.IO) {
        val p = report.product
        if (favorite) {
            dao.addFavorite(FavoriteEntity(p.barcode, p.name, p.brand, p.imageUrl, report.gluten.status.name, report.health.score, System.currentTimeMillis()))
        } else {
            dao.removeFavorite(p.barcode)
        }
    }

    suspend fun deleteHistory(code: String) = withContext(Dispatchers.IO) { dao.deleteHistory(code) }
    suspend fun clearHistory() = withContext(Dispatchers.IO) { dao.clearHistory() }

    suspend fun addToShoppingList(name: String, barcode: String? = null, gluten: GlutenStatus? = null) =
        withContext(Dispatchers.IO) { dao.addShoppingItem(ShoppingItemEntity(name = name, barcode = barcode, glutenStatus = gluten?.name)) }

    suspend fun setChecked(id: Long, checked: Boolean) = withContext(Dispatchers.IO) { dao.setChecked(id, checked) }
    suspend fun deleteShoppingItem(id: Long) = withContext(Dispatchers.IO) { dao.deleteShoppingItem(id) }
    suspend fun clearChecked() = withContext(Dispatchers.IO) { dao.clearChecked() }

    companion object {
        private const val FRESH_MS = 24L * 60 * 60 * 1000
        private const val SEARCH_TTL_MS = 10L * 60 * 1000
        private const val PRUNE_MS = 60L * 24 * 60 * 60 * 1000
    }
}
