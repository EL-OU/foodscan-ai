package com.foodscan.ai.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CompareArrows
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material.icons.rounded.Timeline
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.foodscan.ai.R
import com.foodscan.ai.domain.model.GlutenStatus
import com.foodscan.ai.domain.model.HealthGrade
import com.foodscan.ai.domain.model.ProductReport
import com.foodscan.ai.ui.CompareViewModel
import com.foodscan.ai.ui.StatsViewModel
import com.foodscan.ai.ui.appViewModel
import com.foodscan.ai.ui.common.GlutenBadge
import com.foodscan.ai.ui.common.LoadingState
import com.foodscan.ai.ui.common.MessageState
import com.foodscan.ai.ui.common.ProductImage
import com.foodscan.ai.ui.common.ScoreRing
import com.foodscan.ai.ui.common.SectionCard
import com.foodscan.ai.ui.common.UiText
import com.foodscan.ai.ui.navigation.Nav
import com.foodscan.ai.ui.theme.StatusColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CompareScreen(nav: Nav, first: String?) {
    val vm = appViewModel(key = "compare-$first") { CompareViewModel(it, first) }
    val history by vm.history.collectAsStateWithLifecycle()
    val slots by vm.slots.collectAsStateWithLifecycle()
    val loading by vm.loading.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.compare_products)) },
                navigationIcon = { IconButton(onClick = nav::back) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.back)) } },
            )
        },
    ) { padding ->
        if (history.isEmpty()) {
            Box(Modifier.padding(padding).fillMaxSize(), contentAlignment = Alignment.Center) {
                MessageState(Icons.Rounded.CompareArrows, stringResource(R.string.compare_empty), stringResource(R.string.compare_empty_body))
            }
            return@Scaffold
        }
        Column(Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                listOf(0, 1).forEach { slot ->
                    val r = if (slot == 0) slots.first else slots.second
                    var open by remember { mutableStateOf(false) }
                    Box(Modifier.weight(1f)) {
                        OutlinedButton(onClick = { open = true }, modifier = Modifier.fillMaxWidth()) {
                            Text(r?.product?.displayName ?: stringResource(R.string.choose_product), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
                            history.forEach { h ->
                                DropdownMenuItem(text = { Text(h.name ?: h.barcode, maxLines = 1) }, onClick = { open = false; vm.pick(slot, h.barcode) })
                            }
                        }
                    }
                }
            }
            if (loading) LinearProgressIndicator(Modifier.fillMaxWidth())
            val a = slots.first
            val b = slots.second
            if (a != null && b != null) CompareTable(a, b)
            else Text(stringResource(R.string.compare_pick_two), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun CompareTable(a: ProductReport, b: ProductReport) {
    SectionCard(stringResource(R.string.side_by_side)) {
        Row {
            listOf(a, b).forEach { r ->
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    ProductImage(r.product.imageUrl, Modifier.size(80.dp).clip(RoundedCornerShape(14.dp)))
                    Spacer(Modifier.height(6.dp))
                    Text(r.product.displayName, style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Spacer(Modifier.height(6.dp))
                    GlutenBadge(r.gluten.status)
                    Spacer(Modifier.height(6.dp))
                    ScoreRing(r.health.score, r.health.grade, size = 64.dp, stroke = 7.dp)
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        val na = a.product.nutriments
        val nb = b.product.nutriments
        // lowerIsBetter = true for nutrients to limit
        CompareRow(stringResource(R.string.n_energy), na?.energyKcalResolved, nb?.energyKcalResolved, "kcal", lowerIsBetter = true)
        CompareRow(stringResource(R.string.n_sugars), na?.sugars, nb?.sugars, "g", true)
        CompareRow(stringResource(R.string.n_fat), na?.fat, nb?.fat, "g", true)
        CompareRow(stringResource(R.string.n_sat_fat), na?.saturatedFat, nb?.saturatedFat, "g", true)
        CompareRow(stringResource(R.string.n_salt), na?.saltResolved, nb?.saltResolved, "g", true)
        CompareRow(stringResource(R.string.n_fiber), na?.fiber, nb?.fiber, "g", false)
        CompareRow(stringResource(R.string.n_protein), na?.proteins, nb?.proteins, "g", false)
        CompareRow(stringResource(R.string.additives), a.ingredients.count { it.isAdditive }.toDouble(), b.ingredients.count { it.isAdditive }.toDouble(), "", true)
        CompareRow(stringResource(R.string.allergens), a.allergens.contains.size.toDouble(), b.allergens.contains.size.toDouble(), "", true)
        Spacer(Modifier.height(8.dp))
        Text(stringResource(R.string.per_100), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun CompareRow(label: String, a: Double?, b: Double?, unit: String, lowerIsBetter: Boolean) {
    val better = if (a == null || b == null || a == b) 0 else if ((a < b) == lowerIsBetter) -1 else 1
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        CompareValue(a, unit, better == -1, Modifier.weight(1f))
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center, modifier = Modifier.weight(1.2f))
        CompareValue(b, unit, better == 1, Modifier.weight(1f))
    }
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
}

@Composable
private fun CompareValue(v: Double?, unit: String, best: Boolean, modifier: Modifier) {
    Text(
        v?.let { "${UiText.formatNumber(it)} $unit".trim() } ?: "—",
        modifier = modifier, textAlign = TextAlign.Center,
        fontWeight = if (best) FontWeight.Bold else FontWeight.Normal,
        color = if (best) StatusColors.GlutenFree else MaterialTheme.colorScheme.onSurface,
    )
}

// ------------------------------------------------------------------------ Stats

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatsScreen(nav: Nav) {
    val vm = appViewModel { StatsViewModel(it) }
    val stats by vm.stats.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.nutrition_stats)) },
                navigationIcon = { IconButton(onClick = nav::back) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.back)) } },
            )
        },
    ) { padding ->
        val s = stats
        when {
            s == null -> Box(Modifier.padding(padding)) { LoadingState() }
            s.total == 0 -> Box(Modifier.padding(padding).fillMaxSize(), contentAlignment = Alignment.Center) {
                MessageState(Icons.Rounded.BarChart, stringResource(R.string.stats_empty), stringResource(R.string.history_empty_body))
            }
            else -> Column(Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                SectionCard(stringResource(R.string.overview), icon = Icons.Rounded.BarChart) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ScoreRing(s.avgScore, s.avgScore?.let { HealthGrade.of(it) })
                        Spacer(Modifier.width(16.dp))
                        Column {
                            Text(stringResource(R.string.stats_total, s.total), style = MaterialTheme.typography.titleMedium)
                            Text(stringResource(R.string.stats_avg), style = MaterialTheme.typography.bodySmall)
                            Text(stringResource(R.string.dash_conflicts, s.conflicts), style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
                SectionCard(stringResource(R.string.gluten_breakdown), icon = Icons.Rounded.PieChart) {
                    GlutenStatus.entries.forEach { g ->
                        val count = s.byGluten[g] ?: 0
                        Row(Modifier.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.width(150.dp)) { GlutenBadge(g) }
                            LinearProgressIndicator(
                                progress = { if (s.total == 0) 0f else count / s.total.toFloat() },
                                modifier = Modifier.weight(1f).height(10.dp).clip(RoundedCornerShape(5.dp)),
                                color = StatusColors.of(g), trackColor = MaterialTheme.colorScheme.surfaceVariant,
                            )
                            Text("  $count", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
                SectionCard(stringResource(R.string.score_distribution), icon = Icons.Rounded.BarChart) {
                    val grades = listOf(HealthGrade.VERY_POOR, HealthGrade.POOR, HealthGrade.MODERATE, HealthGrade.GOOD, HealthGrade.EXCELLENT)
                    BarChart(s.gradeBuckets, grades.map { StatusColors.of(it) })
                    Row(Modifier.fillMaxWidth()) {
                        grades.forEach { Text(stringResource(UiText.grade(it)), Modifier.weight(1f), style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center, maxLines = 2) }
                    }
                }
                SectionCard(stringResource(R.string.last_7_days), icon = Icons.Rounded.Timeline) {
                    BarChart(s.last7Days, List(7) { MaterialTheme.colorScheme.primary })
                }
            }
        }
    }
}

@Composable
private fun BarChart(values: List<Int>, colors: List<Color>) {
    val max = (values.maxOrNull() ?: 0).coerceAtLeast(1)
    val track = MaterialTheme.colorScheme.surfaceVariant
    Canvas(Modifier.fillMaxWidth().height(120.dp).padding(vertical = 8.dp)) {
        val slot = size.width / values.size
        val barW = slot * 0.6f
        values.forEachIndexed { i, v ->
            val x = i * slot + (slot - barW) / 2
            drawRoundRect(track, Offset(x, 0f), Size(barW, size.height), CornerRadius(12f))
            val h = size.height * v / max
            if (v > 0) drawRoundRect(colors[i], Offset(x, size.height - h), Size(barW, h), CornerRadius(12f))
        }
    }
}
