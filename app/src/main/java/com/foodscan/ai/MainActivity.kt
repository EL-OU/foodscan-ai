package com.foodscan.ai

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.foodscan.ai.data.prefs.ThemeMode
import com.foodscan.ai.ui.navigation.FoodScanNavHost
import com.foodscan.ai.ui.theme.FoodScanTheme

/** AppCompatActivity is used so per-app language switching works on Android 8–12 too. */
class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val prefs = (application as FoodScanApp).container.preferences
        setContent {
            val mode by prefs.themeMode.collectAsStateWithLifecycle(initialValue = ThemeMode.SYSTEM)
            val dark = when (mode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }
            FoodScanTheme(darkTheme = dark) { FoodScanNavHost() }
        }
    }
}
