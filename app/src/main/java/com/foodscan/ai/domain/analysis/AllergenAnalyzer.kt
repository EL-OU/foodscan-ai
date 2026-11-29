package com.foodscan.ai.domain.analysis

import com.foodscan.ai.domain.analysis.TextTools.TermSet
import com.foodscan.ai.domain.model.Allergen
import com.foodscan.ai.domain.model.AllergenReport
import com.foodscan.ai.domain.model.ConflictKind
import com.foodscan.ai.domain.model.ConflictSeverity
import com.foodscan.ai.domain.model.GlutenAnalysis
import com.foodscan.ai.domain.model.GlutenStatus
import com.foodscan.ai.domain.model.HealthScore
import com.foodscan.ai.domain.model.InsightType
import com.foodscan.ai.domain.model.Product
import com.foodscan.ai.domain.model.ProfileConflict
import com.foodscan.ai.domain.model.UserProfile

object AllergenAnalyzer {

    /** Multilingual keywords for the 14 EU-regulated allergens (gluten is handled by GlutenAnalyzer). */
    val keywords: Map<Allergen, TermSet> = mapOf(
        Allergen.MILK to TermSet(listOf(
            "milk", "milk powder", "skimmed milk", "whey", "casein", "caseinate", "lactose", "butter", "buttermilk",
            "cream", "cheese", "yogurt", "yoghurt", "ghee", "lait", "lactoserum", "babeurre", "beurre", "creme",
            "fromage", "yaourt", "caseine", "leche", "suero de leche", "mantequilla", "nata", "queso", "caseina",
            "lactosa", "حليب", "لبن", "زبده", "قشده", "جبن", "مصل اللبن", "لاكتوز", "كازين",
        )),
        Allergen.EGGS to TermSet(listOf(
            "egg", "eggs", "egg yolk", "egg white", "albumen", "oeuf", "oeufs", "ovalbumine", "huevo", "huevos",
            "clara de huevo", "yema", "بيض", "صفار البيض",
        )),
        Allergen.PEANUTS to TermSet(listOf(
            "peanut", "peanuts", "groundnut", "groundnuts", "arachide", "arachides", "cacahuete", "cacahuetes",
            "cacahouete", "mani", "cacahuate", "فول سوداني", "الفول السوداني",
        )),
        Allergen.TREE_NUTS to TermSet(listOf(
            "nuts", "tree nuts", "almond", "almonds", "hazelnut", "hazelnuts", "walnut", "walnuts", "cashew",
            "cashews", "pecan", "pecans", "pistachio", "pistachios", "macadamia", "brazil nut", "brazil nuts",
            "fruits a coque", "amande", "amandes", "noisette", "noisettes", "noix", "noix de cajou", "pistache",
            "noix de pecan", "frutos de cascara", "frutos secos", "almendra", "almendras", "avellana", "avellanas",
            "nuez", "nueces", "anacardo", "pistacho", "لوز", "بندق", "جوز", "كاجو", "فستق", "مكسرات",
        )),
        Allergen.SOY to TermSet(listOf(
            "soy", "soya", "soybean", "soybeans", "soy lecithin", "tofu", "edamame", "soja", "lecithine de soja",
            "lecitina de soja", "صويا", "الصويا",
        )),
        Allergen.FISH to TermSet(listOf("fish", "anchovy", "tuna", "salmon", "cod", "poisson", "anchois", "thon", "saumon", "pescado", "atun", "anchoa", "سمك", "تونه")),
        Allergen.CRUSTACEANS to TermSet(listOf("shrimp", "prawn", "crab", "lobster", "crustaceans", "crevette", "crabe", "homard", "crustaces", "gamba", "camaron", "cangrejo", "crustaceos", "روبيان", "جمبري", "قشريات")),
        Allergen.MOLLUSCS to TermSet(listOf("mollusc", "molluscs", "mussel", "oyster", "squid", "mollusques", "moule", "huitre", "calamar", "moluscos", "mejillon", "رخويات")),
        Allergen.SESAME to TermSet(listOf("sesame", "sesame seeds", "tahini", "sesamo", "سمسم", "طحينه")),
        Allergen.MUSTARD to TermSet(listOf("mustard", "moutarde", "mostaza", "خردل")),
        Allergen.CELERY to TermSet(listOf("celery", "celeriac", "celeri", "apio", "كرفس")),
        Allergen.LUPIN to TermSet(listOf("lupin", "lupine", "altramuz", "ترمس")),
        Allergen.SULPHITES to TermSet(listOf("sulphite", "sulphites", "sulfite", "sulfites", "sulphur dioxide", "sulfur dioxide", "metabisulphite", "sulfitos", "anhydride sulfureux", "e220", "e221", "e222", "e223", "e224", "e226", "e227", "e228", "كبريتيت")),
    )

