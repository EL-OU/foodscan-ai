package com.foodscan.ai.domain.analysis

import com.foodscan.ai.domain.model.HealthGrade
import com.foodscan.ai.domain.model.HealthScore
import com.foodscan.ai.domain.model.InsightType
import com.foodscan.ai.domain.model.NutrientInsight
import com.foodscan.ai.domain.model.Product
import kotlin.math.roundToInt

/**
 * Transparent 0–100 health score.
 *
 * 1. Nutritional points per 100 g/ml, using the published Nutri-Score (2017) point tables:
 *    unfavourable = energy + sugars + saturated fat + sodium (0–40),
 *    favourable   = fibre + protein (0–10). raw = unfavourable − favourable (−10…40).
 * 2. raw is mapped to 0–100 so that Nutri-Score A ≈ Excellent, B ≈ Good, C ≈ Good/Moderate,
 *    D ≈ Moderate/Poor, E ≈ Poor/Very poor.
 * 3. Small, explained deductions: ultra-processed (NOVA 4) −5, and −3 per additive under
 *    regulatory review (max −9). No deduction for additives that are simply approved.
 *
 * If energy, sugars, saturated fat or salt is missing the score is NOT computed.
 */
object HealthScorer {

    private val energyFood = doubleArrayOf(335.0, 670.0, 1005.0, 1340.0, 1675.0, 2010.0, 2345.0, 2680.0, 3015.0, 3350.0)
    private val sugarsFood = doubleArrayOf(4.5, 9.0, 13.5, 18.0, 22.5, 27.0, 31.0, 36.0, 40.0, 45.0)
    private val energyDrink = doubleArrayOf(0.0, 30.0, 60.0, 90.0, 120.0, 150.0, 180.0, 210.0, 240.0, 270.0)
    private val sugarsDrink = doubleArrayOf(0.0, 1.5, 3.0, 4.5, 6.0, 7.5, 9.0, 10.5, 12.0, 13.5)
    private val satFat = doubleArrayOf(1.0, 2.0, 3.0, 4.0, 5.0, 6.0, 7.0, 8.0, 9.0, 10.0)
    private val sodiumMg = doubleArrayOf(90.0, 180.0, 270.0, 360.0, 450.0, 540.0, 630.0, 720.0, 810.0, 900.0)
    private val fiber = doubleArrayOf(0.9, 1.9, 2.8, 3.7, 4.7)
    private val protein = doubleArrayOf(1.6, 3.2, 4.8, 6.4, 8.0)

    /** (raw points, score) anchors for the piecewise-linear mapping. */
    private val curve = listOf(-15.0 to 100.0, -1.0 to 80.0, 2.0 to 68.0, 10.0 to 48.0, 18.0 to 30.0, 30.0 to 8.0, 40.0 to 0.0)

    private fun points(value: Double, thresholds: DoubleArray): Int = thresholds.count { value > it }

    fun mapRawToScore(raw: Int): Int {
        val x = raw.toDouble().coerceIn(curve.first().first, curve.last().first)
        for (i in 0 until curve.size - 1) {
            val (x0, y0) = curve[i]
            val (x1, y1) = curve[i + 1]
            if (x <= x1) return (y0 + (x - x0) / (x1 - x0) * (y1 - y0)).roundToInt()
        }
        return 0
    }

