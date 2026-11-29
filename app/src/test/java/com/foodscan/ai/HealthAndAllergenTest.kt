package com.foodscan.ai

import com.foodscan.ai.domain.analysis.AllergenAnalyzer
import com.foodscan.ai.domain.analysis.BarcodeTools
import com.foodscan.ai.domain.analysis.GlutenAnalyzer
import com.foodscan.ai.domain.analysis.HealthScorer
import com.foodscan.ai.domain.analysis.ProductAnalyzer
import com.foodscan.ai.domain.analysis.TextTools
import com.foodscan.ai.domain.model.Allergen
import com.foodscan.ai.domain.model.ConflictKind
import com.foodscan.ai.domain.model.ConflictSeverity
import com.foodscan.ai.domain.model.HealthGrade
import com.foodscan.ai.domain.model.InsightType
import com.foodscan.ai.domain.model.Nutriments
import com.foodscan.ai.domain.model.Product
import com.foodscan.ai.domain.model.UserProfile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HealthAndAllergenTest {

    // Nutrition values per 100 g as printed on typical products.
    private val hazelnutSpread = Nutriments(energyKcal = 539.0, energyKj = 2252.0, fat = 30.9, saturatedFat = 10.6,
        carbohydrates = 57.5, sugars = 56.3, fiber = 0.0, proteins = 6.3, salt = 0.107)
    private val oatFlakes = Nutriments(energyKcal = 372.0, energyKj = 1575.0, fat = 7.0, saturatedFat = 1.3,
        carbohydrates = 58.7, sugars = 1.0, fiber = 9.7, proteins = 13.5, salt = 0.01)

    @Test fun sugaryFattySpreadScoresPoorly() {
        val s = HealthScorer.score(Product("1", nutriments = hazelnutSpread, novaGroup = 4))
        assertTrue(s.score!! < 20)
        assertEquals(HealthGrade.VERY_POOR, s.grade)
        assertTrue(s.negatives.any { it.type == InsightType.HIGH_SUGAR })
        assertTrue(s.negatives.any { it.type == InsightType.HIGH_SAT_FAT })
    }

    @Test fun oatFlakesScoreWell() {
        val s = HealthScorer.score(Product("2", nutriments = oatFlakes, novaGroup = 1))
        assertTrue("score=${s.score}", s.score!! >= 80)
        assertTrue(s.positives.any { it.type == InsightType.HIGH_FIBER })
    }

    @Test fun missingNutritionGivesNoScore() {
        val s = HealthScorer.score(Product("3", nutriments = Nutriments(energyKcal = 100.0)))
        assertNull(s.score)
        assertTrue("sugars" in s.missingNutrients)
    }

    @Test fun mappingIsMonotonic() {
        var last = 101
        for (raw in -15..40) {
            val v = HealthScorer.mapRawToScore(raw)
            assertTrue(v <= last); last = v
        }
    }

    @Test fun allergensFromTextAndTraces() {
        val prod = Product("4", ingredientsText = "Sugar, cocoa butter, whole milk powder, hazelnuts. May contain peanuts and soy.")
        val r = AllergenAnalyzer.analyze(prod, GlutenAnalyzer.analyze(prod))
        assertTrue(Allergen.MILK in r.contains)
        assertTrue(Allergen.TREE_NUTS in r.contains)
        assertTrue(Allergen.PEANUTS in r.mayContain)
        assertFalse(Allergen.PEANUTS in r.contains)
    }

    @Test fun cocoaButterAndCoconutAreNotMilkOrNuts() {
        val prod = Product("5", ingredientsText = "Cocoa butter, coconut milk, sugar, nutmeg.")
        val r = AllergenAnalyzer.analyze(prod, GlutenAnalyzer.analyze(prod))
        assertFalse(Allergen.MILK in r.contains)
        assertFalse(Allergen.TREE_NUTS in r.contains)
    }

    @Test fun profileConflictsAreRaised() {
        val prod = Product("6", ingredientsText = "Wheat flour, butter, eggs, sugar. May contain sesame.", nutriments = hazelnutSpread)
        val profile = UserProfile(glutenFree = true, eggAllergy = true, customAllergies = listOf("sesame"), lowSugar = true)
        val c = ProductAnalyzer.analyze(prod, profile).conflicts
        assertTrue(c.any { it.kind == ConflictKind.GLUTEN && it.severity == ConflictSeverity.CONTAINS })
        assertTrue(c.any { it.kind == ConflictKind.EGGS && it.severity == ConflictSeverity.CONTAINS })
        assertTrue(c.any { it.kind == ConflictKind.CUSTOM && it.severity == ConflictSeverity.MAY_CONTAIN })
        assertTrue(c.any { it.kind == ConflictKind.HIGH_SUGAR })
    }

    @Test fun unknownGlutenIsFlaggedForCoeliacUsers() {
        val prod = Product("7", ingredientsText = "Sugar, cocoa butter.")
        val c = ProductAnalyzer.analyze(prod, UserProfile(glutenFree = true)).conflicts
        assertTrue(c.any { it.kind == ConflictKind.GLUTEN_UNVERIFIED })
    }

    @Test fun ingredientListDropsPrecautions() {
        val list = ProductAnalyzer.ingredientInsights(Product("8", ingredientsText = "Sucre, farine de blé, E322. Peut contenir des traces d'arachides."))
        assertEquals(3, list.size)
        assertTrue(list.none { TextTools.normalize(it.name).contains("arachide") })
        assertTrue(list.any { it.knowledgeId == "e322" })
    }

    @Test fun barcodes() {
        assertTrue(BarcodeTools.isValidGtin("3017620422003"))
        assertFalse(BarcodeTools.isValidGtin("3017620422004"))
        assertTrue(BarcodeTools.isValidGtin("96385074"))
        assertEquals("042100005264", BarcodeTools.expandUpcE("04252614"))
        assertEquals("3017620422003", BarcodeTools.toProductCode("https://world.openfoodfacts.org/product/3017620422003/x"))
        assertEquals("3017620422003", BarcodeTools.toProductCode("https://id.example.com/01/03017620422003"))
    }
}
