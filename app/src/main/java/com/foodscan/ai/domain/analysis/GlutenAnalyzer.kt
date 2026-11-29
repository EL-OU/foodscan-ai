package com.foodscan.ai.domain.analysis

import com.foodscan.ai.domain.analysis.TextTools.TermSet
import com.foodscan.ai.domain.analysis.TextTools.normalize
import com.foodscan.ai.domain.model.DataSource
import com.foodscan.ai.domain.model.GlutenAnalysis
import com.foodscan.ai.domain.model.GlutenFlag
import com.foodscan.ai.domain.model.GlutenReason
import com.foodscan.ai.domain.model.GlutenReasonType as R
import com.foodscan.ai.domain.model.GlutenStatus
import com.foodscan.ai.domain.model.GlutenVerification
import com.foodscan.ai.domain.model.Product

/**
 * Conservative gluten classifier.
 *
 * Safety rules:
 *  - GLUTEN_FREE is only returned when the product carries a gluten-free label or certification
 *    AND nothing in the data contradicts it. The absence of wheat is never enough.
 *  - Any precautionary statement, non-certified oats, or an ingredient of unknown origin
 *    yields POSSIBLY_CONTAINS_GLUTEN.
 *  - Text read by OCR can never produce GLUTEN_FREE (a label claim must be checked on the pack).
 */
object GlutenAnalyzer {

    // Gluten-containing cereals and derivatives (EN / FR / ES / AR, plus common DE / IT pack text).
    val glutenSources = TermSet(
        listOf(
            "wheat", "whole wheat", "wheat flour", "wheat germ", "wheat bran", "wheat protein", "wheat gluten",
            "barley", "barley malt", "rye", "malt", "malted", "malt extract", "malt flavouring", "malt flavoring",
            "malt vinegar", "spelt", "triticale", "kamut", "khorasan", "durum", "semolina", "farro", "einkorn",
            "emmer", "bulgur", "bulghur", "couscous", "seitan", "graham flour", "freekeh", "brewer's yeast",
            "brewers yeast", "gluten", "breadcrumbs", "bread crumbs", "breadcrumb", "panko", "matzo", "matzah",
            "ble", "ble dur", "ble tendre", "froment", "orge", "seigle", "epeautre", "malte", "semoule",
            "boulgour", "chapelure", "levure de biere", "gluten de ble",
            "trigo", "cebada", "centeno", "espelta", "malta", "semola", "cuscus", "levadura de cerveza",
            "pan rallado",
            "weizen", "weizenmehl", "gerste", "gerstenmalz", "roggen", "roggenmehl", "dinkel", "dinkelmehl",
            "frumento", "grano tenero", "grano duro", "orzo", "segale",
            "قمح", "حنطه", "شعير", "جاودار", "شيلم", "سميد", "برغل", "كسكس", "غلوتين", "جلوتين", "مالت",
            "خميره البيره",
        ),
    )

    private val oats = TermSet(
        listOf(
            "oat", "oats", "oatmeal", "oat flakes", "porridge oats", "rolled oats", "oat fibre", "oat fiber",
            "avoine", "flocons d'avoine", "avena", "copos de avena", "hafer", "haferflocken", "شوفان",
        ),
    )

    private val glutenFreeOats = listOf(
        Regex("(gluten[- ]?free|certified gluten[- ]?free|uncontaminated|pure)\\s+(rolled\\s+)?oat"),
        Regex("oats?\\s*\\(?\\s*(gluten[- ]?free|sans gluten|sin gluten)"),
        Regex("avoine\\s*\\(?\\s*(sans gluten|garantie sans gluten)"),
        Regex("avena\\s*\\(?\\s*(sin gluten|libre de gluten)"),
        Regex("شوفان\\s*(خالي|خال) من (ال)?(غلوتين|جلوتين)"),
    )

