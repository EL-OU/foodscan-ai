package com.foodscan.ai.ui.screens

import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.MedicalServices
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.foodscan.ai.BuildConfig
import com.foodscan.ai.R
import com.foodscan.ai.data.prefs.ThemeMode
import com.foodscan.ai.ui.ProfileViewModel
import com.foodscan.ai.ui.appViewModel
import com.foodscan.ai.ui.common.LoadingState
import com.foodscan.ai.ui.common.SectionCard
import com.foodscan.ai.ui.navigation.Nav
import com.foodscan.ai.ui.navigation.Routes

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ProfileScreen(nav: Nav) {
    val vm = appViewModel { ProfileViewModel(it) }
    val profile by vm.profile.collectAsStateWithLifecycle()
    var custom by rememberSaveable { mutableStateOf("") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.my_profile)) },
                actions = { TextButton(onClick = { nav.to(Routes.SETTINGS) }) { Text(stringResource(R.string.settings)) } },
            )
        },
    ) { padding ->
        val p = profile
        if (p == null) { LoadingState(); return@Scaffold }
        Column(Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text(stringResource(R.string.profile_intro), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)

            SectionCard(stringResource(R.string.intolerances_allergies), icon = Icons.Rounded.MedicalServices) {
                Toggle(R.string.p_gluten_free, R.string.p_gluten_free_sub, p.glutenFree) { v -> vm.update { it.copy(glutenFree = v) } }
                Toggle(R.string.p_lactose, null, p.lactoseIntolerant) { v -> vm.update { it.copy(lactoseIntolerant = v) } }
                Toggle(R.string.p_milk, null, p.milkAllergy) { v -> vm.update { it.copy(milkAllergy = v) } }
                Toggle(R.string.p_peanut, null, p.peanutAllergy) { v -> vm.update { it.copy(peanutAllergy = v) } }
                Toggle(R.string.p_nuts, null, p.nutAllergy) { v -> vm.update { it.copy(nutAllergy = v) } }
                Toggle(R.string.p_soy, null, p.soyAllergy) { v -> vm.update { it.copy(soyAllergy = v) } }
                Toggle(R.string.p_egg, null, p.eggAllergy) { v -> vm.update { it.copy(eggAllergy = v) } }
                Spacer(Modifier.height(8.dp))
                Text(stringResource(R.string.p_custom), style = MaterialTheme.typography.titleSmall)
                Text(stringResource(R.string.p_custom_sub), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    p.customAllergies.forEach { a ->
                        InputChip(
                            selected = true, onClick = { vm.update { it.copy(customAllergies = it.customAllergies - a) } },
                            label = { Text(a) }, trailingIcon = { Icon(Icons.Rounded.Close, stringResource(R.string.delete)) },
                        )
                    }
                }
                fun addCustom() {
                    val v = custom.trim()
                    if (v.isNotEmpty()) vm.update { it.copy(customAllergies = (it.customAllergies + v).distinct()) }
                    custom = ""
                }
                OutlinedTextField(
                    value = custom, onValueChange = { custom = it }, singleLine = true,
                    placeholder = { Text(stringResource(R.string.p_custom_hint)) },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { addCustom() }),
                    trailingIcon = { IconButton(onClick = ::addCustom) { Icon(Icons.Rounded.Add, stringResource(R.string.add)) } },
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            SectionCard(stringResource(R.string.dietary_preferences), icon = Icons.Rounded.Restaurant) {
                Toggle(R.string.p_vegan, null, p.vegan) { v -> vm.update { it.copy(vegan = v) } }
                Toggle(R.string.p_vegetarian, null, p.vegetarian) { v -> vm.update { it.copy(vegetarian = v) } }
                Toggle(R.string.p_low_sugar, null, p.lowSugar) { v -> vm.update { it.copy(lowSugar = v) } }
                Toggle(R.string.p_low_salt, null, p.lowSalt) { v -> vm.update { it.copy(lowSalt = v) } }
                Toggle(R.string.p_palm_oil, null, p.palmOilFree) { v -> vm.update { it.copy(palmOilFree = v) } }
            }
            Text(stringResource(R.string.profile_privacy), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun Toggle(title: Int, subtitle: Int?, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().clickable { onChange(!checked) }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(stringResource(title), style = MaterialTheme.typography.bodyLarge)
            if (subtitle != null) Text(stringResource(subtitle), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(nav: Nav) {
    val vm = appViewModel { ProfileViewModel(it) }
    val theme by vm.theme.collectAsStateWithLifecycle()
    var confirmClear by rememberSaveable { mutableStateOf(false) }
    val currentLang = AppCompatDelegate.getApplicationLocales().toLanguageTags().substringBefore('-').ifEmpty { "" }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text(stringResource(R.string.clear_history)) },
            text = { Text(stringResource(R.string.clear_history_confirm)) },
            confirmButton = { TextButton(onClick = { vm.clearHistory(); confirmClear = false }) { Text(stringResource(R.string.delete)) } },
            dismissButton = { TextButton(onClick = { confirmClear = false }) { Text(stringResource(R.string.cancel)) } },
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.settings)) },
                navigationIcon = { IconButton(onClick = nav::back) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.back)) } },
            )
        },
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            SectionCard(stringResource(R.string.appearance), icon = Icons.Rounded.DarkMode) {
                listOf(ThemeMode.SYSTEM to R.string.theme_system, ThemeMode.LIGHT to R.string.theme_light, ThemeMode.DARK to R.string.theme_dark).forEach { (mode, label) ->
                    Radio(stringResource(label), theme == mode) { vm.setTheme(mode) }
                }
            }
            SectionCard(stringResource(R.string.language), icon = Icons.Rounded.Language) {
                listOf("" to stringResource(R.string.lang_system), "en" to "English", "fr" to "Français", "ar" to "العربية").forEach { (tag, label) ->
                    Radio(label, currentLang == tag) {
                        AppCompatDelegate.setApplicationLocales(
                            if (tag.isEmpty()) LocaleListCompat.getEmptyLocaleList() else LocaleListCompat.forLanguageTags(tag),
                        )
                    }
                }
            }
            SectionCard(stringResource(R.string.data), icon = Icons.Rounded.Storage) {
                Text(stringResource(R.string.offline_note), style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(8.dp))
                OutlinedButton(onClick = { confirmClear = true }) { Text(stringResource(R.string.clear_history)) }
            }
            SectionCard(stringResource(R.string.about), icon = Icons.Rounded.Info) {
                Text(stringResource(R.string.about_body), style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(8.dp))
                Text(stringResource(R.string.disclaimer), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(8.dp))
                Text("FoodScan AI ${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

@Composable
private fun Radio(label: String, selected: Boolean, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
        RadioButton(selected = selected, onClick = onClick)
        Spacer(Modifier.width(4.dp))
        Text(label)
    }
}