    fun score(product: Product): HealthScore {
        val n = product.nutriments
        val drink = product.isBeverage
        val missing = buildList {
            if (n?.energyKjResolved == null) add("energy")
            if (n?.sugars == null) add("sugars")
            if (n?.saturatedFat == null) add("saturated_fat")
            if (n?.saltResolved == null) add("salt")
        }

        val positives = mutableListOf<NutrientInsight>()
        val negatives = mutableListOf<NutrientInsight>()

        if (n != null) {
            // Traffic-light thresholds (UK FSA front-of-pack guidance, per 100 g / 100 ml)
            n.sugars?.let {
                val high = if (drink) 11.25 else 22.5
                val low = if (drink) 2.5 else 5.0
                if (it > high) negatives += NutrientInsight(InsightType.HIGH_SUGAR, it)
                else if (it <= low) positives += NutrientInsight(InsightType.LOW_SUGAR, it)
            }
            n.addedSugars?.let { if (it > (if (drink) 5.0 else 10.0)) negatives += NutrientInsight(InsightType.HIGH_ADDED_SUGAR, it) }
            n.fat?.let {
                val high = if (drink) 8.75 else 17.5
                val low = if (drink) 1.5 else 3.0
                if (it > high) negatives += NutrientInsight(InsightType.HIGH_FAT, it)
                else if (it <= low) positives += NutrientInsight(InsightType.LOW_FAT, it)
            }
            n.saturatedFat?.let {
                val high = if (drink) 2.5 else 5.0
                val low = if (drink) 0.75 else 1.5
                if (it > high) negatives += NutrientInsight(InsightType.HIGH_SAT_FAT, it)
                else if (it <= low) positives += NutrientInsight(InsightType.LOW_SAT_FAT, it)
            }
            n.saltResolved?.let {
                val high = if (drink) 0.75 else 1.5
                val low = if (drink) 0.3 else 0.3
                if (it > high) negatives += NutrientInsight(InsightType.HIGH_SALT, it)
                else if (it <= low) positives += NutrientInsight(InsightType.LOW_SALT, it)
            }
            n.energyKcalResolved?.let {
                if (!drink && it > 400) negatives += NutrientInsight(InsightType.HIGH_CALORIES, it, "kcal")
                if ((drink && it <= 20) || (!drink && it <= 40)) positives += NutrientInsight(InsightType.LOW_CALORIES, it, "kcal")
            }
            n.fiber?.let {
                if (it >= 6) positives += NutrientInsight(InsightType.HIGH_FIBER, it)
                else if (it >= 3) positives += NutrientInsight(InsightType.SOURCE_OF_FIBER, it)
            }
            val kcal = n.energyKcalResolved
            if (n.proteins != null && kcal != null && kcal > 0) {
                val share = n.proteins * 4 / kcal // EU claims: ≥12 % "source", ≥20 % "high"
                if (share >= 0.20) positives += NutrientInsight(InsightType.HIGH_PROTEIN, n.proteins)
                else if (share >= 0.12) positives += NutrientInsight(InsightType.SOURCE_OF_PROTEIN, n.proteins)
            }
        }

        // Processing & additives
        var processingPenalty = 0
        when (product.novaGroup) {
            4 -> { negatives += NutrientInsight(InsightType.ULTRA_PROCESSED, 4.0, ""); processingPenalty = 5 }
            1 -> positives += NutrientInsight(InsightType.MINIMALLY_PROCESSED, 1.0, "")
        }
        val additiveCodes = AdditiveCodes.fromProduct(product)
        val underReview = additiveCodes.filter { it in AdditiveCodes.underRegulatoryReview }
        val additivePenalty = minOf(9, underReview.size * 3)
        if (underReview.isNotEmpty()) negatives += NutrientInsight(InsightType.ADDITIVES_UNDER_REVIEW, underReview.size.toDouble(), "")
        if (additiveCodes.any { AdditiveCodes.isSweetener(it) } || IngredientKnowledgeBase.mentionsSweetener(product)) {
            negatives += NutrientInsight(InsightType.CONTAINS_SWEETENERS, null, "")
        }
        if (additiveCodes.any { AdditiveCodes.isPreservative(it) }) {
            negatives += NutrientInsight(InsightType.CONTAINS_PRESERVATIVES, null, "")
        }

        if (missing.isNotEmpty() || n == null) {
            return HealthScore(null, null, positives, negatives, missing, null, processingPenalty, additivePenalty)
        }

        val unfavourable = points(n.energyKjResolved!!, if (drink) energyDrink else energyFood) +
            points(n.sugars!!, if (drink) sugarsDrink else sugarsFood) +
            points(n.saturatedFat!!, satFat) +
            points(n.sodiumMgResolved!!, sodiumMg)
        val favourable = (n.fiber?.let { points(it, fiber) } ?: 0) + (n.proteins?.let { points(it, protein) } ?: 0)
        val raw = unfavourable - favourable
        val score = (mapRawToScore(raw) - processingPenalty - additivePenalty).coerceIn(0, 100)
        return HealthScore(score, HealthGrade.of(score), positives, negatives, emptyList(), raw, processingPenalty, additivePenalty)
    }
}

/** E-number helpers. */
object AdditiveCodes {
    private val eRegex = Regex("(?<![\\p{L}\\d])e\\s?-?(\\d{3,4}[a-z]?)(?![\\d])")

    /**
     * Additives on which regulators have acted or issued specific warnings:
     *  - E171 titanium dioxide: no longer authorised in the EU since 2022 (EFSA 2021 could not rule out genotoxicity).
     *  - E249–E252 nitrites/nitrates: EFSA 2017 confirmed ADIs but flagged nitrosamine formation.
     *  - E102, E104, E110, E122, E124, E129: EU-mandated warning on possible effects on children's attention.
     *  - E320 BHA: IARC Group 2B; EFSA ADI in place.
     */
    val underRegulatoryReview = setOf("e171", "e249", "e250", "e251", "e252", "e102", "e104", "e110", "e122", "e124", "e129", "e320")

    fun isSweetener(code: String): Boolean {
        val n = code.removePrefix("e").takeWhile { it.isDigit() }.toIntOrNull() ?: return false
        return n in 950..969 || n in setOf(420, 421, 953, 965, 966, 967, 968)
    }

    fun isPreservative(code: String): Boolean {
        val n = code.removePrefix("e").takeWhile { it.isDigit() }.toIntOrNull() ?: return false
        return n in 200..299
    }

    /** Codes like "e330" from OFF additive tags ("en:e330") and from free text ("E-330", "e 330"). */
    fun fromProduct(product: Product): Set<String> {
        val fromTags = product.additivesTags.mapNotNull { tag ->
            tag.substringAfter(':').lowercase().takeIf { it.matches(Regex("e\\d{3,4}[a-z]*")) }
        }
        val text = TextTools.normalize(product.ingredientsText.orEmpty())
        val fromText = eRegex.findAll(text).map { "e" + it.groupValues[1] }
        return (fromTags + fromText).map { it.replace(Regex("[^a-z0-9]"), "") }.toSet()
    }
}