    /** Phrases that look like gluten words but are not ("buckwheat" is handled by word boundaries). */
    private val falseFriends = listOf(
        "ble noir", "trigo sarraceno", "trigo negro", "semoule de mais", "semoule de riz", "semola de maiz",
        "semola de arroz", "corn semolina", "rice semolina", "maize semolina", "couscous de mais",
        "ble d'inde", "سميد الذره", "سميد الارز",
    ).map { Regex(Regex.escape(normalize(it))) } + Regex("مالتو\\S*")

    /** "Gluten-free" style negations: removed before searching for the word "gluten". */
    private val negations = listOf(
        "gluten[- ]?free", "free (from|of) gluten", "without gluten", "no gluten", "sans gluten", "sin gluten",
        "libre de gluten", "senza glutine", "glutenfrei", "ohne gluten", "wheat[- ]?free", "sans ble",
        "(خالي|خال) من (ال)?(غلوتين|جلوتين)", "بدون (ال)?(غلوتين|جلوتين)",
    ).map { Regex(it) }

    /** Codex "gluten-free wheat starch" (< 20 ppm): acceptable ONLY in a product labeled gluten-free. */
    private val wheatStarch = Regex(
        "wheat starch|starch \\(wheat\\)|amidon de ble|amidon \\(ble\\)|almidon de trigo|almidon \\(trigo\\)|weizenstarke|نشا القمح",
    )

    /** EU Reg. 1169/2011 Annex II exemptions: these wheat/barley derivatives are not gluten sources. */
    private val exemptDerivatives = listOf(
        Regex(
            "(sirop de glucose-fructose|sirop de glucose|jarabe de glucosa|glucose[- ]fructose syrup|glucose syrup|glucose|" +
                "dextrose|dextrosa|maltodextrine|maltodextrina|maltodextrin)\\s*\\(?\\s*(from |de |d'|du )?" +
                "(wheat|ble|trigo|barley|orge|cebada)\\s*\\)?",
        ),
        Regex("(wheat|barley)\\s+(glucose syrup|glucose|dextrose|maltodextrin)"),
    )

    /** Ingredients whose gluten status depends on an unstated source. */
    private val uncertain = TermSet(
        listOf(
            "modified starch", "modified food starch", "food starch", "starch", "dextrin", "dextrine", "dextrina",
            "amidon modifie", "amidon", "almidon modificado", "almidon", "flour", "farine", "harina",
            "cereal", "cereals", "cereale", "cereales", "hydrolyzed vegetable protein", "hydrolysed vegetable protein",
            "hydrolyzed plant protein", "hydrolysed plant protein", "proteine vegetale hydrolysee",
            "proteines vegetales hydrolysees", "proteina vegetal hidrolizada", "soy sauce", "soya sauce",
            "sauce soja", "salsa de soja", "shoyu", "yeast extract", "extrait de levure", "extracto de levadura",
            "نشا معدل", "نشا", "دقيق", "طحين", "حبوب", "صلصه الصويا", "مستخلص الخميره",
        ),
    )

    /** Words that resolve an uncertain ingredient to a gluten-free source. */
    private val glutenFreeSources = TermSet(
        listOf(
            "corn", "maize", "mais", "maiz", "potato", "potatoes", "pomme de terre", "pommes de terre", "patata",
            "papa", "tapioca", "cassava", "manioc", "yuca", "rice", "riz", "arroz", "pea", "peas", "pois",
            // Soy is deliberately absent: "soy sauce" is usually brewed with wheat.
            "guisante", "chickpea", "pois chiche", "garbanzo", "buckwheat", "sarrasin",
            "quinoa", "sorghum", "sorgho", "millet", "amaranth", "amarante", "chestnut", "chataigne", "castana",
            "almond", "amande", "almendra", "coconut", "coco", "arrowroot", "sago", "tamari", "lentil", "lentille",
            "ذره", "بطاطس", "بطاطا", "ارز", "تابيوكا", "حمص", "عدس",
        ),
    )

