package com.foodscan.ai

import com.foodscan.ai.domain.analysis.GlutenAnalyzer
import com.foodscan.ai.domain.model.DataSource
import com.foodscan.ai.domain.model.GlutenReasonType
import com.foodscan.ai.domain.model.GlutenStatus
import com.foodscan.ai.domain.model.GlutenVerification
import com.foodscan.ai.domain.model.Product
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Ingredient lists are taken from real packaging of widely sold products (paraphrased where
 * irrelevant). These tests encode the safety rules: never "gluten-free" without a label.
 */
class GlutenAnalyzerTest {

    private fun p(text: String?, labels: List<String> = emptyList(), allergens: List<String> = emptyList(),
                  traces: List<String> = emptyList(), source: DataSource = DataSource.OPEN_FOOD_FACTS) =
        Product(barcode = "0", ingredientsText = text, labelsTags = labels, allergensTags = allergens,
            tracesTags = traces, source = source)

    private fun status(product: Product) = GlutenAnalyzer.analyze(product).status

    @Test fun hazelnutSpreadWithoutLabelIsNotVerified() {
        // Typical hazelnut-cocoa spread: no gluten ingredient, no gluten-free label
        val r = GlutenAnalyzer.analyze(p("Sugar, palm oil, hazelnuts 13%, skimmed milk powder 8.7%, fat-reduced cocoa 7.4%, emulsifier: lecithins (soya), vanillin."))
        assertEquals(GlutenStatus.UNKNOWN, r.status)
        assertTrue(r.reasons.any { it.type == GlutenReasonType.NO_GLUTEN_FOUND_NOT_VERIFIED })
    }

    @Test fun wheatBiscuitContainsGluten() {
        val r = GlutenAnalyzer.analyze(p("Wheat flour 65%, sugar, vegetable oils (palm, rapeseed), raising agents (ammonium carbonates, sodium carbonates), salt."))
        assertEquals(GlutenStatus.CONTAINS_GLUTEN, r.status)
        assertTrue("wheat flour" in r.glutenTerms)
    }

    @Test fun frenchLabelWithAccents() {
        assertEquals(GlutenStatus.CONTAINS_GLUTEN, status(p("Farine de BLÉ, sucre, huile de tournesol, sel.")))
        assertEquals(GlutenStatus.CONTAINS_GLUTEN, status(p("Flocons d'épeautre complet, sucre.")))
        assertEquals(GlutenStatus.CONTAINS_GLUTEN, status(p("Extrait de malt d'orge, sucre.")))
    }

    @Test fun spanishAndArabicLabels() {
        assertEquals(GlutenStatus.CONTAINS_GLUTEN, status(p("Harina de trigo, azúcar, aceite de girasol.")))
        assertEquals(GlutenStatus.CONTAINS_GLUTEN, status(p("دقيق القمح، سكر، زيت نباتي، ملح")))
        assertEquals(GlutenStatus.CONTAINS_GLUTEN, status(p("سميد القمح القاسي، ماء")))
    }

    @Test fun cornFlakesWithBarleyMaltAreGluten() {
        val r = GlutenAnalyzer.analyze(p("Maize (88%), sugar, barley malt flavouring, salt, niacin, iron."))
        assertEquals(GlutenStatus.CONTAINS_GLUTEN, r.status)
    }

    @Test fun buckwheatAndMaltodextrinAreNotGluten() {
        // buckwheat contains "wheat" as a substring; maltodextrin contains "malt"
        val r = GlutenAnalyzer.analyze(p("Buckwheat flour, rice flour, maltodextrin, salt."))
        assertTrue(r.status != GlutenStatus.CONTAINS_GLUTEN)
        assertEquals(GlutenStatus.CONTAINS_GLUTEN, status(p("Farine de blé, sucre")))
        assertTrue(status(p("Farine de blé noir, sel")) != GlutenStatus.CONTAINS_GLUTEN)
        assertTrue(status(p("Semoule de maïs, sel")) != GlutenStatus.CONTAINS_GLUTEN)
    }

    @Test fun labeledGlutenFreeRiceCakesAreGreen() {
        val r = GlutenAnalyzer.analyze(p("Whole grain brown rice, salt.", labels = listOf("en:no-gluten", "en:organic")))
        assertEquals(GlutenStatus.GLUTEN_FREE, r.status)
        assertEquals(GlutenVerification.MANUFACTURER_LABEL, r.verification)
    }

    @Test fun certifiedSymbolIsReported() {
        val r = GlutenAnalyzer.analyze(p("Maize flour, rice flour, sugar.", labels = listOf("en:no-gluten", "en:crossed-grain-symbol")))
        assertEquals(GlutenStatus.GLUTEN_FREE, r.status)
        assertEquals(GlutenVerification.CERTIFIED_SYMBOL, r.verification)
    }

    @Test fun codexWheatStarchInGlutenFreeBreadIsGreen() {
        // Typical specialist gluten-free bread using Codex wheat starch
        val r = GlutenAnalyzer.analyze(
            p("Water, gluten-free wheat starch, rice flour, yeast, psyllium, salt.",
                labels = listOf("en:no-gluten", "en:crossed-grain-symbol"), allergens = listOf("en:gluten")),
        )
        assertEquals(GlutenStatus.GLUTEN_FREE, r.status)
        assertTrue(r.reasons.any { it.type == GlutenReasonType.GLUTEN_FREE_WHEAT_STARCH })
    }

