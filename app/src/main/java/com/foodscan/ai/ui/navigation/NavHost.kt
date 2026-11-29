package com.foodscan.ai.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.foodscan.ai.R
import com.foodscan.ai.ui.screens.CatalogScreen
import com.foodscan.ai.ui.screens.CompareScreen
import com.foodscan.ai.ui.screens.HistoryScreen
import com.foodscan.ai.ui.screens.HomeScreen
import com.foodscan.ai.ui.screens.OcrScreen
import com.foodscan.ai.ui.screens.ProductScreen
import com.foodscan.ai.ui.screens.ProfileScreen
import com.foodscan.ai.ui.screens.ScannerScreen
import com.foodscan.ai.ui.screens.SearchScreen
import com.foodscan.ai.ui.screens.SettingsScreen
import com.foodscan.ai.ui.screens.ShoppingScreen
import com.foodscan.ai.ui.screens.StatsScreen

object Routes {
    const val HOME = "home"
    const val HISTORY = "history"
    const val SHOPPING = "shopping"
    const val PROFILE = "profile"
    const val SCANNER = "scanner"
    const val SEARCH = "search"
    const val OCR = "ocr"
    const val STATS = "stats"
    const val SETTINGS = "settings"
    const val PRODUCT = "product/{code}"
    const val CATALOG = "catalog?gf={gf}"
    const val COMPARE = "compare?first={first}"

    fun product(code: String) = "product/$code"
    fun catalog(glutenFree: Boolean) = "catalog?gf=$glutenFree"
    fun compare(first: String? = null) = if (first == null) "compare" else "compare?first=$first"
}

/** Navigation callbacks shared by screens. */
class Nav(private val nav: NavHostController) {
    fun back() { nav.popBackStack() }
    fun product(code: String) = nav.navigate(Routes.product(code)) { launchSingleTop = true }
    fun productFromScanner(code: String) = nav.navigate(Routes.product(code)) {
        popUpTo(Routes.SCANNER) { inclusive = true }
    }
    fun to(route: String) = nav.navigate(route) { launchSingleTop = true }
    fun tab(route: String) = nav.navigate(route) {
        popUpTo(nav.graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

private data class Tab(val route: String, val label: Int, val icon: ImageVector)

private val tabs = listOf(
    Tab(Routes.HOME, R.string.tab_home, Icons.Rounded.Home),
    Tab(Routes.HISTORY, R.string.tab_history, Icons.Rounded.History),
    Tab(Routes.SCANNER, R.string.tab_scan, Icons.Rounded.QrCodeScanner),
    Tab(Routes.SHOPPING, R.string.tab_lists, Icons.Rounded.Checklist),
    Tab(Routes.PROFILE, R.string.tab_profile, Icons.Rounded.Person),
)

@Composable
fun FoodScanNavHost() {
    val controller = rememberNavController()
    val nav = Nav(controller)
    val entry by controller.currentBackStackEntryAsState()
    val current = entry?.destination?.route
    val showBar = current in setOf(Routes.HOME, Routes.HISTORY, Routes.SHOPPING, Routes.PROFILE)

    Scaffold(
        // Each screen handles its own status-bar insets.
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (showBar) {
                NavigationBar(containerColor = MaterialTheme.colorScheme.surface, tonalElevation = 3.dp) {
                    tabs.forEach { tab ->
                        val isScan = tab.route == Routes.SCANNER
                        NavigationBarItem(
                            selected = current == tab.route,
                            onClick = { if (isScan) nav.to(Routes.SCANNER) else nav.tab(tab.route) },
                            icon = {
                                if (isScan) {
                                    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primary, modifier = Modifier.size(48.dp)) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(tab.icon, stringResource(tab.label), tint = MaterialTheme.colorScheme.onPrimary)
                                        }
                                    }
                                } else {
                                    Icon(tab.icon, null)
                                }
                            },
                            label = if (isScan) null else ({ Text(stringResource(tab.label)) }),
                        )
                    }
                }
            }
        },
    ) { padding ->
        NavHost(controller, startDestination = Routes.HOME, modifier = Modifier.padding(padding)) {
            composable(Routes.HOME) { HomeScreen(nav) }
            composable(Routes.HISTORY) { HistoryScreen(nav) }
            composable(Routes.SHOPPING) { ShoppingScreen(nav) }
            composable(Routes.PROFILE) { ProfileScreen(nav) }
            composable(Routes.SCANNER) { ScannerScreen(nav) }
            composable(Routes.SEARCH) { SearchScreen(nav) }
            composable(Routes.OCR) { OcrScreen(nav) }
            composable(Routes.STATS) { StatsScreen(nav) }
            composable(Routes.SETTINGS) { SettingsScreen(nav) }
            composable(Routes.PRODUCT, arguments = listOf(navArgument("code") { type = NavType.StringType })) {
                ProductScreen(nav, it.arguments?.getString("code").orEmpty())
            }
            composable(Routes.CATALOG, arguments = listOf(navArgument("gf") { type = NavType.BoolType; defaultValue = true })) {
                CatalogScreen(nav, it.arguments?.getBoolean("gf") ?: true)
            }
            composable(Routes.COMPARE, arguments = listOf(navArgument("first") { type = NavType.StringType; nullable = true; defaultValue = null })) {
                CompareScreen(nav, it.arguments?.getString("first"))
            }
        }
    }
}
