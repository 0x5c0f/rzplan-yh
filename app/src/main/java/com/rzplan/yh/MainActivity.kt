package com.rzplan.yh

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.rzplan.yh.ui.WeatherViewModel
import com.rzplan.yh.ui.screen.LocationScreen
import com.rzplan.yh.ui.screen.SettingsScreen
import com.rzplan.yh.ui.screen.WeatherScreen
import com.rzplan.yh.ui.screen.WorkspaceScreen
import com.rzplan.yh.ui.theme.BluePrimary
import com.rzplan.yh.ui.theme.Surface
import com.rzplan.yh.ui.theme.TextSecondary
import com.rzplan.yh.ui.theme.YhTheme
import com.rzplan.yh.ui.theme.scaledTypography

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: WeatherViewModel = viewModel()
            YhTheme {
                AppRoot(viewModel)
            }
        }
    }
}

/** 两级导航：一级「工作台」→ 二级「天气模块」（内含 天气/地点/设置 tab） */
private const val ROUTE_WORKSPACE = "workspace"
private const val ROUTE_WEATHER_MODULE = "weather_module"

private sealed class Tab(val route: String, val label: String, val icon: ImageVector) {
    data object Weather : Tab("weather", "天气", Icons.Default.Cloud)
    data object Locations : Tab("locations", "地点", Icons.AutoMirrored.Filled.List)
    data object Settings : Tab("settings", "设置", Icons.Default.Settings)
}

private val tabs = listOf(Tab.Weather, Tab.Locations, Tab.Settings)

@Composable
private fun AppRoot(viewModel: WeatherViewModel) {
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = ROUTE_WORKSPACE
    ) {
        composable(ROUTE_WORKSPACE) {
            WorkspaceScreen(onOpenWeather = { navController.navigate(ROUTE_WEATHER_MODULE) })
        }
        composable(ROUTE_WEATHER_MODULE) {
            WeatherModule(viewModel = viewModel, onBack = { navController.popBackStack() })
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WeatherModule(
    viewModel: WeatherViewModel,
    onBack: () -> Unit
) {
    val navController = rememberNavController()
    val fontScale by viewModel.fontScale.collectAsState()
    // 关爱版字体仅作用于天气模块（工作台等一盒其他功能保持标准字体）
    MaterialTheme(typography = scaledTypography(fontScale)) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("一盒 · 天气") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回工作台")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Surface,
                    titleContentColor = TextSecondary
                )
            )
        },
        bottomBar = {
            NavigationBar {
                val navBackStackEntry by navController.currentBackStackEntryAsState()
                val currentDestination = navBackStackEntry?.destination
                tabs.forEach { tab ->
                    val selected = currentDestination?.hierarchy?.any { it.route == tab.route } == true
                    NavigationBarItem(
                        selected = selected,
                        onClick = {
                            navController.navigate(tab.route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = {
                            Icon(tab.icon, contentDescription = tab.label, tint = if (selected) BluePrimary else TextSecondary)
                        },
                        label = {
                            Text(tab.label, color = if (selected) BluePrimary else TextSecondary)
                        }
                    )
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Tab.Weather.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(Tab.Weather.route) {
                WeatherScreen(
                    viewModel = viewModel,
                    onNavigateToLocations = { navController.navigate(Tab.Locations.route) }
                )
            }
            composable(Tab.Locations.route) {
                LocationScreen(
                    viewModel = viewModel,
                    onSelectLocation = { navController.navigate(Tab.Weather.route) }
                )
            }
            composable(Tab.Settings.route) { SettingsScreen(viewModel) }
        }
    }
    }
}