    private val certifiedMarkers = listOf(
        "crossed-grain", "aoecs", "gfco", "certified-gluten-free", "gluten-free-certification", "afdiag",
        "coeliac-uk", "celiac-support", "nsf-gluten-free", "dgz-gluten-free", "spiga-barrata", "espiga-barrada",
        "beyond-celiac",
    )
    private val labelMarkers = listOf(
        "no-gluten", "gluten-free", "sans-gluten", "sin-gluten", "senza-glutine", "glutenfrei", "ohne-gluten",
    )
    private val glutenAllergenTags = setOf("en:gluten", "en:wheat", "en:barley", "en:rye", "en:spelt", "en:kamut")
    private val oatAllergenTags = setOf("en:oats", "en:oat")

    fun verificationFromLabels(labels: List<String>): GlutenVerification = when {
        labels.any { tag -> certifiedMarkers.any { tag.contains(it) } } -> GlutenVerification.CERTIFIED_SYMBOL
        labels.any { tag -> labelMarkers.any { tag.endsWith(":$it") || tag.contains(":$it-") } } ->
            GlutenVerification.MANUFACTURER_LABEL
        else -> GlutenVerification.NONE
    }

    fun analyze(product: Product): GlutenAnalysis {
        val reasons = mutableListOf<GlutenReason>()
        val isOcr = product.source == DataSource.OCR
        val verification = if (isOcr) GlutenVerification.NONE else verificationFromLabels(product.labelsTags)
        val gfLabel = verification != GlutenVerification.NONE

        val rawText = product.ingredientsText?.takeIf { it.isNotBlank() }
            ?: product.ingredients.joinToString(", ") { it.text }
        val hasText = rawText.isNotBlank()
        val normalized = normalize(rawText)
        val (mainRaw, precautionSegments) = TextTools.splitPrecautions(normalized)

        var main = mainRaw
        val textClaim = isOcr && negations.take(9).any { it.containsMatchIn(normalized) }

        val gfOats = glutenFreeOats.any { it.containsMatchIn(main) }

        val wheatStarchFound = wheatStarch.containsMatchIn(main)
        main = wheatStarch.replace(main, " ")

        val exempt = exemptDerivatives.flatMap { rx -> rx.findAll(main).map { it.value.trim() }.toList() }
        exemptDerivatives.forEach { main = it.replace(main, " ") }

        negations.forEach { main = it.replace(main, " ") }
        falseFriends.forEach { main = it.replace(main, " ") }

        val strongTerms = glutenSources.findIn(main).toMutableList()
        // Ignore a short term when a longer matched term already contains it ("wheat" in "wheat flour").
        val dedupedTerms = strongTerms.filter { t -> strongTerms.none { o -> o != t && o.contains(t) } }.toMutableList()

        val allergenGluten = product.allergensTags.any { it in glutenAllergenTags }
        val tracesGluten = product.tracesTags.any { it in glutenAllergenTags || it in oatAllergenTags } ||
            precautionSegments.any { glutenSources.matches(it) || oats.matches(it) }
        val oatsFound = oats.matches(main) || product.allergensTags.any { it in oatAllergenTags }

        val uncertainTerms = uncertain.occurrences(main)
            .filter { (_, range) -> !glutenFreeSources.matches(TextTools.ingredientContext(main, range)) }
            .map { it.first }
            .let { list -> list.filter { t -> list.none { o -> o != t && o.contains(t) } } }
            .distinct()

        // ---- certification / label
        when (verification) {
            GlutenVerification.CERTIFIED_SYMBOL -> reasons += GlutenReason(R.CERTIFIED_SYMBOL)
            GlutenVerification.MANUFACTURER_LABEL -> reasons += GlutenReason(R.LABELED_GLUTEN_FREE)
            GlutenVerification.NONE -> Unit
        }
        if (isOcr) reasons += GlutenReason(R.OCR_SOURCE)
        if (exempt.isNotEmpty()) reasons += GlutenReason(R.PROCESSED_WHEAT_DERIVATIVE, exempt.distinct())

        if (wheatStarchFound) {
            if (gfLabel) reasons += GlutenReason(R.GLUTEN_FREE_WHEAT_STARCH)
            else dedupedTerms += "wheat starch"
        }
        // An allergen tag explained only by Codex wheat starch in a GF-labeled product is not a conflict.
        val allergenCounts = allergenGluten && !(gfLabel && wheatStarchFound && dedupedTerms.isEmpty())
        val containsGluten = dedupedTerms.isNotEmpty() || allergenCounts

        if (containsGluten) {
            if (gfLabel) {
                reasons += GlutenReason(R.LABEL_CONFLICT, dedupedTerms)
                if (allergenCounts) reasons += GlutenReason(R.ALLERGEN_DECLARED)
                return GlutenAnalysis(GlutenStatus.POSSIBLY_CONTAINS_GLUTEN, verification, reasons)
            }
            if (dedupedTerms.isNotEmpty()) reasons += GlutenReason(R.GLUTEN_INGREDIENT, dedupedTerms)
            if (allergenGluten) reasons += GlutenReason(R.ALLERGEN_DECLARED)
            return GlutenAnalysis(GlutenStatus.CONTAINS_GLUTEN, verification, reasons)
        }

        if (tracesGluten) {
            reasons += if (product.tracesTags.any { it in glutenAllergenTags || it in oatAllergenTags }) {
                GlutenReason(R.TRACES_DECLARED)
            } else {
                GlutenReason(R.MAY_CONTAIN_STATEMENT, precautionSegments.take(2))
            }
            return GlutenAnalysis(GlutenStatus.POSSIBLY_CONTAINS_GLUTEN, verification, reasons)
        }

        if (oatsFound && !gfOats && !gfLabel) {
            reasons += GlutenReason(R.OATS_NOT_GLUTEN_FREE)
            return GlutenAnalysis(GlutenStatus.POSSIBLY_CONTAINS_GLUTEN, verification, reasons)
        }

        if (gfLabel) {
            if (oatsFound) reasons += GlutenReason(R.OATS_IN_GLUTEN_FREE_PRODUCT)
            return GlutenAnalysis(GlutenStatus.GLUTEN_FREE, verification, reasons)
        }

        if (uncertainTerms.isNotEmpty()) {
            reasons += GlutenReason(R.UNCERTAIN_INGREDIENT, uncertainTerms)
            return GlutenAnalysis(GlutenStatus.POSSIBLY_CONTAINS_GLUTEN, verification, reasons)
        }
        if (oatsFound) reasons += GlutenReason(R.OATS_IN_GLUTEN_FREE_PRODUCT)

        if (!hasText) {
            reasons += GlutenReason(R.NO_INGREDIENT_DATA)
            return GlutenAnalysis(GlutenStatus.UNKNOWN, verification, reasons)
        }
        if (textClaim) reasons += GlutenReason(R.TEXT_CLAIM_UNVERIFIED)
        reasons += GlutenReason(R.NO_GLUTEN_FOUND_NOT_VERIFIED)
        return GlutenAnalysis(GlutenStatus.UNKNOWN, verification, reasons)
    }

    /** Per-ingredient gluten flag used by the ingredient analyzer. */
    fun flagFor(ingredientText: String): GlutenFlag {
        var t = normalize(ingredientText)
        if (exemptDerivatives.any { it.containsMatchIn(t) }) return GlutenFlag.NO
        if (wheatStarch.containsMatchIn(t)) return GlutenFlag.DEPENDS_ON_SOURCE
        negations.forEach { t = it.replace(t, " ") }
        falseFriends.forEach { t = it.replace(t, " ") }
        if (glutenSources.matches(t)) return GlutenFlag.YES
        if (oats.matches(t)) return GlutenFlag.DEPENDS_ON_SOURCE
        val occ = uncertain.occurrences(t)
        if (occ.isNotEmpty()) {
            return if (occ.all { (_, r) -> glutenFreeSources.matches(TextTools.ingredientContext(t, r)) }) {
                GlutenFlag.NO
            } else {
                GlutenFlag.DEPENDS_ON_SOURCE
            }
        }
        return GlutenFlag.UNKNOWN
    }
}
