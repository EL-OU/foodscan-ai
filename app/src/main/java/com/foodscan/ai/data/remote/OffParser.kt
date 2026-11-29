package com.foodscan.ai.data.remote

import com.foodscan.ai.domain.model.DataSource
import com.foodscan.ai.domain.model.Nutriments
import com.foodscan.ai.domain.model.Product
import com.foodscan.ai.domain.model.ProductIngredient
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

/**
 * Defensive parser for Open Food Facts JSON. OFF is crowd-sourced, so numbers sometimes arrive as
 * strings and fields are often missing; missing values stay null rather than being guessed.
 */
object OffParser {

    private fun JsonObject.str(key: String): String? =
        (this[key] as? JsonPrimitive)?.contentOrNull?.trim()?.takeIf { it.isNotEmpty() }

    private fun JsonObject.strList(key: String): List<String> =
        (this[key] as? JsonArray)?.mapNotNull { (it as? JsonPrimitive)?.contentOrNull } ?: emptyList()

    private fun JsonElement?.num(): Double? = when (this) {
        null, JsonNull -> null
        is JsonPrimitive -> contentOrNull?.replace(',', '.')?.toDoubleOrNull()?.takeIf { it.isFinite() && it >= 0 }
        else -> null
    }

    fun parseProduct(obj: JsonObject, code: String, lang: String): Product {
        val n = obj["nutriments"] as? JsonObject
        val nutriments = n?.let {
            Nutriments(
                energyKcal = it["energy-kcal_100g"].num(),
                energyKj = it["energy-kj_100g"].num() ?: it["energy_100g"].num(),
                fat = it["fat_100g"].num(),
                saturatedFat = it["saturated-fat_100g"].num(),
                carbohydrates = it["carbohydrates_100g"].num(),
                sugars = it["sugars_100g"].num(),
                addedSugars = it["added-sugars_100g"].num(),
                fiber = it["fiber_100g"].num(),
                proteins = it["proteins_100g"].num(),
                salt = it["salt_100g"].num(),
                sodium = it["sodium_100g"].num(),
            ).takeUnless { nm -> nm.isEmpty }
        }

        val ingredients = (obj["ingredients"] as? JsonArray)?.mapNotNull { el ->
            val o = el as? JsonObject ?: return@mapNotNull null
            val text = o.str("text") ?: return@mapNotNull null
            ProductIngredient(
                id = o.str("id"),
                text = text,
                // Only the percentage printed on the label; OFF's estimates are not shown as facts.
                percent = o["percent"].num(),
                vegan = o.str("vegan"),
                vegetarian = o.str("vegetarian"),
                fromPalmOil = o.str("from_palm_oil"),
            )
        } ?: emptyList()

        val nova = obj["nova_group"].num()?.toInt()?.takeIf { it in 1..4 }

        return Product(
            barcode = obj.str("code") ?: code,
            name = obj.str("product_name_$lang") ?: obj.str("product_name") ?: obj.str("product_name_en")
                ?: obj.str("product_name_fr") ?: obj.str("generic_name"),
            brand = obj.str("brands")?.split(',')?.firstOrNull()?.trim(),
            quantity = obj.str("quantity"),
            imageUrl = obj.str("image_front_url") ?: obj.str("image_url") ?: obj.str("image_front_small_url"),
            ingredientsImageUrl = obj.str("image_ingredients_url"),
            nutritionImageUrl = obj.str("image_nutrition_url"),
            ingredientsText = obj.str("ingredients_text_$lang") ?: obj.str("ingredients_text")
                ?: obj.str("ingredients_text_en") ?: obj.str("ingredients_text_fr")
                ?: obj.str("ingredients_text_es") ?: obj.str("ingredients_text_ar"),
            ingredients = ingredients,
            allergensTags = obj.strList("allergens_tags"),
            tracesTags = obj.strList("traces_tags"),
            labelsTags = obj.strList("labels_tags"),
            categoriesTags = obj.strList("categories_tags"),
            additivesTags = obj.strList("additives_tags"),
            ingredientsAnalysisTags = obj.strList("ingredients_analysis_tags"),
            nutriments = nutriments,
            nutriscoreGrade = obj.str("nutrition_grades")?.lowercase()?.takeIf { it in setOf("a", "b", "c", "d", "e") },
            novaGroup = nova,
            lastModifiedEpochSec = obj["last_modified_t"].num()?.toLong(),
            source = DataSource.OPEN_FOOD_FACTS,
        )
    }

    fun parseList(root: JsonObject, lang: String): List<Product> =
        (root["products"] as? JsonArray)?.mapNotNull { el ->
            val o = el as? JsonObject ?: return@mapNotNull null
            val code = o.str("code") ?: return@mapNotNull null
            parseProduct(o, code, lang)
        }?.distinctBy { it.barcode } ?: emptyList()
}
