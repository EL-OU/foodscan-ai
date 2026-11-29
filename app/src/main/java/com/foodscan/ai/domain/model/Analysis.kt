package com.foodscan.ai.domain.model

// ---------------------------------------------------------------- Gluten

enum class GlutenStatus { GLUTEN_FREE, CONTAINS_GLUTEN, POSSIBLY_CONTAINS_GLUTEN, UNKNOWN }

/** How the gluten-free status was established. */
enum class GlutenVerification { CERTIFIED_SYMBOL, MANUFACTURER_LABEL, NONE }

enum class GlutenReasonType {
    CERTIFIED_SYMBOL,                // crossed-grain / AOECS / GFCO etc.
    LABELED_GLUTEN_FREE,             // "gluten-free" label from the manufacturer
    ALLERGEN_DECLARED,               // allergen list declares gluten
    GLUTEN_INGREDIENT,               // wheat, barley, rye, malt... in ingredients
    TRACES_DECLARED,                 // "may contain gluten" in traces data
    MAY_CONTAIN_STATEMENT,           // precautionary sentence in ingredient text
    OATS_NOT_GLUTEN_FREE,            // oats without gluten-free claim
    OATS_IN_GLUTEN_FREE_PRODUCT,     // gluten-free oats: note on avenin sensitivity
    UNCERTAIN_INGREDIENT,            // modified starch, HVP, soy sauce... source unknown
    GLUTEN_FREE_WHEAT_STARCH,        // Codex wheat starch (<20 ppm) in a GF-labeled product
    PROCESSED_WHEAT_DERIVATIVE,      // wheat glucose syrup / dextrose / maltodextrin (EU-exempt)
    LABEL_CONFLICT,                  // GF label but gluten ingredient listed
    NO_INGREDIENT_DATA,
    NO_GLUTEN_FOUND_NOT_VERIFIED,    // nothing found, but no GF label: NOT confirmed
    TEXT_CLAIM_UNVERIFIED,           // "gluten free" read by OCR: needs packaging check
    OCR_SOURCE,                      // analysis based on photographed text only
}

data class GlutenReason(val type: GlutenReasonType, val terms: List<String> = emptyList())

data class GlutenAnalysis(
    val status: GlutenStatus,
    val verification: GlutenVerification,
    val reasons: List<GlutenReason>,
) {
    val glutenTerms: List<String>
        get() = reasons.filter {
            it.type == GlutenReasonType.GLUTEN_INGREDIENT || it.type == GlutenReasonType.LABEL_CONFLICT
        }.flatMap { it.terms }.distinct()
}

// ---------------------------------------------------------------- Health

enum class HealthGrade(val min: Int) {
    EXCELLENT(80), GOOD(60), MODERATE(40), POOR(20), VERY_POOR(0);

    companion object {
        fun of(score: Int): HealthGrade = entries.first { score >= it.min }
    }
}

enum class InsightType(val positive: Boolean) {
    LOW_SUGAR(true), LOW_FAT(true), LOW_SAT_FAT(true), LOW_SALT(true), LOW_CALORIES(true),
    HIGH_FIBER(true), SOURCE_OF_FIBER(true), HIGH_PROTEIN(true), SOURCE_OF_PROTEIN(true),
    MINIMALLY_PROCESSED(true),
    HIGH_SUGAR(false), HIGH_ADDED_SUGAR(false), HIGH_FAT(false), HIGH_SAT_FAT(false),
    HIGH_SALT(false), HIGH_CALORIES(false), ULTRA_PROCESSED(false),
    ADDITIVES_UNDER_REVIEW(false), CONTAINS_SWEETENERS(false), CONTAINS_PRESERVATIVES(false),
}

data class NutrientInsight(val type: InsightType, val value: Double? = null, val unit: String = "g")

data class HealthScore(
    /** Null when the essential nutrition values are missing: no score is invented. */
    val score: Int?,
    val grade: HealthGrade?,
    val positives: List<NutrientInsight>,
    val negatives: List<NutrientInsight>,
    val missingNutrients: List<String>,
    val nutritionalPoints: Int?,
    val processingPenalty: Int,
    val additivePenalty: Int,
)

// ---------------------------------------------------------------- Allergens & profile

enum class Allergen(val offTag: String) {
    GLUTEN("en:gluten"),
    MILK("en:milk"),
    EGGS("en:eggs"),
    PEANUTS("en:peanuts"),
    TREE_NUTS("en:nuts"),
    SOY("en:soybeans"),
    FISH("en:fish"),
    CRUSTACEANS("en:crustaceans"),
    MOLLUSCS("en:molluscs"),
    SESAME("en:sesame-seeds"),
    MUSTARD("en:mustard"),
    CELERY("en:celery"),
    LUPIN("en:lupin"),
    SULPHITES("en:sulphur-dioxide-and-sulphites"),
}

data class AllergenReport(
    val contains: Set<Allergen>,
    val mayContain: Set<Allergen>,
    /** True when the source provides neither allergen tags nor an ingredient list. */
    val noData: Boolean,
)

data class UserProfile(
    val glutenFree: Boolean = false,
    val lactoseIntolerant: Boolean = false,
    val peanutAllergy: Boolean = false,
    val nutAllergy: Boolean = false,
    val milkAllergy: Boolean = false,
    val soyAllergy: Boolean = false,
    val eggAllergy: Boolean = false,
    val customAllergies: List<String> = emptyList(),
    val vegan: Boolean = false,
    val vegetarian: Boolean = false,
    val lowSugar: Boolean = false,
    val lowSalt: Boolean = false,
    val palmOilFree: Boolean = false,
) {
    val hasAnyRestriction: Boolean
        get() = glutenFree || lactoseIntolerant || peanutAllergy || nutAllergy || milkAllergy ||
            soyAllergy || eggAllergy || customAllergies.isNotEmpty() || vegan || vegetarian ||
            lowSugar || lowSalt || palmOilFree
}

enum class ConflictKind {
    GLUTEN, GLUTEN_UNVERIFIED, LACTOSE, MILK, PEANUTS, TREE_NUTS, SOY, EGGS, CUSTOM,
    NOT_VEGAN, NOT_VEGETARIAN, HIGH_SUGAR, HIGH_SALT, PALM_OIL,
}

enum class ConflictSeverity { CONTAINS, MAY_CONTAIN, UNVERIFIED, PREFERENCE }

data class ProfileConflict(val kind: ConflictKind, val severity: ConflictSeverity, val detail: String? = null)

// ---------------------------------------------------------------- Ingredients

enum class SafetyLevel { GENERALLY_SAFE, SAFE_IN_MODERATION, SENSITIVE_PEOPLE, UNDER_REVIEW, UNKNOWN }

enum class GlutenFlag { YES, NO, DEPENDS_ON_SOURCE, UNKNOWN }

data class IngredientInsight(
    val name: String,
    val percent: Double?,
    val knowledgeId: String?,
    val whatItIs: String?,
    val purpose: String?,
    val safety: SafetyLevel,
    val concerns: String?,
    val gluten: GlutenFlag,
    val allergens: Set<Allergen>,
    val isAdditive: Boolean,
    val needsVerification: Boolean,
)

/** Everything the product screen shows, computed once. */
data class ProductReport(
    val product: Product,
    val gluten: GlutenAnalysis,
    val health: HealthScore,
    val allergens: AllergenReport,
    val ingredients: List<IngredientInsight>,
    val conflicts: List<ProfileConflict>,
)
