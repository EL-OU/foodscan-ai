package com.foodscan.ai.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CompareArrows
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.Dialpad
import androidx.compose.material.icons.rounded.Grass
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.foodscan.ai.R
import com.foodscan.ai.domain.model.GlutenStatus
import com.foodscan.ai.domain.model.HealthGrade
import com.foodscan.ai.ui.HomeViewModel
import com.foodscan.ai.ui.appViewModel
import com.foodscan.ai.ui.common.GlutenBadge
import com.foodscan.ai.ui.common.ProductImage
import com.foodscan.ai.ui.common.ScoreRing
import com.foodscan.ai.ui.navigation.Nav
import com.foodscan.ai.ui.navigation.Routes
import com.foodscan.ai.ui.theme.Brand
import java.util.Calendar

@Composable
fun HomeScreen(nav: Nav) {
    val vm = appViewModel { HomeViewModel(it) }
    val recent by vm.recent.collectAsStateWithLifecycle()
    val stats by vm.stats.collectAsStateWithLifecycle()
    val profile by vm.profile.collectAsStateWithLifecycle()
    var showManual by remember { mutableStateOf(false) }

    if (showManual) ManualBarcodeDialog(onDismiss = { showManual = false }) { showManual = false; nav.product(it) }

    LazyColumn(contentPadding = PaddingValues(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
        item {
            // Hero header with the main scan action
            Box(
                Modifier.fillMaxWidth()
                    .clip(RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp))
                    .background(Brush.linearGradient(listOf(Brand.Forest, Color(0xFF13A56A))))
                    .statusBarsPadding()
                    .padding(20.dp),
            ) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(stringResource(R.string.app_name), color = Color.White, style = MaterialTheme.typography.headlineSmall)
                            Text(stringResource(R.string.tagline), color = Color.White.copy(alpha = 0.85f), style = MaterialTheme.typography.bodyMedium)
                        }
                        IconButton(onClick = { nav.to(Routes.SETTINGS) }) {
                            Icon(Icons.Rounded.Settings, stringResource(R.string.settings), tint = Color.White)
                        }
                    }
                    Spacer(Modifier.height(20.dp))
                    Surface(
                        onClick = { nav.to(Routes.SCANNER) },
                        shape = RoundedCornerShape(24.dp),
                        color = Color.White,
                        modifier = Modifier.fillMaxWidth().height(96.dp),
                    ) {
                        Row(Modifier.padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(56.dp).clip(CircleShape).background(Brand.Forest), contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.QrCodeScanner, null, tint = Color.White, modifier = Modifier.size(30.dp))
                            }
                            Spacer(Modifier.width(16.dp))
                            Column {
                                Text(stringResource(R.string.scan_product), style = MaterialTheme.typography.titleLarge, color = Brand.Ink)
                                Text(stringResource(R.string.scan_product_sub), style = MaterialTheme.typography.bodySmall, color = Color(0xFF3F4A44))
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Surface(
                        onClick = { nav.to(Routes.SEARCH) },
                        shape = RoundedCornerShape(50),
                        color = Color.White.copy(alpha = 0.18f),
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                    ) {
                        Row(Modifier.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Search, null, tint = Color.White)
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.search_hint), color = Color.White.copy(alpha = 0.9f))
                        }
                    }
                }
            }
        }

        item {
            Row(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                QuickAction(Icons.Rounded.DocumentScanner, R.string.qa_ocr, Modifier.weight(1f)) { nav.to(Routes.OCR) }
                QuickAction(Icons.Rounded.Dialpad, R.string.qa_manual, Modifier.weight(1f)) { showManual = true }
                QuickAction(Icons.Rounded.CompareArrows, R.string.qa_compare, Modifier.weight(1f)) { nav.to(Routes.compare()) }
                QuickAction(Icons.Rounded.BarChart, R.string.qa_stats, Modifier.weight(1f)) { nav.to(Routes.STATS) }
            }
        }

        item {
            // Personal nutrition dashboard (last 7 days)
            Card(
                Modifier.padding(horizontal = 16.dp).fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
            ) {
                Column(Modifier.padding(18.dp)) {
                    Text(stringResource(R.string.dashboard_title), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
                    Spacer(Modifier.height(12.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ScoreRing(stats.avgScore, stats.avgScore?.let { HealthGrade.of(it) }, size = 72.dp, stroke = 8.dp)
                        Spacer(Modifier.width(16.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Stat(stringResource(R.string.dash_scanned, stats.scanned))
                            Stat(stringResource(R.string.dash_gluten_free, stats.glutenFree))
                            if (profile.hasAnyRestriction) Stat(stringResource(R.string.dash_conflicts, stats.conflicts))
                            else Stat(stringResource(R.string.dash_set_profile))
                        }
                    }
                }
            }
        }

        if (recent.isNotEmpty()) {
            item { SectionTitle(stringResource(R.string.recent_scans), action = stringResource(R.string.see_all)) { nav.tab(Routes.HISTORY) } }
            item {
                LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(recent, key = { it.barcode }) { h ->
                        Card(
                            Modifier.width(150.dp).clickable { nav.product(h.barcode) },
                            shape = MaterialTheme.shapes.medium,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        ) {
                            ProductImage(h.imageUrl, Modifier.fillMaxWidth().height(100.dp))
                            Column(Modifier.padding(10.dp)) {
                                Text(h.name ?: h.barcode, style = MaterialTheme.typography.labelLarge, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.height(40.dp))
                                Spacer(Modifier.height(6.dp))
                                GlutenBadge(runCatching { GlutenStatus.valueOf(h.glutenStatus) }.getOrDefault(GlutenStatus.UNKNOWN))
                            }
                        }
                    }
                }
            }
        }

        item {
            val tips = stringArrayResource(R.array.daily_tips)
            val tip = tips[Calendar.getInstance().get(Calendar.DAY_OF_YEAR) % tips.size]
            Card(
                Modifier.padding(horizontal = 16.dp).fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            ) {
                Row(Modifier.padding(18.dp)) {
                    Icon(Icons.Rounded.Lightbulb, null, tint = Color(0xFFF2B705))
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(stringResource(R.string.daily_insight), style = MaterialTheme.typography.titleSmall)
                        Spacer(Modifier.height(4.dp))
                        Text(tip, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }

        item { SectionTitle(stringResource(R.string.discover)) }
        item {
            Row(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                DiscoverCard(Icons.Rounded.Grass, R.string.gf_catalog, R.string.gf_catalog_sub, Modifier.weight(1f)) { nav.to(Routes.catalog(true)) }
                DiscoverCard(Icons.Rounded.Category, R.string.browse_categories, R.string.browse_categories_sub, Modifier.weight(1f)) { nav.to(Routes.catalog(false)) }
            }
        }
        item {
            Row(Modifier.padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Shield, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.safety_footer), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun Stat(text: String) {
    Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onPrimaryContainer, fontWeight = FontWeight.Medium)
}

@Composable
fun SectionTitle(title: String, action: String? = null, onAction: (() -> Unit)? = null) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
        if (action != null && onAction != null) {
            Text(action, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge, modifier = Modifier.clickable(onClick = onAction).padding(4.dp))
        }
    }
}

@Composable
private fun QuickAction(icon: ImageVector, label: Int, modifier: Modifier, onClick: () -> Unit) {
    Surface(onClick = onClick, modifier = modifier, shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp) {
        Column(Modifier.padding(vertical = 14.dp, horizontal = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(icon, null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(6.dp))
            Text(stringResource(label), style = MaterialTheme.typography.labelSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun DiscoverCard(icon: ImageVector, title: Int, sub: Int, modifier: Modifier, onClick: () -> Unit) {
    Surface(onClick = onClick, modifier = modifier, shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.secondaryContainer) {
        Column(Modifier.padding(16.dp)) {
            Icon(icon, null, tint = MaterialTheme.colorScheme.onSecondaryContainer)
            Spacer(Modifier.height(8.dp))
            Text(stringResource(title), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSecondaryContainer)
            Text(stringResource(sub), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f))
        }
    }
}
