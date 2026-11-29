package com.foodscan.ai.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Biotech
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.ReportProblem
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.foodscan.ai.R
import com.foodscan.ai.domain.model.AllergenReport
import com.foodscan.ai.domain.model.ConflictSeverity
import com.foodscan.ai.domain.model.GlutenAnalysis
import com.foodscan.ai.domain.model.GlutenFlag
import com.foodscan.ai.domain.model.GlutenVerification
import com.foodscan.ai.domain.model.HealthScore
import com.foodscan.ai.domain.model.IngredientInsight
import com.foodscan.ai.domain.model.Nutriments
import com.foodscan.ai.domain.model.ProfileConflict
import com.foodscan.ai.domain.model.SafetyLevel
import com.foodscan.ai.ui.common.Dot
import com.foodscan.ai.ui.common.ScoreRing
import com.foodscan.ai.ui.common.SectionCard
import com.foodscan.ai.ui.common.UiText
import com.foodscan.ai.ui.common.glutenIcon
import com.foodscan.ai.ui.theme.StatusColors

/** Large, unmistakable gluten verdict with its reasons. */
@Composable
fun GlutenHeroCard(analysis: GlutenAnalysis, modifier: Modifier = Modifier) {
    val color = StatusColors.of(analysis.status)
    Surface(
        modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = color.copy(alpha = 0.10f),
        border = androidx.compose.foundation.BorderStroke(2.dp, color),
    ) {
        Column(Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(56.dp).clip(CircleShape).background(color), contentAlignment = Alignment.Center) {
                    Icon(glutenIcon(analysis.status), null, tint = Color.White, modifier = Modifier.size(34.dp))
                }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(stringResource(UiText.glutenTitle(analysis.status)).uppercase(), color = color, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
                    Text(stringResource(UiText.glutenSubtitle(analysis.status)), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                }
            }
            if (analysis.verification != GlutenVerification.NONE) {
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Verified, null, tint = color, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(UiText.verification(analysis.verification)), style = MaterialTheme.typography.labelLarge, color = color)
                }
            }
            Spacer(Modifier.height(12.dp))
            Text(stringResource(R.string.why_this_result), style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(6.dp))
            analysis.reasons.forEach { r ->
                Row(Modifier.padding(vertical = 3.dp)) {
                    Text("•", color = color, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.width(8.dp))
                    Text(UiText.reason(r), style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}

@Composable
fun ConflictBanner(conflicts: List<ProfileConflict>, modifier: Modifier = Modifier) {
    if (conflicts.isEmpty()) return
    val strong = conflicts.any { it.severity == ConflictSeverity.CONTAINS }
    val color = if (strong) StatusColors.Contains else StatusColors.Possible
    Surface(modifier.fillMaxWidth(), shape = MaterialTheme.shapes.medium, color = color) {
        Column(Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.ReportProblem, null, tint = Color.White)
                Spacer(Modifier.width(8.dp))
                Text(
                    stringResource(if (strong) R.string.not_suitable_for_you else R.string.check_before_eating),
                    color = Color.White, style = MaterialTheme.typography.titleMedium,
                )
            }
            Spacer(Modifier.height(6.dp))
            conflicts.forEach { Text("• " + UiText.conflict(it), color = Color.White, style = MaterialTheme.typography.bodyMedium) }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HealthCard(health: HealthScore, nutriscore: String?, nova: Int?) {
    SectionCard(stringResource(R.string.health_score), icon = Icons.Rounded.Favorite) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ScoreRing(health.score, health.grade, size = 96.dp, stroke = 10.dp)
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                if (health.grade != null) {
                    Text(stringResource(UiText.grade(health.grade)), style = MaterialTheme.typography.titleLarge, color = StatusColors.of(health.grade))
                    Text(stringResource(UiText.gradeExplanation(health.grade)), style = MaterialTheme.typography.bodySmall)
                } else {
                    Text(stringResource(R.string.score_unavailable), style = MaterialTheme.typography.titleMedium)
                    Text(stringResource(R.string.score_unavailable_body), style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        if (health.positives.isNotEmpty() || health.negatives.isNotEmpty()) {
            Spacer(Modifier.height(14.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                health.positives.forEach { InsightChip(UiText.insight(it), positive = true) }
                health.negatives.forEach { InsightChip(UiText.insight(it), positive = false) }
            }
        }
        if (health.score != null && (health.processingPenalty > 0 || health.additivePenalty > 0)) {
            Spacer(Modifier.height(10.dp))
            Text(
                stringResource(R.string.score_deductions, health.processingPenalty + health.additivePenalty),
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (nutriscore != null || nova != null) {
            Spacer(Modifier.height(10.dp))
            Text(
                listOfNotNull(
                    nutriscore?.let { stringResource(R.string.nutriscore_from_off, it.uppercase()) },
                    nova?.let { stringResource(R.string.nova_from_off, it) },
                ).joinToString("  ·  "),
                style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(stringResource(R.string.gf_not_healthy_note), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun InsightChip(text: String, positive: Boolean) {
    val color = if (positive) StatusColors.GlutenFree else StatusColors.Contains
    Row(
        Modifier.clip(MaterialTheme.shapes.small).background(color.copy(alpha = 0.12f)).padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(if (positive) Icons.Rounded.Add else Icons.Rounded.Remove, null, tint = color, modifier = Modifier.size(14.dp))
        Spacer(Modifier.width(4.dp))
        Text(text, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface)
    }
}

private enum class Level { LOW, MEDIUM, HIGH }

@Composable
fun NutritionTable(n: Nutriments?, beverage: Boolean) {
    SectionCard(stringResource(if (beverage) R.string.nutrition_per_100ml else R.string.nutrition_per_100g), icon = Icons.Rounded.TableChart) {
        if (n == null) {
            Text(stringResource(R.string.nutrition_unavailable), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            return@SectionCard
        }
        fun lvl(v: Double?, low: Double, high: Double) = v?.let { if (it <= low) Level.LOW else if (it > high) Level.HIGH else Level.MEDIUM }
        val energy = listOfNotNull(
            n.energyKcalResolved?.let { "${UiText.formatNumber(it)} kcal" },
            n.energyKjResolved?.let { "${UiText.formatNumber(it)} kJ" },
        ).joinToString(" / ").ifEmpty { null }
        NutrientRow(stringResource(R.string.n_energy), energy, null)
        NutrientRow(stringResource(R.string.n_fat), n.fat?.let { "${UiText.formatNumber(it)} g" }, lvl(n.fat, if (beverage) 1.5 else 3.0, if (beverage) 8.75 else 17.5))
        NutrientRow(stringResource(R.string.n_sat_fat), n.saturatedFat?.let { "${UiText.formatNumber(it)} g" }, lvl(n.saturatedFat, if (beverage) 0.75 else 1.5, if (beverage) 2.5 else 5.0), indent = true)
        NutrientRow(stringResource(R.string.n_carbs), n.carbohydrates?.let { "${UiText.formatNumber(it)} g" }, null)
        NutrientRow(stringResource(R.string.n_sugars), n.sugars?.let { "${UiText.formatNumber(it)} g" }, lvl(n.sugars, if (beverage) 2.5 else 5.0, if (beverage) 11.25 else 22.5), indent = true)
        if (n.addedSugars != null) NutrientRow(stringResource(R.string.n_added_sugars), "${UiText.formatNumber(n.addedSugars)} g", null, indent = true)
        NutrientRow(stringResource(R.string.n_fiber), n.fiber?.let { "${UiText.formatNumber(it)} g" }, null)
        NutrientRow(stringResource(R.string.n_protein), n.proteins?.let { "${UiText.formatNumber(it)} g" }, null)
        NutrientRow(stringResource(R.string.n_salt), n.saltResolved?.let { "${UiText.formatNumber(it)} g" }, lvl(n.saltResolved, 0.3, if (beverage) 0.75 else 1.5))
        NutrientRow(stringResource(R.string.n_sodium), n.sodiumMgResolved?.let { "${UiText.formatNumber(it)} mg" }, null, indent = true)
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Legend(StatusColors.GlutenFree, stringResource(R.string.level_low))
            Legend(Color(0xFFF2B705), stringResource(R.string.level_medium))
            Legend(StatusColors.Contains, stringResource(R.string.level_high))
        }
    }
}

@Composable
private fun Legend(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Dot(color, 8.dp); Spacer(Modifier.width(4.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun NutrientRow(label: String, value: String?, level: Level?, indent: Boolean = false) {
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp, horizontal = 0.dp).padding(start = if (indent) 14.dp else 0.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f), color = if (indent) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface)
        Text(value ?: stringResource(R.string.not_available), style = MaterialTheme.typography.bodyMedium, fontWeight = if (value != null) FontWeight.SemiBold else FontWeight.Normal,
            color = if (value != null) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant)
        if (level != null) {
            Spacer(Modifier.width(8.dp))
            Dot(when (level) { Level.LOW -> StatusColors.GlutenFree; Level.MEDIUM -> Color(0xFFF2B705); Level.HIGH -> StatusColors.Contains })
        }
    }
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AllergensCard(report: AllergenReport) {
    SectionCard(stringResource(R.string.allergens), icon = Icons.Rounded.WarningAmber) {
        if (report.noData) {
            Text(stringResource(R.string.allergens_no_data), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            return@SectionCard
        }
        if (report.contains.isEmpty() && report.mayContain.isEmpty()) {
            Text(stringResource(R.string.allergens_none_found), style = MaterialTheme.typography.bodyMedium)
            return@SectionCard
        }
        if (report.contains.isNotEmpty()) {
            Text(stringResource(R.string.contains), style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.height(6.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                report.contains.forEach { AllergenPill(stringResource(UiText.allergen(it)), StatusColors.Contains) }
            }
        }
        if (report.mayContain.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            Text(stringResource(R.string.may_contain), style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.height(6.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                report.mayContain.forEach { AllergenPill(stringResource(UiText.allergen(it)), StatusColors.Possible) }
            }
        }
    }
}

@Composable
private fun AllergenPill(text: String, color: Color) {
    Text(
        text,
        modifier = Modifier.clip(MaterialTheme.shapes.small).border(1.dp, color, MaterialTheme.shapes.small).background(color.copy(alpha = 0.1f)).padding(horizontal = 10.dp, vertical = 5.dp),
        style = MaterialTheme.typography.labelLarge, color = color,
    )
}

@Composable
fun IngredientsCard(ingredients: List<IngredientInsight>, rawText: String?) {
    SectionCard(stringResource(R.string.ingredient_analysis), icon = Icons.Rounded.Biotech) {
        if (ingredients.isEmpty()) {
            Text(stringResource(R.string.ingredients_unavailable), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            return@SectionCard
        }
        val flagged = ingredients.count { it.gluten == GlutenFlag.YES || it.safety == SafetyLevel.UNDER_REVIEW || it.needsVerification && it.gluten == GlutenFlag.DEPENDS_ON_SOURCE }
        Text(stringResource(R.string.ingredients_summary, ingredients.size, ingredients.count { it.isAdditive }, flagged),
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(8.dp))
        ingredients.forEach { IngredientRow(it) }
        if (!rawText.isNullOrBlank()) {
            var showRaw by remember { mutableStateOf(false) }
            TextButton(onClick = { showRaw = !showRaw }) { Text(stringResource(if (showRaw) R.string.hide_full_list else R.string.show_full_list)) }
            AnimatedVisibility(showRaw) { Text(rawText.replace("_", ""), style = MaterialTheme.typography.bodySmall) }
        }
    }
}

@Composable
private fun IngredientRow(i: IngredientInsight) {
    var open by remember { mutableStateOf(false) }
    val accent = when {
        i.gluten == GlutenFlag.YES -> StatusColors.Contains
        i.safety == SafetyLevel.UNDER_REVIEW -> StatusColors.Possible
        i.gluten == GlutenFlag.DEPENDS_ON_SOURCE -> StatusColors.Possible
        i.allergens.isNotEmpty() -> StatusColors.Possible
        else -> StatusColors.GlutenFree.copy(alpha = if (i.knowledgeId == null) 0.35f else 1f)
    }
    Column(Modifier.fillMaxWidth().clip(MaterialTheme.shapes.small).clickable { open = !open }.padding(vertical = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Dot(accent)
            Spacer(Modifier.width(10.dp))
            Text(
                i.name + (i.percent?.let { " (${UiText.formatNumber(it)} %)" } ?: ""),
                style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f),
                fontWeight = if (i.gluten == GlutenFlag.YES) FontWeight.Bold else FontWeight.Normal,
            )
            if (i.gluten == GlutenFlag.YES) Text(stringResource(R.string.al_gluten), color = StatusColors.Contains, style = MaterialTheme.typography.labelSmall)
            Icon(if (open) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        AnimatedVisibility(open) {
            Column(Modifier.padding(start = 20.dp, top = 6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (i.whatItIs != null) {
                    Detail(stringResource(R.string.ing_what), i.whatItIs)
                    i.purpose?.let { Detail(stringResource(R.string.ing_purpose), it) }
                    Detail(stringResource(R.string.ing_safety), stringResource(UiText.safety(i.safety)))
                    i.concerns?.let { Detail(stringResource(R.string.ing_concerns), it) }
                } else {
                    Row {
                        Icon(Icons.Rounded.Info, null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.ing_no_reference), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Detail(stringResource(R.string.ing_gluten), stringResource(UiText.glutenFlag(i.gluten)))
                Detail(
                    stringResource(R.string.ing_allergens),
                    stringResource(R.string.none_detected),
                    allergenIds = i.allergens.map { UiText.allergen(it) },
                )
            }
        }
    }
}

@Composable
private fun Detail(label: String, value: String, allergenIds: List<Int> = emptyList()) {
    val text = if (allergenIds.isNotEmpty()) allergenIds.map { stringResource(it) }.joinToString(", ") else value
    Row {
        Text("$label: ", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
        Text(text, style = MaterialTheme.typography.bodySmall)
    }
}
