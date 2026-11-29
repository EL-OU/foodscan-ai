package com.foodscan.ai.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.foodscan.ai.domain.model.UserProfile
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

enum class ThemeMode { SYSTEM, LIGHT, DARK }

/**
 * Stored in the app's private storage (inaccessible to other apps) and excluded from cloud
 * backup and device transfer (see data_extraction_rules.xml). Nothing is sent to any server.
 */
private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "user_prefs")

class UserPreferences(private val context: Context) {

    private object Keys {
        val glutenFree = booleanPreferencesKey("gluten_free")
        val lactose = booleanPreferencesKey("lactose")
        val peanut = booleanPreferencesKey("peanut")
        val nut = booleanPreferencesKey("nut")
        val milk = booleanPreferencesKey("milk")
        val soy = booleanPreferencesKey("soy")
        val egg = booleanPreferencesKey("egg")
        val custom = stringSetPreferencesKey("custom_allergies")
        val vegan = booleanPreferencesKey("vegan")
        val vegetarian = booleanPreferencesKey("vegetarian")
        val lowSugar = booleanPreferencesKey("low_sugar")
        val lowSalt = booleanPreferencesKey("low_salt")
        val palmOil = booleanPreferencesKey("palm_oil_free")
        val theme = stringPreferencesKey("theme_mode")
        val onboarded = booleanPreferencesKey("onboarded")
    }

    private val data: Flow<Preferences> = context.dataStore.data.catch { e ->
        if (e is IOException) emit(emptyPreferences()) else throw e
    }

    val profile: Flow<UserProfile> = data.map { p ->
        UserProfile(
            glutenFree = p[Keys.glutenFree] ?: false,
            lactoseIntolerant = p[Keys.lactose] ?: false,
            peanutAllergy = p[Keys.peanut] ?: false,
            nutAllergy = p[Keys.nut] ?: false,
            milkAllergy = p[Keys.milk] ?: false,
            soyAllergy = p[Keys.soy] ?: false,
            eggAllergy = p[Keys.egg] ?: false,
            customAllergies = (p[Keys.custom] ?: emptySet()).sorted(),
            vegan = p[Keys.vegan] ?: false,
            vegetarian = p[Keys.vegetarian] ?: false,
            lowSugar = p[Keys.lowSugar] ?: false,
            lowSalt = p[Keys.lowSalt] ?: false,
            palmOilFree = p[Keys.palmOil] ?: false,
        )
    }

    val themeMode: Flow<ThemeMode> = data.map { p ->
        p[Keys.theme]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() } ?: ThemeMode.SYSTEM
    }

    val onboarded: Flow<Boolean> = data.map { it[Keys.onboarded] ?: false }

    suspend fun saveProfile(profile: UserProfile) {
        context.dataStore.edit { p ->
            p[Keys.glutenFree] = profile.glutenFree
            p[Keys.lactose] = profile.lactoseIntolerant
            p[Keys.peanut] = profile.peanutAllergy
            p[Keys.nut] = profile.nutAllergy
            p[Keys.milk] = profile.milkAllergy
            p[Keys.soy] = profile.soyAllergy
            p[Keys.egg] = profile.eggAllergy
            p[Keys.custom] = profile.customAllergies.map { it.trim() }.filter { it.isNotEmpty() }.toSet()
            p[Keys.vegan] = profile.vegan
            p[Keys.vegetarian] = profile.vegetarian
            p[Keys.lowSugar] = profile.lowSugar
            p[Keys.lowSalt] = profile.lowSalt
            p[Keys.palmOil] = profile.palmOilFree
            p[Keys.onboarded] = true
        }
    }

    suspend fun setTheme(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.theme] = mode.name }
    }

    suspend fun setOnboarded() {
        context.dataStore.edit { it[Keys.onboarded] = true }
    }
}
