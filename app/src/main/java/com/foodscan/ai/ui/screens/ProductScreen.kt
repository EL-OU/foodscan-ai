package com.foodscan.ai.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.text.format.DateFormat
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AddShoppingCart
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.CompareArrows
import androidx.compose.material.icons.rounded.Dialpad
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.foodscan.ai.R
import com.foodscan.ai.domain.model.ProductReport
import com.foodscan.ai.ui.AlternativesState
import com.foodscan.ai.ui.ProductUiState
import com.foodscan.ai.ui.ProductViewModel
import com.foodscan.ai.ui.appViewModel
import com.foodscan.ai.ui.common.GlutenBadge
import com.foodscan.ai.ui.common.LoadingState
import com.foodscan.ai.ui.common.MessageState
import com.foodscan.ai.ui.common.OfflineBanner
import com.foodscan.ai.ui.common.ProductImage
import com.foodscan.ai.ui.common.ScoreRing
import com.foodscan.ai.ui.common.SectionCard
import com.foodscan.ai.ui.common.UiText
import com.foodscan.ai.ui.navigation.Nav
import com.foodscan.ai.ui.navigation.Routes
import kotlinx.coroutines.launch
import java.util.Date

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductScreen(nav: Nav, barcode: String) {
    val vm = appViewModel(key = "product-$barcode") { ProductViewModel(it, barcode) }
    val state by vm.state.collectAsStateWithLifecycle()
    val favorite by vm.isFavorite.collectAsStateWithLifecycle()
    val alternatives by vm.alternatives.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val addedMsg = stringResource(R.string.added_to_list)

    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.product_report)) },
                navigationIcon = { IconButton(onClick = nav::back) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.back)) } },
                actions = {
                    val loaded = state as? ProductUiState.Loaded
                    if (loaded != null) {
                        IconButton(onClick = { vm.toggleFavorite(loaded.report) }) {
                            Icon(if (favorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder, stringResource(R.string.favorite))
                        }
                        IconButton(onClick = { shareReport(context, loaded.report) }) { Icon(Icons.Rounded.Share, stringResource(R.string.share)) }
                    }
                },
            )
        },
    ) { padding ->
        Box(Modifier.padding(padding).fillMaxSize()) {
            when (val s = state) {
                ProductUiState.Loading -> LoadingState(stringResource(R.string.loading_product))
                is ProductUiState.NotFound -> NotFoundContent(nav, s.barcode)
                is ProductUiState.Error -> MessageState(
                    icon = Icons.Rounded.WifiOff,
                    title = stringResource(UiText.failure(s.kind)),
                    body = stringResource(R.string.err_try_again_body),
                    actionLabel = stringResource(R.string.retry),
                    onAction = { vm.load(true) },
                    modifier = Modifier.align(Alignment.Center),
                )
                is ProductUiState.Loaded -> {
                    LaunchedEffect(s.report.product.barcode) { vm.loadAlternatives(s.report) }
                    ReportContent(
                        s, alternatives, nav,
                        onAddToList = { vm.addToShoppingList(s.report); scope.launch { snackbar.showSnackbar(addedMsg) } },
                        onRefresh = { vm.load(true) },
                    )
                }
            }
        }
    }
}

@Composable
private fun ReportContent(
    s: ProductUiState.Loaded,
    alternatives: AlternativesState,
    nav: Nav,
    onAddToList: () -> Unit,
    onRefresh: () -> Unit,
) {
    val r = s.report
    val p = r.product
    val context = LocalContext.current
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        if (s.offline) item { OfflineBanner() }
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ProductImage(p.imageUrl, Modifier.size(110.dp).clip(RoundedCornerShape(20.dp)), ContentScale.Crop)
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(p.name ?: stringResource(R.string.unnamed_product), style = MaterialTheme.typography.titleLarge, maxLines = 3, overflow = TextOverflow.Ellipsis)
                    p.brand?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                    p.quantity?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                    Text(p.barcode, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        item { ConflictBanner(r.conflicts) }
        item { GlutenHeroCard(r.gluten) }
        item { HealthCard(r.health, p.nutriscoreGrade, p.novaGroup) }
        item { AllergensCard(r.allergens) }
        item { IngredientsCard(r.ingredients, p.ingredientsText) }
        item { NutritionTable(p.nutriments, p.isBeverage) }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = onAddToList, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Rounded.AddShoppingCart, null); Spacer(Modifier.width(6.dp)); Text(stringResource(R.string.add_to_list), maxLines = 1)
                }
                OutlinedButton(onClick = { nav.to(Routes.compare(p.barcode)) }, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Rounded.CompareArrows, null); Spacer(Modifier.width(6.dp)); Text(stringResource(R.string.compare), maxLines = 1)
                }
            }
        }
        item { AlternativesSection(alternatives, nav) }
        item {
            Column {
                val updated = p.lastModifiedEpochSec?.let { DateFormat.getDateFormat(context).format(Date(it * 1000)) }
                Text(
                    stringResource(R.string.data_source_note) + (updated?.let { "\n" + stringResource(R.string.last_updated, it) } ?: ""),
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row {
                    TextButton(onClick = { openUrl(context, "https://world.openfoodfacts.org/product/${p.barcode}") }) {
                        Icon(Icons.Rounded.OpenInNew, null, Modifier.size(16.dp)); Spacer(Modifier.width(4.dp)); Text(stringResource(R.string.fix_on_off))
                    }
                    if (s.fromCache) TextButton(onClick = onRefresh) {
                        Icon(Icons.Rounded.Refresh, null, Modifier.size(16.dp)); Spacer(Modifier.width(4.dp)); Text(stringResource(R.string.refresh))
                    }
                }
            }
        }
    }
}

