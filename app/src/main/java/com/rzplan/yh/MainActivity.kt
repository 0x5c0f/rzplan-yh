package com.rzplan.yh

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.ReceiptLong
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
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.rzplan.yh.data.backup.AutoBackupScheduler
import com.rzplan.yh.ui.AccountViewModel
import com.rzplan.yh.ui.GlobalSettingsViewModel
import com.rzplan.yh.ui.WeatherViewModel
import com.rzplan.yh.ui.screen.AccountHomeScreen
import com.rzplan.yh.ui.screen.AddEntryScreen
import com.rzplan.yh.ui.screen.LocationScreen
import com.rzplan.yh.ui.screen.ReportScreen
import com.rzplan.yh.ui.screen.WeatherSettingsScreen
import com.rzplan.yh.ui.screen.global.BackupFilesScreen
import com.rzplan.yh.ui.screen.global.BackupScreen
import com.rzplan.yh.ui.screen.global.GlobalSettingsScreen
import com.rzplan.yh.ui.screen.global.HomeLayoutScreen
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
        // 自动备份由 AlarmManager 定时驱动；这里只负责校准（升级、被系统清过之后补排）
        AutoBackupScheduler.ensure(this)
        setContent {
            val viewModel: WeatherViewModel = viewModel()
            YhTheme {
                AppRoot(viewModel)
            }
        }
    }
}

/** 两级导航：一级「工作台」→ 二级功能模块（天气 / 记账） */
private const val ROUTE_WORKSPACE = "workspace"
private const val ROUTE_WEATHER_MODULE = "weather_module"
private const val ROUTE_ACCOUNT_MODULE = "account_module"
private const val ROUTE_GLOBAL_SETTINGS = "global_settings"
private const val ROUTE_HOME_LAYOUT = "home_layout"
private const val ROUTE_BACKUP = "backup"
private const val ROUTE_BACKUP_FILES = "backup_files"

private sealed class Tab(val route: String, val label: String, val icon: ImageVector) {
    data object Weather : Tab("weather", "天气", Icons.Default.Cloud)
    data object Locations : Tab("locations", "地点", Icons.AutoMirrored.Filled.List)
    data object Settings : Tab("settings", "设置", Icons.Default.Settings)
}

private val tabs = listOf(Tab.Weather, Tab.Locations, Tab.Settings)

@Composable
private fun AppRoot(viewModel: WeatherViewModel) {
    val navController = rememberNavController()
    val settingsViewModel: GlobalSettingsViewModel = viewModel()

    // 连点保护：快速点两次返回时，第二次直接吞掉，避免把工作台也弹出导航栈（导致整页空白）
    var lastBackAt by remember { mutableLongStateOf(0L) }
    var lastNavAt by remember { mutableLongStateOf(0L) }

    // 进入模块同样要节流：连点两次会压两层模块路由，返回一次只退到中间那层，
    // 表现就是「回到首页只剩半截 / 空白」。launchSingleTop 兜住同一路由叠栈。
    val openModule: (String) -> Unit = { id ->
        val now = android.os.SystemClock.elapsedRealtime()
        if (now - lastNavAt > 400) {
            lastNavAt = now
            val route = when (id) {
                "weather" -> ROUTE_WEATHER_MODULE
                "account" -> ROUTE_ACCOUNT_MODULE
                else -> null
            }
            if (route != null) {
                navController.navigate(route) { launchSingleTop = true }
            }
        }
    }
    val backToWorkspace: () -> Unit = {
        val now = android.os.SystemClock.elapsedRealtime()
        if (now - lastBackAt > 400) {
            lastBackAt = now
            if (navController.currentDestination?.route != ROUTE_WORKSPACE) {
                val popped = navController.popBackStack(ROUTE_WORKSPACE, inclusive = false)
                if (!popped) {
                    navController.navigate(ROUTE_WORKSPACE) {
                        popUpTo(navController.graph.id) { inclusive = true }
                        launchSingleTop = true
                    }
                }
            }
        }
    }

    NavHost(
        navController = navController,
        startDestination = ROUTE_WORKSPACE
    ) {
        composable(ROUTE_WORKSPACE) {
            val modules by settingsViewModel.orderedModules.collectAsState()
            WorkspaceScreen(
                modules = modules,
                versionName = com.rzplan.yh.BuildConfig.VERSION_NAME,
                onOpenModule = openModule,
                onOpenSettings = { navController.navigate(ROUTE_GLOBAL_SETTINGS) },
                onLayoutChanged = { order, hidden -> settingsViewModel.saveLayout(order, hidden) }
            )
        }
        composable(ROUTE_WEATHER_MODULE) {
            WeatherModule(viewModel = viewModel, onBack = backToWorkspace)
        }
        composable(ROUTE_ACCOUNT_MODULE) {
            AccountModule(onBack = backToWorkspace)
        }
        composable(ROUTE_GLOBAL_SETTINGS) {
            val modules by settingsViewModel.orderedModules.collectAsState()
            val backup by settingsViewModel.backupUi.collectAsState()
            GlobalSettingsScreen(
                moduleCount = modules.size,
                backupConfigured = backup.configured,
                lastBackupText = if (backup.lastAt > 0) formatBackupTime(backup.lastAt) else "",
                versionName = com.rzplan.yh.BuildConfig.VERSION_NAME,
                onBack = backToWorkspace,
                onOpenHomeLayout = { navController.navigate(ROUTE_HOME_LAYOUT) },
                onOpenBackup = { navController.navigate(ROUTE_BACKUP) }
            )
        }
        composable(ROUTE_HOME_LAYOUT) {
            HomeLayoutScreen(viewModel = settingsViewModel, onBack = backToWorkspace)
        }
        composable(ROUTE_BACKUP) {
            BackupScreen(
                viewModel = settingsViewModel,
                onBack = backToWorkspace,
                onOpenFiles = { navController.navigate(ROUTE_BACKUP_FILES) }
            )
        }
        composable(ROUTE_BACKUP_FILES) {
            BackupFilesScreen(viewModel = settingsViewModel, onBack = backToWorkspace)
        }
    }
}

