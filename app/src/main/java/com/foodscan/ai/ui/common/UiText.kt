package com.foodscan.ai.ui.common

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.foodscan.ai.R
import com.foodscan.ai.data.FailureKind
import com.foodscan.ai.data.FoodCategory
import com.foodscan.ai.domain.model.Allergen
import com.foodscan.ai.domain.model.ConflictKind
import com.foodscan.ai.domain.model.ConflictSeverity
import com.foodscan.ai.domain.model.GlutenFlag
import com.foodscan.ai.domain.model.GlutenReason
import com.foodscan.ai.domain.model.GlutenReasonType
import com.foodscan.ai.domain.model.GlutenStatus
import com.foodscan.ai.domain.model.GlutenVerification
import com.foodscan.ai.domain.model.HealthGrade
import com.foodscan.ai.domain.model.InsightType
import com.foodscan.ai.domain.model.NutrientInsight
import com.foodscan.ai.domain.model.ProfileConflict
import com.foodscan.ai.domain.model.SafetyLevel
import java.text.NumberFormat

/** Maps analysis results to localised text. Domain code stays free of Android resources. */
object UiText {

    fun glutenTitle(s: GlutenStatus) = when (s) {
        GlutenStatus.GLUTEN_FREE -> R.string.gluten_free
        GlutenStatus.CONTAINS_GLUTEN -> R.string.contains_gluten
        GlutenStatus.POSSIBLY_CONTAINS_GLUTEN -> R.string.possibly_gluten
        GlutenStatus.UNKNOWN -> R.string.gluten_unknown
    }

    fun glutenSubtitle(s: GlutenStatus) = when (s) {
        GlutenStatus.GLUTEN_FREE -> R.string.gluten_free_sub
        GlutenStatus.CONTAINS_GLUTEN -> R.string.contains_gluten_sub
        GlutenStatus.POSSIBLY_CONTAINS_GLUTEN -> R.string.possibly_gluten_sub
        GlutenStatus.UNKNOWN -> R.string.gluten_unknown_sub
    }

    fun verification(v: GlutenVerification) = when (v) {
        GlutenVerification.CERTIFIED_SYMBOL -> R.string.verif_certified
        GlutenVerification.MANUFACTURER_LABEL -> R.string.verif_label
        GlutenVerification.NONE -> R.string.verif_none
    }

    @Composable
    fun reason(r: GlutenReason): String {
        val terms = r.terms.joinToString(", ")
        return when (r.type) {
            GlutenReasonType.CERTIFIED_SYMBOL -> stringResource(R.string.reason_certified)
            GlutenReasonType.LABELED_GLUTEN_FREE -> stringResource(R.string.reason_labeled)
            GlutenReasonType.ALLERGEN_DECLARED -> stringResource(R.string.reason_allergen_declared)
            GlutenReasonType.GLUTEN_INGREDIENT -> stringResource(R.string.reason_gluten_ingredient, terms)
            GlutenReasonType.TRACES_DECLARED -> stringResource(R.string.reason_traces)
            GlutenReasonType.MAY_CONTAIN_STATEMENT -> stringResource(R.string.reason_may_contain, terms)
            GlutenReasonType.OATS_NOT_GLUTEN_FREE -> stringResource(R.string.reason_oats)
            GlutenReasonType.OATS_IN_GLUTEN_FREE_PRODUCT -> stringResource(R.string.reason_gf_oats)
            GlutenReasonType.UNCERTAIN_INGREDIENT -> stringResource(R.string.reason_uncertain, terms)
            GlutenReasonType.GLUTEN_FREE_WHEAT_STARCH -> stringResource(R.string.reason_wheat_starch)
            GlutenReasonType.PROCESSED_WHEAT_DERIVATIVE -> stringResource(R.string.reason_exempt, terms)
            GlutenReasonType.LABEL_CONFLICT -> stringResource(R.string.reason_conflict, terms.ifEmpty { "—" })
            GlutenReasonType.NO_INGREDIENT_DATA -> stringResource(R.string.reason_no_data)
            GlutenReasonType.NO_GLUTEN_FOUND_NOT_VERIFIED -> stringResource(R.string.reason_not_verified)
            GlutenReasonType.TEXT_CLAIM_UNVERIFIED -> stringResource(R.string.reason_text_claim)
            GlutenReasonType.OCR_SOURCE -> stringResource(R.string.reason_ocr)
        }
    }

