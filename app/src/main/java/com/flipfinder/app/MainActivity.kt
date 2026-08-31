package com.flipfinder.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.flipfinder.app.data.model.DealAnalysis
import com.flipfinder.app.ui.add.AddListingScreen
import com.flipfinder.app.ui.browser.MarketplaceBrowserScreen
import com.flipfinder.app.ui.deals.DealsScreen
import com.flipfinder.app.ui.deals.ListingDetailScreen
import com.flipfinder.app.ui.library.LibraryScreen
import com.flipfinder.app.ui.scan.ScanScreen
import com.flipfinder.app.ui.settings.SettingsScreen
import com.flipfinder.app.ui.theme.FlipFinderTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val sharedText = when {
            intent?.action == android.content.Intent.ACTION_SEND &&
                intent.type == "text/plain" -> intent.getStringExtra(android.content.Intent.EXTRA_TEXT)
            else -> null
        }

        setContent {
            FlipFinderTheme {
                FlipFinderApp(sharedImportText = sharedText)
            }
        }
    }
}

@Composable
fun FlipFinderApp(
    viewModel: FlipFinderViewModel = viewModel(),
    sharedImportText: String? = null
) {
    val uiState by viewModel.uiState.collectAsState()
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    LaunchedEffect(sharedImportText) {
        sharedImportText?.let { text ->
            val error = viewModel.importFromText(text)
            if (error != null) viewModel.showMessage(error)
        }
    }

    LaunchedEffect(uiState.snackbarMessage) {
        val message = uiState.snackbarMessage
        if (message != null) {
            snackbarHostState.showSnackbar(message)
            viewModel.clearMessage()
        }
    }

    val showBottomBar = currentRoute in listOf("scan", "deals", "library", "settings")

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    NavigationBarItem(
                        selected = currentRoute == "scan",
                        onClick = { navController.navigate("scan") { popUpTo("scan") } },
                        icon = { Icon(Icons.Default.Search, contentDescription = null) },
                        label = { Text("Scan") }
                    )
                    NavigationBarItem(
                        selected = currentRoute == "deals",
                        onClick = { navController.navigate("deals") },
                        icon = { Icon(Icons.Default.Star, contentDescription = null) },
                        label = { Text("Deals") }
                    )
                    NavigationBarItem(
                        selected = currentRoute == "library",
                        onClick = { navController.navigate("library") },
                        icon = { Icon(Icons.Default.List, contentDescription = null) },
                        label = { Text("Library") }
                    )
                    NavigationBarItem(
                        selected = currentRoute == "settings",
                        onClick = { navController.navigate("settings") },
                        icon = { Icon(Icons.Default.Settings, contentDescription = null) },
                        label = { Text("Settings") }
                    )
                }
            }
        }
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = "scan",
            modifier = Modifier.padding(padding)
        ) {
            composable("scan") {
                ScanScreen(
                    uiState = uiState,
                    viewModel = viewModel,
                    onAutoScanMarketplace = { navController.navigate("browser_auto") },
                    onBrowseMarketplace = { navController.navigate("browser") },
                    onAddManual = { navController.navigate("add") }
                )
            }
            composable("deals") {
                DealsScreen(
                    uiState = uiState,
                    onDealClick = { analysis ->
                        navController.navigate("detail/${analysis.id}")
                    }
                )
            }
            composable("library") {
                LibraryScreen(
                    uiState = uiState,
                    onDealClick = { analysis ->
                        navController.navigate("detail/${analysis.id}")
                    },
                    onAddClick = { navController.navigate("add") }
                )
            }
            composable("settings") {
                SettingsScreen(uiState = uiState, viewModel = viewModel)
            }
            composable("browser") {
                MarketplaceBrowserScreen(
                    appSettings = uiState.settings,
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() },
                    startAutoScan = false
                )
            }
            composable("browser_auto") {
                MarketplaceBrowserScreen(
                    appSettings = uiState.settings,
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() },
                    startAutoScan = true
                )
            }
            composable("add") {
                AddListingScreen(
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() }
                )
            }
            composable(
                route = "detail/{listingId}",
                arguments = listOf(navArgument("listingId") { type = NavType.StringType })
            ) { entry ->
                val id = entry.arguments?.getString("listingId")
                val analysis = uiState.analyses.find { it.id == id }
                if (analysis != null) {
                    ListingDetailScreen(
                        initialAnalysis = analysis,
                        viewModel = viewModel,
                        onBack = { navController.popBackStack() }
                    )
                }
            }
        }
    }
}