/** 设置页里的「上次备份 MM-dd HH:mm」 */
private fun formatBackupTime(millis: Long): String =
    java.text.SimpleDateFormat("MM-dd HH:mm", java.util.Locale.getDefault()).format(java.util.Date(millis))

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
            composable(Tab.Settings.route) { WeatherSettingsScreen(viewModel) }
        }
    }
    }
}

/* ---------------- 记账模块 ---------------- */

private sealed class AccountTab(val route: String, val label: String, val icon: ImageVector) {
    data object Detail : AccountTab("account_detail", "明细", Icons.Default.ReceiptLong)
    data object Add : AccountTab("account_add", "记一笔", Icons.Default.AddCircle)
    data object Report : AccountTab("account_report", "报表", Icons.Default.BarChart)
}

private val accountTabs = listOf(AccountTab.Detail, AccountTab.Add, AccountTab.Report)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun AccountModule(onBack: () -> Unit) {
    val navController = rememberNavController()
    val accountViewModel: AccountViewModel = viewModel()

    // 只跟"是否可见"走，不在动画每一帧跟着 inset 变化重组，键盘弹出更跟手
    val keyboardVisible = WindowInsets.isImeVisible

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFFF7FAFF), Color(0xFFEFF4FF), Color(0xFFE6EEFF))
                )
            )
    ) {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                TopAppBar(
                    title = { Text("一盒 · 记账") },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回工作台")
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = Color.Transparent,
                        titleContentColor = TextSecondary
                    )
                )
            },
            bottomBar = {
                if (!keyboardVisible) {
                    NavigationBar(containerColor = Color(0xFFF3F7FF)) {
                        val navBackStackEntry by navController.currentBackStackEntryAsState()
                        val currentDestination = navBackStackEntry?.destination
                        accountTabs.forEach { tab ->
                            val selected = currentDestination?.hierarchy?.any {
                                it.route?.substringBefore("?") == tab.route
                            } == true
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(tab.route) {
                                        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    Icon(tab.icon, contentDescription = tab.label, tint = if (selected) BluePrimary else TextSecondary)
                                },
                                label = { Text(tab.label, color = if (selected) BluePrimary else TextSecondary) }
                            )
                        }
                    }
                }
            },
            contentWindowInsets = WindowInsets(0, 0, 0, 0)
        ) { innerPadding ->
            NavHost(
                navController = navController,
                startDestination = AccountTab.Detail.route,
                modifier = Modifier
                    .padding(innerPadding)
                    .consumeWindowInsets(innerPadding)
            ) {
                composable(AccountTab.Detail.route) {
                    AccountHomeScreen(accountViewModel)
                }
                composable(AccountTab.Add.route) {
                    AddEntryScreen(
                        viewModel = accountViewModel,
                        onSaved = {
                            navController.navigate(AccountTab.Detail.route) {
                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    )
                }
                composable(AccountTab.Report.route) { ReportScreen(accountViewModel) }
            }
        }
    }
}
