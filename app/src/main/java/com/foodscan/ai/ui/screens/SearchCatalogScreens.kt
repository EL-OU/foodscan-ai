package com.foodscan.ai.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Grass
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.foodscan.ai.R
import com.foodscan.ai.data.FoodCategory
import com.foodscan.ai.domain.analysis.BarcodeTools
import com.foodscan.ai.ui.CatalogViewModel
import com.foodscan.ai.ui.ListState
import com.foodscan.ai.ui.SearchViewModel
import com.foodscan.ai.ui.appViewModel
import com.foodscan.ai.ui.common.LoadingState
import com.foodscan.ai.ui.common.MessageState
import com.foodscan.ai.ui.common.ProductRow
import com.foodscan.ai.ui.common.UiText
import com.foodscan.ai.ui.navigation.Nav

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchScreen(nav: Nav) {
    val vm = appViewModel { SearchViewModel(it) }
    val state by vm.state.collectAsStateWithLifecycle()
    var query by rememberSaveable { mutableStateOf("") }
    val keyboard = LocalSoftwareKeyboardController.current

    fun submit() {
        keyboard?.hide()
        // A pasted/typed barcode goes straight to the product.
        BarcodeTools.toProductCode(query.trim())?.let { nav.product(it); return }
        vm.search(query)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    OutlinedTextField(
                        value = query, onValueChange = { query = it },
                        placeholder = { Text(stringResource(R.string.search_hint)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { submit() }),
                        trailingIcon = { IconButton(onClick = ::submit) { Icon(Icons.Rounded.Search, stringResource(R.string.search)) } },
                        modifier = Modifier.fillMaxWidth().padding(end = 8.dp),
                    )
                },
                navigationIcon = { IconButton(onClick = nav::back) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.back)) } },
            )
        },
    ) { padding ->
        Box(Modifier.padding(padding).fillMaxSize()) {
            ProductList(state, nav, emptyIcon = Icons.Rounded.Search, emptyTitle = stringResource(R.string.search_prompt), onRetry = { vm.search(query) })
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CatalogScreen(nav: Nav, glutenFreeDefault: Boolean) {
    val vm = appViewModel(key = "catalog-$glutenFreeDefault") { CatalogViewModel(it, glutenFreeDefault) }
    val state by vm.state.collectAsStateWithLifecycle()
    val category by vm.category.collectAsStateWithLifecycle()
    val gfOnly by vm.glutenFreeOnly.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(if (glutenFreeDefault) R.string.gf_catalog else R.string.browse_categories)) },
                navigationIcon = { IconButton(onClick = nav::back) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.back)) } },
            )
        },
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(FoodCategory.entries) { c ->
                    FilterChip(selected = c == category, onClick = { vm.select(c) }, label = { Text(stringResource(UiText.category(c))) })
                }
            }
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Grass, null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.gf_labeled_only), modifier = Modifier.weight(1f))
                Switch(checked = gfOnly, onCheckedChange = vm::setGlutenFree)
            }
            Text(
                stringResource(R.string.catalog_note), style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 16.dp),
            )
            ProductList(state, nav, emptyIcon = Icons.Rounded.SearchOff, emptyTitle = stringResource(R.string.no_results), onRetry = vm::reload, onEndReached = vm::loadMore)
        }
    }
}

@Composable
private fun ProductList(
    state: ListState,
    nav: Nav,
    emptyIcon: androidx.compose.ui.graphics.vector.ImageVector,
    emptyTitle: String,
    onRetry: () -> Unit,
    onEndReached: (() -> Unit)? = null,
) {
    when (state) {
        ListState.Idle -> MessageState(emptyIcon, emptyTitle)
        ListState.Loading -> LoadingState()
        is ListState.Error -> MessageState(Icons.Rounded.WifiOff, stringResource(UiText.failure(state.kind)), null, stringResource(R.string.retry), onRetry)
        is ListState.Loaded -> {
            if (state.items.isEmpty()) { MessageState(Icons.Rounded.SearchOff, stringResource(R.string.no_results)); return }
            val listState = rememberLazyListState()
            val nearEnd by remember(state.items.size) { derivedStateOf { (listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0) >= state.items.size - 4 } }
            LaunchedEffect(nearEnd, state.items.size) { if (nearEnd) onEndReached?.invoke() }
            LazyColumn(state = listState, contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(state.items, key = { it.product.barcode }) { r ->
                    ProductRow(
                        name = r.product.name, brand = r.product.brand, imageUrl = r.product.imageUrl,
                        gluten = r.gluten.status, score = r.health.score, grade = r.health.grade,
                        warning = r.conflicts.isNotEmpty(), onClick = { nav.product(r.product.barcode) },
                    )
                }
                if (state.loadingMore) item { Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() } }
            }
        }
    }
}
