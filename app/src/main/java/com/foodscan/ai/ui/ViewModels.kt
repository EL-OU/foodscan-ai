package com.foodscan.ai.ui

import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.foodscan.ai.AppContainer
import com.foodscan.ai.FoodScanApp
import com.foodscan.ai.data.FailureKind
import com.foodscan.ai.data.FoodCategory
import com.foodscan.ai.data.ListResult
import com.foodscan.ai.data.ProductResult
import com.foodscan.ai.data.local.HistoryEntity
import com.foodscan.ai.data.prefs.ThemeMode
import com.foodscan.ai.domain.analysis.ProductAnalyzer
import com.foodscan.ai.domain.model.DataSource
import com.foodscan.ai.domain.model.GlutenStatus
import com.foodscan.ai.domain.model.Product
import com.foodscan.ai.domain.model.ProductReport
import com.foodscan.ai.domain.model.UserProfile
import com.foodscan.ai.ocr.OcrService
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@Composable
inline fun <reified VM : ViewModel> appViewModel(key: String? = null, crossinline create: (AppContainer) -> VM): VM {
    val app = LocalContext.current.applicationContext as FoodScanApp
    return viewModel(key = key, factory = viewModelFactory { initializer { create(app.container) } })
}

private fun <T> kotlinx.coroutines.flow.Flow<T>.state(vm: ViewModel, initial: T): StateFlow<T> =
    stateIn(vm.viewModelScope, SharingStarted.WhileSubscribed(5_000), initial)

// ------------------------------------------------------------------------- Home

data class HomeStats(val scanned: Int, val glutenFree: Int, val avgScore: Int?, val conflicts: Int)

class HomeViewModel(c: AppContainer) : ViewModel() {
    val recent: StateFlow<List<HistoryEntity>> = c.repository.history().map { it.take(12) }.state(this, emptyList())
    val profile: StateFlow<UserProfile> = c.preferences.profile.state(this, UserProfile())
    val stats: StateFlow<HomeStats> = c.repository.history().map { list ->
        val week = System.currentTimeMillis() - 7L * 24 * 3600 * 1000
        val recentWeek = list.filter { it.scannedAt >= week }
        HomeStats(
            scanned = recentWeek.size,
            glutenFree = recentWeek.count { it.glutenStatus == GlutenStatus.GLUTEN_FREE.name },
            avgScore = recentWeek.mapNotNull { it.healthScore }.takeIf { it.isNotEmpty() }?.average()?.toInt(),
            conflicts = recentWeek.count { it.hasConflict },
        )
    }.state(this, HomeStats(0, 0, null, 0))
}

// ------------------------------------------------------------------------- Product

sealed interface ProductUiState {
    data object Loading : ProductUiState
    data class Loaded(val report: ProductReport, val fromCache: Boolean, val offline: Boolean) : ProductUiState
    data class NotFound(val barcode: String) : ProductUiState
    data class Error(val kind: FailureKind) : ProductUiState
}

sealed interface AlternativesState {
    data object Idle : AlternativesState
    data object Loading : AlternativesState
    data class Loaded(val items: List<ProductReport>) : AlternativesState
    data class Error(val kind: FailureKind) : AlternativesState
}

class ProductViewModel(private val c: AppContainer, private val barcode: String) : ViewModel() {
    private val result = MutableStateFlow<ProductResult?>(null)
    private var recorded = false

    val state: StateFlow<ProductUiState> = combine(result, c.preferences.profile) { r, profile ->
        when (r) {
            null -> ProductUiState.Loading
            is ProductResult.Found -> ProductUiState.Loaded(ProductAnalyzer.analyze(r.product, profile), r.fromCache, r.offline)
            ProductResult.NotFound -> ProductUiState.NotFound(barcode)
            is ProductResult.Failure -> ProductUiState.Error(r.kind)
        }
    }.state(this, ProductUiState.Loading)

    val isFavorite: StateFlow<Boolean> = c.repository.isFavorite(barcode).state(this, false)

    private val _alternatives = MutableStateFlow<AlternativesState>(AlternativesState.Idle)
    val alternatives: StateFlow<AlternativesState> = _alternatives.asStateFlow()

    init {
        load(false)
        viewModelScope.launch {
            val loaded = state.filterNotNull().first { it !is ProductUiState.Loading }
            if (loaded is ProductUiState.Loaded && !recorded) {
                recorded = true
                c.repository.recordScan(loaded.report)
            }
        }
    }

    fun load(force: Boolean) {
        viewModelScope.launch {
            if (force) result.value = null
            result.value = c.repository.getProduct(barcode, force)
        }
    }