    fun grade(g: HealthGrade) = when (g) {
        HealthGrade.EXCELLENT -> R.string.grade_excellent
        HealthGrade.GOOD -> R.string.grade_good
        HealthGrade.MODERATE -> R.string.grade_moderate
        HealthGrade.POOR -> R.string.grade_poor
        HealthGrade.VERY_POOR -> R.string.grade_very_poor
    }

    fun gradeExplanation(g: HealthGrade) = when (g) {
        HealthGrade.EXCELLENT -> R.string.grade_excellent_expl
        HealthGrade.GOOD -> R.string.grade_good_expl
        HealthGrade.MODERATE -> R.string.grade_moderate_expl
        HealthGrade.POOR -> R.string.grade_poor_expl
        HealthGrade.VERY_POOR -> R.string.grade_very_poor_expl
    }

    private fun fmt(v: Double?): String = v?.let {
        NumberFormat.getNumberInstance().apply { maximumFractionDigits = if (it < 10) 1 else 0 }.format(it)
    } ?: "—"

    @Composable
    fun insight(i: NutrientInsight): String {
        val v = fmt(i.value)
        return when (i.type) {
            InsightType.LOW_SUGAR -> stringResource(R.string.ins_low_sugar, v)
            InsightType.LOW_FAT -> stringResource(R.string.ins_low_fat, v)
            InsightType.LOW_SAT_FAT -> stringResource(R.string.ins_low_sat_fat, v)
            InsightType.LOW_SALT -> stringResource(R.string.ins_low_salt, v)
            InsightType.LOW_CALORIES -> stringResource(R.string.ins_low_cal, v)
            InsightType.HIGH_FIBER -> stringResource(R.string.ins_high_fiber, v)
            InsightType.SOURCE_OF_FIBER -> stringResource(R.string.ins_source_fiber, v)
            InsightType.HIGH_PROTEIN -> stringResource(R.string.ins_high_protein, v)
            InsightType.SOURCE_OF_PROTEIN -> stringResource(R.string.ins_source_protein, v)
            InsightType.MINIMALLY_PROCESSED -> stringResource(R.string.ins_minimally_processed)
            InsightType.HIGH_SUGAR -> stringResource(R.string.ins_high_sugar, v)
            InsightType.HIGH_ADDED_SUGAR -> stringResource(R.string.ins_high_added_sugar, v)
            InsightType.HIGH_FAT -> stringResource(R.string.ins_high_fat, v)
            InsightType.HIGH_SAT_FAT -> stringResource(R.string.ins_high_sat_fat, v)
            InsightType.HIGH_SALT -> stringResource(R.string.ins_high_salt, v)
            InsightType.HIGH_CALORIES -> stringResource(R.string.ins_high_cal, v)
            InsightType.ULTRA_PROCESSED -> stringResource(R.string.ins_ultra_processed)
            InsightType.ADDITIVES_UNDER_REVIEW -> stringResource(R.string.ins_additives_review, i.value?.toInt() ?: 0)
            InsightType.CONTAINS_SWEETENERS -> stringResource(R.string.ins_sweeteners)
            InsightType.CONTAINS_PRESERVATIVES -> stringResource(R.string.ins_preservatives)
        }
    }

    fun allergen(a: Allergen) = when (a) {
        Allergen.GLUTEN -> R.string.al_gluten
        Allergen.MILK -> R.string.al_milk
        Allergen.EGGS -> R.string.al_eggs
        Allergen.PEANUTS -> R.string.al_peanuts
        Allergen.TREE_NUTS -> R.string.al_nuts
        Allergen.SOY -> R.string.al_soy
        Allergen.FISH -> R.string.al_fish
        Allergen.CRUSTACEANS -> R.string.al_crustaceans
        Allergen.MOLLUSCS -> R.string.al_molluscs
        Allergen.SESAME -> R.string.al_sesame
        Allergen.MUSTARD -> R.string.al_mustard
        Allergen.CELERY -> R.string.al_celery
        Allergen.LUPIN -> R.string.al_lupin
        Allergen.SULPHITES -> R.string.al_sulphites
    }