    /** Non-allergen phrases containing allergen words. */
    private val falseFriends = listOf(
        "coconut milk", "lait de coco", "leche de coco", "cocoa butter", "beurre de cacao", "manteca de cacao",
        "peanut-free", "nut-free", "nutmeg", "noix de muscade", "nuez moscada", "butternut", "coconut", "noix de coco",
        "shea butter", "beurre de karite", "almond-free", "milk-free", "dairy-free", "sans lait", "sin leche",
        "egg-free", "sans oeuf", "sin huevo", "حليب جوز الهند", "زبده الكاكاو", "جوز الهند",
    ).map { Regex(Regex.escape(TextTools.normalize(it))) }

    fun analyze(product: Product, gluten: GlutenAnalysis): AllergenReport {
        val contains = mutableSetOf<Allergen>()
        val may = mutableSetOf<Allergen>()

        Allergen.entries.forEach { a ->
            if (a.offTag in product.allergensTags) contains += a
            if (a.offTag in product.tracesTags) may += a
        }

        val raw = product.ingredientsText?.takeIf { it.isNotBlank() } ?: product.ingredients.joinToString(", ") { it.text }
        val (mainRaw, precautions) = TextTools.splitPrecautions(TextTools.normalize(raw))
        var main = mainRaw
        falseFriends.forEach { main = it.replace(main, " ") }
        val precautionText = precautions.joinToString(" ").let { t -> falseFriends.fold(t) { acc, rx -> rx.replace(acc, " ") } }

        keywords.forEach { (allergen, terms) ->
            if (terms.matches(main)) contains += allergen
            if (terms.matches(precautionText)) may += allergen
        }

        when (gluten.status) {
            GlutenStatus.CONTAINS_GLUTEN -> contains += Allergen.GLUTEN
            GlutenStatus.POSSIBLY_CONTAINS_GLUTEN -> if (Allergen.GLUTEN !in contains) may += Allergen.GLUTEN
            GlutenStatus.GLUTEN_FREE -> { contains -= Allergen.GLUTEN; may -= Allergen.GLUTEN }
            GlutenStatus.UNKNOWN -> Unit
        }
        may -= contains
        val noData = raw.isBlank() && product.allergensTags.isEmpty() && product.tracesTags.isEmpty()
        return AllergenReport(contains, may, noData)
    }