    fun loadAlternatives(report: ProductReport) {
        if (_alternatives.value is AlternativesState.Loading || _alternatives.value is AlternativesState.Loaded) return
        _alternatives.value = AlternativesState.Loading
        viewModelScope.launch {
            val profile = c.preferences.profile.first()
            _alternatives.value = when (val r = c.repository.alternatives(report)) {
                is ListResult.Ok -> AlternativesState.Loaded(r.products.map { ProductAnalyzer.analyze(it, profile) })
                is ListResult.Failure -> AlternativesState.Error(r.kind)
            }
        }
    }

    fun toggleFavorite(report: ProductReport) {
        viewModelScope.launch { c.repository.setFavorite(report, !isFavorite.value) }
    }

    fun addToShoppingList(report: ProductReport) {
        viewModelScope.launch {
            c.repository.addToShoppingList(report.product.displayName, report.product.barcode, report.gluten.status)
        }
    }
}

// ------------------------------------------------------------------------- Search & catalog

sealed interface ListState {
    data object Idle : ListState
    data object Loading : ListState
    data class Loaded(val items: List<ProductReport>, val canLoadMore: Boolean, val loadingMore: Boolean = false) : ListState
    data class Error(val kind: FailureKind) : ListState
}

class SearchViewModel(private val c: AppContainer) : ViewModel() {
    private val _state = MutableStateFlow<ListState>(ListState.Idle)
    val state: StateFlow<ListState> = _state.asStateFlow()
    private var job: Job? = null

    fun search(query: String) {
        val q = query.trim()
        if (q.length < 2) return
        job?.cancel()
        _state.value = ListState.Loading
        job = viewModelScope.launch {
            val profile = c.preferences.profile.first()
            _state.value = when (val r = c.repository.searchByName(q)) {
                is ListResult.Ok -> ListState.Loaded(r.products.map { ProductAnalyzer.analyze(it, profile) }, canLoadMore = false)
                is ListResult.Failure -> ListState.Error(r.kind)
            }
        }
    }
}

class CatalogViewModel(private val c: AppContainer, glutenFreeDefault: Boolean) : ViewModel() {
    val category = MutableStateFlow<FoodCategory?>(FoodCategory.BREAKFAST_CEREALS)
    val glutenFreeOnly = MutableStateFlow(glutenFreeDefault)
    private val _state = MutableStateFlow<ListState>(ListState.Idle)
    val state: StateFlow<ListState> = _state.asStateFlow()
    private var page = 1
    private var job: Job? = null

    init { reload() }

    fun select(cat: FoodCategory?) { category.value = cat; reload() }
    fun setGlutenFree(on: Boolean) { glutenFreeOnly.value = on; reload() }

    fun reload() {
        job?.cancel()
        page = 1
        _state.value = ListState.Loading
        job = viewModelScope.launch { fetch(append = false) }
    }

    fun loadMore() {
        val s = _state.value
        if (s !is ListState.Loaded || !s.canLoadMore || s.loadingMore) return
        _state.value = s.copy(loadingMore = true)
        page++
        job = viewModelScope.launch { fetch(append = true) }
    }

    private suspend fun fetch(append: Boolean) {
        val profile = c.preferences.profile.first()
        when (val r = c.repository.searchCatalog(category.value, glutenFreeOnly.value, page)) {
            is ListResult.Ok -> {
                val reports = r.products.map { ProductAnalyzer.analyze(it, profile) }
                val previous = (_state.value as? ListState.Loaded)?.items.orEmpty().takeIf { append }.orEmpty()
                _state.value = ListState.Loaded((previous + reports).distinctBy { it.product.barcode }, canLoadMore = r.products.size >= 24)
            }
            is ListResult.Failure -> {
                val s = _state.value
                _state.value = if (append && s is ListState.Loaded) s.copy(loadingMore = false, canLoadMore = false) else ListState.Error(r.kind)
            }
        }
    }
}

// ------------------------------------------------------------------------- OCR

sealed interface OcrState {
    data object Idle : OcrState
    data object DownloadingModel : OcrState
    data object Recognizing : OcrState
    data class Text(val text: String) : OcrState
    data class Result(val text: String, val report: ProductReport) : OcrState
    data class Error(val modelDownload: Boolean) : OcrState
}

class OcrViewModel(private val c: AppContainer) : ViewModel() {
    private val _state = MutableStateFlow<OcrState>(OcrState.Idle)
    val state: StateFlow<OcrState> = _state.asStateFlow()
    val script = MutableStateFlow(OcrService.Script.LATIN)

    fun recognize(uri: Uri) {
        viewModelScope.launch {
            try {
                if (script.value == OcrService.Script.ARABIC && !c.ocr.isArabicModelReady) {
                    _state.value = OcrState.DownloadingModel
                    c.ocr.ensureArabicModel()
                }
                _state.value = OcrState.Recognizing
                val text = OcrService.cleanOcrText(c.ocr.recognize(uri, script.value))
                _state.value = OcrState.Text(text)
            } catch (e: OcrService.ModelDownloadException) {
                _state.value = OcrState.Error(modelDownload = true)
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.value = OcrState.Error(modelDownload = false)
            }
        }
    }