    @Test fun wheatStarchWithoutLabelIsGluten() {
        assertEquals(GlutenStatus.CONTAINS_GLUTEN, status(p("Potato, wheat starch, salt.")))
    }

    @Test fun labelContradictedByIngredientsIsOrange() {
        val r = GlutenAnalyzer.analyze(p("Wheat flour, sugar.", labels = listOf("en:no-gluten")))
        assertEquals(GlutenStatus.POSSIBLY_CONTAINS_GLUTEN, r.status)
        assertTrue(r.reasons.any { it.type == GlutenReasonType.LABEL_CONFLICT })
    }

    @Test fun mayContainStatementIsOrangeNotRed() {
        val r = GlutenAnalyzer.analyze(p("Milk chocolate (sugar, cocoa butter, milk powder), almonds. May contain traces of wheat and peanuts."))
        assertEquals(GlutenStatus.POSSIBLY_CONTAINS_GLUTEN, r.status)
        assertTrue(r.reasons.any { it.type == GlutenReasonType.MAY_CONTAIN_STATEMENT })
        assertEquals(GlutenStatus.POSSIBLY_CONTAINS_GLUTEN, status(p("Sucre, cacao. Peut contenir des traces de gluten.")))
        assertEquals(GlutenStatus.POSSIBLY_CONTAINS_GLUTEN, status(p("Rice, sugar", traces = listOf("en:gluten"))))
    }

    @Test fun precautionOverridesLabel() {
        assertEquals(GlutenStatus.POSSIBLY_CONTAINS_GLUTEN,
            status(p("Rice, sugar. May contain wheat.", labels = listOf("en:no-gluten"))))
    }

    @Test fun regularOatsAreOrange() {
        val r = GlutenAnalyzer.analyze(p("Rolled oats 100%."))
        assertEquals(GlutenStatus.POSSIBLY_CONTAINS_GLUTEN, r.status)
        assertTrue(r.reasons.any { it.type == GlutenReasonType.OATS_NOT_GLUTEN_FREE })
    }

    @Test fun glutenFreeOatsWithLabelAreGreenWithNote() {
        val r = GlutenAnalyzer.analyze(p("Gluten-free oats 100%.", labels = listOf("en:no-gluten")))
        assertEquals(GlutenStatus.GLUTEN_FREE, r.status)
        assertTrue(r.reasons.any { it.type == GlutenReasonType.OATS_IN_GLUTEN_FREE_PRODUCT })
    }

    @Test fun modifiedStarchOfUnknownSourceIsOrange() {
        val r = GlutenAnalyzer.analyze(p("Water, sugar, modified starch, citric acid."))
        assertEquals(GlutenStatus.POSSIBLY_CONTAINS_GLUTEN, r.status)
        assertTrue(r.reasons.any { it.type == GlutenReasonType.UNCERTAIN_INGREDIENT })
    }

    @Test fun starchWithKnownSourceIsNotUncertain() {
        assertEquals(GlutenStatus.UNKNOWN, status(p("Water, sugar, modified starch (maize), citric acid.")))
        assertEquals(GlutenStatus.UNKNOWN, status(p("Eau, amidon modifié de maïs, sel.")))
        assertEquals(GlutenStatus.UNKNOWN, status(p("Potato starch, rice flour, salt.")))
    }

    @Test fun soySauceIsUncertain() {
        assertEquals(GlutenStatus.POSSIBLY_CONTAINS_GLUTEN, status(p("Rice, soy sauce, sesame oil.")))
    }

    @Test fun wheatGlucoseSyrupIsExemptNotRed() {
        val r = GlutenAnalyzer.analyze(p("Sugar, glucose syrup (wheat), gelatine, citric acid."))
        assertTrue(r.status != GlutenStatus.CONTAINS_GLUTEN)
        assertTrue(r.reasons.any { it.type == GlutenReasonType.PROCESSED_WHEAT_DERIVATIVE })
    }

    @Test fun allergenTagAloneIsRed() {
        assertEquals(GlutenStatus.CONTAINS_GLUTEN, status(p(null, allergens = listOf("en:gluten"))))
    }

    @Test fun noDataIsUnknown() {
        val r = GlutenAnalyzer.analyze(p(null))
        assertEquals(GlutenStatus.UNKNOWN, r.status)
        assertTrue(r.reasons.any { it.type == GlutenReasonType.NO_INGREDIENT_DATA })
    }

    @Test fun glutenFreeClaimInTextIsNotAContainsMatch() {
        assertTrue(status(p("Rice flour, sugar. Gluten free.")) != GlutenStatus.CONTAINS_GLUTEN)
        assertTrue(status(p("Farine de riz, sucre. Sans gluten.")) != GlutenStatus.CONTAINS_GLUTEN)
    }

    @Test fun ocrNeverReturnsGlutenFree() {
        val r = GlutenAnalyzer.analyze(p("Rice flour, sugar. Gluten free.", labels = listOf("en:no-gluten"), source = DataSource.OCR))
        assertEquals(GlutenStatus.UNKNOWN, r.status)
        assertTrue(r.reasons.any { it.type == GlutenReasonType.OCR_SOURCE })
    }
}