    fun conflicts(
        profile: UserProfile,
        product: Product,
        gluten: GlutenAnalysis,
        allergens: AllergenReport,
        health: HealthScore,
    ): List<ProfileConflict> {
        val out = mutableListOf<ProfileConflict>()

        fun allergen(enabled: Boolean, a: Allergen, kind: ConflictKind) {
            if (!enabled) return
            when (a) {
                in allergens.contains -> out += ProfileConflict(kind, ConflictSeverity.CONTAINS)
                in allergens.mayContain -> out += ProfileConflict(kind, ConflictSeverity.MAY_CONTAIN)
                else -> Unit
            }
        }

        if (profile.glutenFree) {
            when (gluten.status) {
                GlutenStatus.CONTAINS_GLUTEN -> out += ProfileConflict(ConflictKind.GLUTEN, ConflictSeverity.CONTAINS)
                GlutenStatus.POSSIBLY_CONTAINS_GLUTEN -> out += ProfileConflict(ConflictKind.GLUTEN, ConflictSeverity.MAY_CONTAIN)
                GlutenStatus.UNKNOWN -> out += ProfileConflict(ConflictKind.GLUTEN_UNVERIFIED, ConflictSeverity.UNVERIFIED)
                GlutenStatus.GLUTEN_FREE -> Unit
            }
        }
        allergen(profile.milkAllergy, Allergen.MILK, ConflictKind.MILK)
        if (profile.lactoseIntolerant && !profile.milkAllergy) {
            val lactoseFree = product.labelsTags.any { it.contains("no-lactose") || it.contains("lactose-free") || it.contains("sans-lactose") }
            if (!lactoseFree) allergen(true, Allergen.MILK, ConflictKind.LACTOSE)
        }
        allergen(profile.peanutAllergy, Allergen.PEANUTS, ConflictKind.PEANUTS)
        allergen(profile.nutAllergy, Allergen.TREE_NUTS, ConflictKind.TREE_NUTS)
        allergen(profile.soyAllergy, Allergen.SOY, ConflictKind.SOY)
        allergen(profile.eggAllergy, Allergen.EGGS, ConflictKind.EGGS)

        if (profile.customAllergies.isNotEmpty()) {
            val raw = product.ingredientsText?.takeIf { it.isNotBlank() } ?: product.ingredients.joinToString(", ") { it.text }
            val (main, precautions) = TextTools.splitPrecautions(TextTools.normalize(raw))
            val tags = (product.allergensTags + product.tracesTags).map { TextTools.normalize(it.substringAfter(':').replace('-', ' ')) }
            profile.customAllergies.filter { it.isNotBlank() }.forEach { custom ->
                val rx = TextTools.termRegex(TextTools.normalize(custom.trim()))
                when {
                    rx.containsMatchIn(main) || tags.any { rx.containsMatchIn(it) } ->
                        out += ProfileConflict(ConflictKind.CUSTOM, ConflictSeverity.CONTAINS, custom.trim())
                    precautions.any { rx.containsMatchIn(it) } ->
                        out += ProfileConflict(ConflictKind.CUSTOM, ConflictSeverity.MAY_CONTAIN, custom.trim())
                }
            }
        }

        val analysis = product.ingredientsAnalysisTags
        if (profile.vegan) {
            when {
                "en:non-vegan" in analysis -> out += ProfileConflict(ConflictKind.NOT_VEGAN, ConflictSeverity.CONTAINS)
                "en:maybe-vegan" in analysis || "en:vegan-status-unknown" in analysis ->
                    out += ProfileConflict(ConflictKind.NOT_VEGAN, ConflictSeverity.MAY_CONTAIN)
            }
        } else if (profile.vegetarian) {
            when {
                "en:non-vegetarian" in analysis -> out += ProfileConflict(ConflictKind.NOT_VEGETARIAN, ConflictSeverity.CONTAINS)
                "en:maybe-vegetarian" in analysis -> out += ProfileConflict(ConflictKind.NOT_VEGETARIAN, ConflictSeverity.MAY_CONTAIN)
            }
        }
        if (profile.palmOilFree) {
            when {
                "en:palm-oil" in analysis -> out += ProfileConflict(ConflictKind.PALM_OIL, ConflictSeverity.CONTAINS)
                "en:may-contain-palm-oil" in analysis -> out += ProfileConflict(ConflictKind.PALM_OIL, ConflictSeverity.MAY_CONTAIN)
            }
        }
        if (profile.lowSugar && health.negatives.any { it.type == InsightType.HIGH_SUGAR || it.type == InsightType.HIGH_ADDED_SUGAR }) {
            out += ProfileConflict(ConflictKind.HIGH_SUGAR, ConflictSeverity.PREFERENCE)
        }
        if (profile.lowSalt && health.negatives.any { it.type == InsightType.HIGH_SALT }) {
            out += ProfileConflict(ConflictKind.HIGH_SALT, ConflictSeverity.PREFERENCE)
        }
        return out
    }
}
