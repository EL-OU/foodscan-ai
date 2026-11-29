package com.foodscan.ai.data.remote

import kotlinx.serialization.json.JsonObject
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query
import retrofit2.http.QueryMap

/**
 * Open Food Facts public API (https://openfoodfacts.github.io/openfoodfacts-server/api/).
 * Rate limits: 100 product reads/min, 10 searches/min — the repository caches accordingly.
 */
interface OpenFoodFactsApi {

    @GET("api/v2/product/{code}")
    suspend fun product(
        @Path("code") code: String,
        @Query("fields") fields: String = PRODUCT_FIELDS,
    ): Response<JsonObject>

    /** Full-text search (v2 does not support text search, so the legacy endpoint is used). */
    @GET("cgi/search.pl")
    suspend fun searchByName(
        @Query("search_terms") terms: String,
        @Query("page") page: Int = 1,
        @Query("page_size") pageSize: Int = 24,
        @Query("search_simple") simple: Int = 1,
        @Query("action") action: String = "process",
        @Query("json") json: Int = 1,
        @Query("fields") fields: String = LIST_FIELDS,
    ): JsonObject

    /** Structured search by tags, e.g. categories_tags_en=breakfast-cereals&labels_tags=en:no-gluten */
    @GET("api/v2/search")
    suspend fun search(
        @QueryMap filters: Map<String, String>,
        @Query("page") page: Int = 1,
        @Query("page_size") pageSize: Int = 24,
        @Query("fields") fields: String = LIST_FIELDS,
    ): JsonObject

    companion object {
        const val BASE_URL = "https://world.openfoodfacts.org/"

        private const val COMMON = "code,product_name,product_name_en,product_name_fr,product_name_es,product_name_ar," +
            "generic_name,brands,quantity,image_front_url,image_front_small_url,image_url,labels_tags,allergens_tags," +
            "traces_tags,categories_tags,ingredients_text,ingredients_text_en,ingredients_text_fr,ingredients_text_es," +
            "ingredients_text_ar,nutriments,nutrition_grades,nova_group,additives_tags,ingredients_analysis_tags"

        const val PRODUCT_FIELDS = "$COMMON,ingredients,image_ingredients_url,image_nutrition_url,last_modified_t,lang"
        const val LIST_FIELDS = COMMON
    }
}