@Composable
private fun AlternativesSection(state: AlternativesState, nav: Nav) {
    SectionCard(stringResource(R.string.better_alternatives), icon = Icons.Rounded.SwapHoriz) {
        when (state) {
            AlternativesState.Idle, AlternativesState.Loading -> Row(verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp); Spacer(Modifier.width(10.dp))
                Text(stringResource(R.string.finding_alternatives), style = MaterialTheme.typography.bodySmall)
            }
            is AlternativesState.Error -> Text(stringResource(UiText.failure(state.kind)), style = MaterialTheme.typography.bodySmall)
            is AlternativesState.Loaded -> if (state.items.isEmpty()) {
                Text(stringResource(R.string.no_alternatives), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(state.items, key = { it.product.barcode }) { alt ->
                        Card(
                            onClick = { nav.product(alt.product.barcode) },
                            modifier = Modifier.width(150.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                        ) {
                            ProductImage(alt.product.imageUrl, Modifier.fillMaxWidth().height(90.dp))
                            Column(Modifier.padding(8.dp)) {
                                Text(alt.product.displayName, style = MaterialTheme.typography.labelLarge, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.height(40.dp))
                                Spacer(Modifier.height(4.dp))
                                GlutenBadge(alt.gluten.status)
                                Spacer(Modifier.height(6.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    ScoreRing(alt.health.score, alt.health.grade, size = 36.dp, stroke = 4.dp)
                                    Spacer(Modifier.width(6.dp))
                                    Column {
                                        alt.product.nutriments?.sugars?.let { Text(stringResource(R.string.alt_sugar, UiText.formatNumber(it)), style = MaterialTheme.typography.labelSmall) }
                                        alt.product.nutriments?.saltResolved?.let { Text(stringResource(R.string.alt_salt, UiText.formatNumber(it)), style = MaterialTheme.typography.labelSmall) }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NotFoundContent(nav: Nav, barcode: String) {
    val context = LocalContext.current
    var manual by remember { mutableStateOf(false) }
    if (manual) ManualBarcodeDialog(onDismiss = { manual = false }) { manual = false; nav.product(it) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        MessageState(Icons.Rounded.SearchOff, stringResource(R.string.not_found_title), stringResource(R.string.not_found_body, barcode))
        val options = listOf(
            NotFoundOption(Icons.Rounded.Search, R.string.search_by_name) { nav.to(Routes.SEARCH) },
            NotFoundOption(Icons.Rounded.Dialpad, R.string.enter_barcode) { manual = true },
            NotFoundOption(Icons.Rounded.DocumentScanner, R.string.photo_ingredients) { nav.to(Routes.OCR) },
            NotFoundOption(Icons.Rounded.AddPhotoAlternate, R.string.upload_image) { nav.to(Routes.OCR) },
            NotFoundOption(Icons.Rounded.OpenInNew, R.string.add_to_off) {
                openUrl(context, "https://world.openfoodfacts.org/cgi/product.pl?type=add&code=$barcode")
            },
        )
        options.forEach { o ->
            OutlinedButton(onClick = o.action, modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                Icon(o.icon, null); Spacer(Modifier.width(8.dp)); Text(stringResource(o.label), modifier = Modifier.weight(1f))
            }
        }
    }
}

private class NotFoundOption(val icon: androidx.compose.ui.graphics.vector.ImageVector, val label: Int, val action: () -> Unit)

private fun openUrl(context: Context, url: String) {
    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
}

private fun shareReport(context: Context, r: ProductReport) {
    val p = r.product
    val lines = buildList {
        add("${p.displayName}${p.brand?.let { " – $it" } ?: ""}")
        add(context.getString(R.string.share_gluten, context.getString(UiText.glutenTitle(r.gluten.status))))
        add(context.getString(R.string.share_score, r.health.score?.let { "$it/100 (${context.getString(UiText.grade(r.health.grade!!))})" } ?: context.getString(R.string.not_available)))
        if (r.allergens.contains.isNotEmpty()) add(context.getString(R.string.share_allergens, r.allergens.contains.joinToString { context.getString(UiText.allergen(it)) }))
        add("https://world.openfoodfacts.org/product/${p.barcode}")
        add(context.getString(R.string.share_footer))
    }
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, lines.joinToString("\n"))
    }
    context.startActivity(Intent.createChooser(intent, context.getString(R.string.share)))
}
