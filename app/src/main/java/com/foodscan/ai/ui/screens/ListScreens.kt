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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.ShoppingBasket
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.foodscan.ai.R
import com.foodscan.ai.domain.model.GlutenStatus
import com.foodscan.ai.domain.model.HealthGrade
import com.foodscan.ai.ui.HistoryViewModel
import com.foodscan.ai.ui.ShoppingViewModel
import com.foodscan.ai.ui.appViewModel
import com.foodscan.ai.ui.common.GlutenBadge
import com.foodscan.ai.ui.common.MessageState
import com.foodscan.ai.ui.common.ProductRow
import com.foodscan.ai.ui.navigation.Nav

internal fun glutenOf(name: String?): GlutenStatus =
    name?.let { runCatching { GlutenStatus.valueOf(it) }.getOrNull() } ?: GlutenStatus.UNKNOWN

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(nav: Nav) {
    val vm = appViewModel { HistoryViewModel(it) }
    val history by vm.history.collectAsStateWithLifecycle()
    val favorites by vm.favorites.collectAsStateWithLifecycle()
    var tab by rememberSaveable { mutableIntStateOf(0) }

    Scaffold(topBar = { TopAppBar(title = { Text(stringResource(R.string.tab_history)) }) }) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            TabRow(selectedTabIndex = tab) {
                Tab(tab == 0, { tab = 0 }, text = { Text(stringResource(R.string.scan_history)) })
                Tab(tab == 1, { tab = 1 }, text = { Text(stringResource(R.string.favorites)) })
            }
            if (tab == 0) {
                if (history.isEmpty()) MessageState(Icons.Rounded.History, stringResource(R.string.history_empty), stringResource(R.string.history_empty_body))
                else LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(history, key = { it.barcode }) { h ->
                        ProductRow(
                            h.name, h.brand, h.imageUrl, glutenOf(h.glutenStatus), h.healthScore, h.healthScore?.let { HealthGrade.of(it) },
                            onClick = { nav.product(h.barcode) }, warning = h.hasConflict,
                            trailing = { IconButton(onClick = { vm.delete(h.barcode) }) { Icon(Icons.Rounded.Close, stringResource(R.string.delete)) } },
                        )
                    }
                }
            } else {
                if (favorites.isEmpty()) MessageState(Icons.Rounded.FavoriteBorder, stringResource(R.string.favorites_empty), stringResource(R.string.favorites_empty_body))
                else LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(favorites, key = { it.barcode }) { f ->
                        ProductRow(f.name, f.brand, f.imageUrl, glutenOf(f.glutenStatus), f.healthScore, f.healthScore?.let { HealthGrade.of(it) },
                            onClick = { nav.product(f.barcode) })
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShoppingScreen(nav: Nav) {
    val vm = appViewModel { ShoppingViewModel(it) }
    val items by vm.items.collectAsStateWithLifecycle()
    var text by rememberSaveable { mutableStateOf("") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.shopping_list)) },
                actions = {
                    if (items.any { it.checked }) IconButton(onClick = vm::clearChecked) { Icon(Icons.Rounded.DeleteSweep, stringResource(R.string.clear_checked)) }
                },
            )
        },
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            OutlinedTextField(
                value = text, onValueChange = { text = it },
                placeholder = { Text(stringResource(R.string.add_item_hint)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { vm.add(text); text = "" }),
                trailingIcon = { IconButton(onClick = { vm.add(text); text = "" }) { Icon(Icons.Rounded.Add, stringResource(R.string.add)) } },
                modifier = Modifier.fillMaxWidth().padding(16.dp),
            )
            if (items.isEmpty()) {
                MessageState(Icons.Rounded.ShoppingBasket, stringResource(R.string.list_empty), stringResource(R.string.list_empty_body))
            } else {
                LazyColumn(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(items, key = { it.id }) { item ->
                        Surface(shape = MaterialTheme.shapes.medium, tonalElevation = 1.dp, modifier = Modifier.fillMaxWidth()) {
                            Row(Modifier.padding(horizontal = 4.dp, vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(checked = item.checked, onCheckedChange = { vm.toggle(item.id, it) })
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        item.name,
                                        textDecoration = if (item.checked) TextDecoration.LineThrough else null,
                                        color = if (item.checked) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                                    )
                                    if (item.glutenStatus != null) GlutenBadge(glutenOf(item.glutenStatus))
                                }
                                val code = item.barcode
                                if (code != null) {
                                    TextButton(onClick = { nav.product(code) }) { Text(stringResource(R.string.view)) }
                                }
                                IconButton(onClick = { vm.delete(item.id) }) { Icon(Icons.Rounded.Close, stringResource(R.string.delete)) }
                            }
                        }
                    }
                }
            }
        }
    }
}
