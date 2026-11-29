package com.foodscan.ai.domain.model

import kotlinx.serialization.Serializable

/** Where the product data came from. OCR results are never treated as verified. */
@Serializable
enum class DataSource { OPEN_FOOD_FACTS, OCR }

/**
 * A food product as reported by the data source. Every field is nullable/empty when the
 * source does not provide it: the app never fills gaps with invented values.
 */
@Serializable
data class Product(
    val barcode: String,
    val name: String? = null,
    val brand: String? = null,
    val quantity: String? = null,
    val imageUrl: String? = null,
    val ingredientsImageUrl: String? = null,
    val nutritionImageUrl: String? = null,
    val ingredientsText: String? = null,
    val ingredients: List<ProductIngredient> = emptyList(),
    val allergensTags: List<String> = emptyList(),
    val tracesTags: List<String> = emptyList(),
    val labelsTags: List<String> = emptyList(),
    val categoriesTags: List<String> = emptyList(),
    val additivesTags: List<String> = emptyList(),
    val ingredientsAnalysisTags: List<String> = emptyList(),
    val nutriments: Nutriments? = null,
    val nutriscoreGrade: String? = null,
    val novaGroup: Int? = null,
    val lastModifiedEpochSec: Long? = null,
    val source: DataSource = DataSource.OPEN_FOOD_FACTS,
) {
    val isBeverage: Boolean
        get() = "en:beverages" in categoriesTags && "en:dairies" !in categoriesTags

    val hasIngredientData: Boolean
        get() = !ingredientsText.isNullOrBlank() || ingredients.isNotEmpty()

    val displayName: String get() = name?.takeIf { it.isNotBlank() } ?: barcode
}

@Serializable
data class ProductIngredient(
    val id: String? = null,
    val text: String,
    val percent: Double? = null,
    val vegan: String? = null,
    val vegetarian: String? = null,
    val fromPalmOil: String? = null,
)

/** Values per 100 g (or 100 ml for beverages). Null = not provided by the source. */
@Serializable
data class Nutriments(
    val energyKcal: Double? = null,
    val energyKj: Double? = null,
    val fat: Double? = null,
    val saturatedFat: Double? = null,
    val carbohydrates: Double? = null,
    val sugars: Double? = null,
    val addedSugars: Double? = null,
    val fiber: Double? = null,
    val proteins: Double? = null,
    val salt: Double? = null,
    val sodium: Double? = null,
) {
    val energyKjResolved: Double? get() = energyKj ?: energyKcal?.let { it * 4.184 }
    val energyKcalResolved: Double? get() = energyKcal ?: energyKj?.let { it / 4.184 }
    val saltResolved: Double? get() = salt ?: sodium?.let { it * 2.5 }
    val sodiumMgResolved: Double? get() = sodium?.let { it * 1000 } ?: salt?.let { it * 400 }

    val isEmpty: Boolean
        get() = listOf(energyKcal, energyKj, fat, saturatedFat, carbohydrates, sugars, fiber, proteins, salt, sodium)
            .all { it == null }
}