    @Composable
    fun conflict(c: ProfileConflict): String {
        val what = when (c.kind) {
            ConflictKind.GLUTEN -> stringResource(R.string.al_gluten)
            ConflictKind.GLUTEN_UNVERIFIED -> return stringResource(R.string.conf_gluten_unverified)
            ConflictKind.LACTOSE -> stringResource(R.string.conf_lactose)
            ConflictKind.MILK -> stringResource(R.string.al_milk)
            ConflictKind.PEANUTS -> stringResource(R.string.al_peanuts)
            ConflictKind.TREE_NUTS -> stringResource(R.string.al_nuts)
            ConflictKind.SOY -> stringResource(R.string.al_soy)
            ConflictKind.EGGS -> stringResource(R.string.al_eggs)
            ConflictKind.CUSTOM -> c.detail.orEmpty()
            ConflictKind.NOT_VEGAN -> return stringResource(
                if (c.severity == ConflictSeverity.CONTAINS) R.string.conf_not_vegan else R.string.conf_maybe_vegan,
            )
            ConflictKind.NOT_VEGETARIAN -> return stringResource(
                if (c.severity == ConflictSeverity.CONTAINS) R.string.conf_not_vegetarian else R.string.conf_maybe_vegetarian,
            )
            ConflictKind.HIGH_SUGAR -> return stringResource(R.string.conf_high_sugar)
            ConflictKind.HIGH_SALT -> return stringResource(R.string.conf_high_salt)
            ConflictKind.PALM_OIL -> return stringResource(
                if (c.severity == ConflictSeverity.CONTAINS) R.string.conf_palm_oil else R.string.conf_maybe_palm_oil,
            )
        }
        return stringResource(
            if (c.severity == ConflictSeverity.CONTAINS) R.string.conf_contains else R.string.conf_may_contain, what,
        )
    }

    fun safety(s: SafetyLevel) = when (s) {
        SafetyLevel.GENERALLY_SAFE -> R.string.safety_safe
        SafetyLevel.SAFE_IN_MODERATION -> R.string.safety_moderation
        SafetyLevel.SENSITIVE_PEOPLE -> R.string.safety_sensitive
        SafetyLevel.UNDER_REVIEW -> R.string.safety_review
        SafetyLevel.UNKNOWN -> R.string.safety_unknown
    }

    fun glutenFlag(f: GlutenFlag) = when (f) {
        GlutenFlag.YES -> R.string.flag_gluten_yes
        GlutenFlag.NO -> R.string.flag_gluten_no
        GlutenFlag.DEPENDS_ON_SOURCE -> R.string.flag_gluten_depends
        GlutenFlag.UNKNOWN -> R.string.flag_gluten_unknown
    }

    fun failure(k: FailureKind) = when (k) {
        FailureKind.NO_CONNECTION -> R.string.err_no_connection
        FailureKind.SERVER -> R.string.err_server
        FailureKind.RATE_LIMITED -> R.string.err_rate_limited
        FailureKind.UNKNOWN -> R.string.err_unknown
    }

    fun category(c: FoodCategory) = when (c) {
        FoodCategory.BREAKFAST_CEREALS -> R.string.cat_cereals
        FoodCategory.BREADS -> R.string.cat_breads
        FoodCategory.PASTAS -> R.string.cat_pastas
        FoodCategory.BISCUITS -> R.string.cat_biscuits
        FoodCategory.SNACKS -> R.string.cat_snacks
        FoodCategory.CHOCOLATES -> R.string.cat_chocolates
        FoodCategory.DAIRIES -> R.string.cat_dairies
        FoodCategory.BEVERAGES -> R.string.cat_beverages
        FoodCategory.SAUCES -> R.string.cat_sauces
        FoodCategory.FLOURS -> R.string.cat_flours
        FoodCategory.PLANT_MILKS -> R.string.cat_plant_milks
        FoodCategory.FROZEN -> R.string.cat_frozen
    }

    fun formatNumber(v: Double?): String = fmt(v)
}
