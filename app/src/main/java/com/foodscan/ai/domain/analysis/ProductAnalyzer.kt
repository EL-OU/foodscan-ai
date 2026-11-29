package com.foodscan.ai.domain.analysis

import com.foodscan.ai.domain.model.Allergen
import com.foodscan.ai.domain.model.GlutenFlag
import com.foodscan.ai.domain.model.IngredientInsight
import com.foodscan.ai.domain.model.Product
import com.foodscan.ai.domain.model.ProductReport
import com.foodscan.ai.domain.model.SafetyLevel
import com.foodscan.ai.domain.model.UserProfile

/** Runs every analyzer and assembles the report shown to the user. Pure Kotlin: unit-testable. */
object ProductAnalyzer {

    fun analyze(product: Product, profile: UserProfile): ProductReport {
        val gluten = GlutenAnalyzer.analyze(product)
        val health = HealthScorer.score(product)
        val allergens = AllergenAnalyzer.analyze(product, gluten)
        val ingredients = ingredientInsights(product)
        val conflicts = AllergenAnalyzer.conflicts(profile, product, gluten, allergens, health)
        return ProductReport(product, gluten, health, allergens, ingredients, conflicts)
    }

    fun ingredientInsights(product: Product): List<IngredientInsight> {
        val items: List<Pair<String, Double?>> = when {
            product.ingredients.isNotEmpty() -> product.ingredients.map { it.text to it.percent }
            !product.ingredientsText.isNullOrBlank() ->
                TextTools.splitIngredients(TextTools.stripPrecautionsRaw(product.ingredientsText)).map { it to null }
            else -> emptyList()
        }

        val seenAdditives = mutableSetOf<String>()
        val list = items.map { (text, percent) ->
            val cleanName = text.trim().replace(Regex("^[_*\\s]+|[_*\\s]+$"), "").replace("_", "")
            val entry = IngredientKnowledgeBase.lookup(cleanName)
            entry?.eNumber?.let { seenAdditives += it.lowercase() }
            val flag = GlutenAnalyzer.flagFor(cleanName).let { f ->
                if (f == GlutenFlag.UNKNOWN && entry != null) entry.gluten else f
            }
            val norm = TextTools.normalize(cleanName)
            val allergens = AllergenAnalyzer.keywords.filter { (_, terms) -> terms.matches(norm) }.keys.toMutableSet()
            entry?.allergens?.let { allergens += it }
            if (flag == GlutenFlag.YES) allergens += Allergen.GLUTEN
            IngredientInsight(
                name = cleanName,
                percent = percent,
                knowledgeId = entry?.id,
                whatItIs = entry?.whatItIs,
                purpose = entry?.purpose,
                safety = entry?.safety ?: SafetyLevel.UNKNOWN,
                concerns = entry?.concerns,
                gluten = flag,
                allergens = allergens,
                isAdditive = entry?.isAdditive == true || Regex("(?i)\\be\\s?-?\\d{3}").containsMatchIn(cleanName),
                needsVerification = flag == GlutenFlag.DEPENDS_ON_SOURCE || entry == null,
            )
        }

        // Additives reported by the database but not visible in the ingredient text.
        val extra = AdditiveCodes.fromProduct(product)
            .filter { it !in seenAdditives }
            .mapNotNull { IngredientKnowledgeBase.byCode(it) }
            .filter { e -> list.none { it.knowledgeId == e.id } }
            .map { e ->
                IngredientInsight(
                    name = "${e.eNumber} – ${e.aliases.first().replaceFirstChar { it.uppercase() }}",
                    percent = null, knowledgeId = e.id, whatItIs = e.whatItIs, purpose = e.purpose, safety = e.safety,
                    concerns = e.concerns, gluten = e.gluten, allergens = e.allergens, isAdditive = true,
                    needsVerification = false,
                )
            }
        return list + extra
    }
}