    fun editText(text: String) { _state.update { if (it is OcrState.Text) OcrState.Text(text) else it } }

    fun analyze(text: String) {
        viewModelScope.launch {
            val product = Product(barcode = "ocr", ingredientsText = text, source = DataSource.OCR)
            _state.value = OcrState.Result(text, ProductAnalyzer.analyze(product, c.preferences.profile.first()))
        }
    }

    fun manualText() { _state.value = OcrState.Text("") }
    fun reset() { _state.value = OcrState.Idle }
}

// ------------------------------------------------------------------------- Profile & settings

class ProfileViewModel(private val c: AppContainer) : ViewModel() {
    val profile: StateFlow<UserProfile?> = c.preferences.profile.map<UserProfile, UserProfile?> { it }.state(this, null)
    val theme: StateFlow<ThemeMode> = c.preferences.themeMode.state(this, ThemeMode.SYSTEM)

    fun update(transform: (UserProfile) -> UserProfile) {
        val current = profile.value ?: return
        viewModelScope.launch { c.preferences.saveProfile(transform(current)) }
    }

    fun setTheme(mode: ThemeMode) { viewModelScope.launch { c.preferences.setTheme(mode) } }
    fun clearHistory() { viewModelScope.launch { c.repository.clearHistory() } }
}

// ------------------------------------------------------------------------- Lists

class HistoryViewModel(private val c: AppContainer) : ViewModel() {
    val history = c.repository.history().state(this, emptyList())
    val favorites = c.repository.favorites().state(this, emptyList())
    fun delete(code: String) { viewModelScope.launch { c.repository.deleteHistory(code) } }
}

class ShoppingViewModel(private val c: AppContainer) : ViewModel() {
    val items = c.repository.shoppingItems().state(this, emptyList())
    fun add(name: String) { if (name.isNotBlank()) viewModelScope.launch { c.repository.addToShoppingList(name.trim()) } }
    fun toggle(id: Long, checked: Boolean) { viewModelScope.launch { c.repository.setChecked(id, checked) } }
    fun delete(id: Long) { viewModelScope.launch { c.repository.deleteShoppingItem(id) } }
    fun clearChecked() { viewModelScope.launch { c.repository.clearChecked() } }
}

// ------------------------------------------------------------------------- Compare

class CompareViewModel(private val c: AppContainer, first: String?) : ViewModel() {
    val history = c.repository.history().state(this, emptyList())
    private val _slots = MutableStateFlow<Pair<ProductReport?, ProductReport?>>(null to null)
    val slots: StateFlow<Pair<ProductReport?, ProductReport?>> = _slots.asStateFlow()
    val loading = MutableStateFlow(false)

    init { first?.let { pick(0, it) } }

    fun pick(slot: Int, barcode: String) {
        viewModelScope.launch {
            loading.value = true
            val product = c.repository.cachedProduct(barcode)
                ?: (c.repository.getProduct(barcode) as? ProductResult.Found)?.product
            loading.value = false
            val report = product?.let { ProductAnalyzer.analyze(it, c.preferences.profile.first()) } ?: return@launch
            _slots.update { if (slot == 0) report to it.second else it.first to report }
        }
    }
}

// ------------------------------------------------------------------------- Stats

data class Stats(
    val total: Int,
    val byGluten: Map<GlutenStatus, Int>,
    val avgScore: Int?,
    val gradeBuckets: List<Int>, // Very poor..Excellent
    val last7Days: List<Int>,    // oldest..today
    val conflicts: Int,
)

class StatsViewModel(c: AppContainer) : ViewModel() {
    val stats: StateFlow<Stats?> = c.repository.history().map { list ->
        val day = 24L * 3600 * 1000
        val startOfToday = java.util.Calendar.getInstance().apply {
            set(java.util.Calendar.HOUR_OF_DAY, 0); set(java.util.Calendar.MINUTE, 0)
            set(java.util.Calendar.SECOND, 0); set(java.util.Calendar.MILLISECOND, 0)
        }.timeInMillis
        Stats(
            total = list.size,
            byGluten = GlutenStatus.entries.associateWith { s -> list.count { it.glutenStatus == s.name } },
            avgScore = list.mapNotNull { it.healthScore }.takeIf { it.isNotEmpty() }?.average()?.toInt(),
            gradeBuckets = listOf(0..19, 20..39, 40..59, 60..79, 80..100).map { r -> list.count { it.healthScore != null && it.healthScore in r } },
            last7Days = (6 downTo 0).map { d ->
                val from = startOfToday - d * day
                list.count { it.scannedAt in from until from + day }
            },
            conflicts = list.count { it.hasConflict },
        )
    }.state(this, null)
}
