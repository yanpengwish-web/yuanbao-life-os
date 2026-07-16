package com.yuanbao.life

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ShowChart
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.Celebration
import androidx.compose.material.icons.outlined.CheckBox
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.yuanbao.life.domain.model.LifeCategory
import com.yuanbao.life.ui.screen.batch.BatchScreen
import com.yuanbao.life.ui.screen.diet.DietScreen
import com.yuanbao.life.ui.screen.editor.RecordEditorScreen
import com.yuanbao.life.ui.screen.event.EventScreen
import com.yuanbao.life.ui.screen.footprint.FootprintScreen
import com.yuanbao.life.ui.screen.health.HealthScreen
import com.yuanbao.life.ui.screen.weight.WeightScreen
import com.yuanbao.life.ui.theme.YuanbaoLifeTheme
import com.yuanbao.life.ui.viewmodel.LifeViewModel
import com.yuanbao.life.ui.viewmodel.LifeViewModelFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        AppGraph.init(this)
        setContent {
            YuanbaoLifeTheme {
                YuanbaoLifeContent()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun YuanbaoLifeContent() {
    val context = LocalContext.current
    val navController = rememberNavController()
    val viewModel: LifeViewModel = viewModel(factory = LifeViewModelFactory(AppGraph.repository))
    val records by viewModel.records.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var backupDialogOpen by remember { mutableStateOf(false) }
    var overflowOpen by remember { mutableStateOf(false) }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val json = viewModel.exportBackup()
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { it.write(json) }
                }
                snackbarHostState.showSnackbar("已导出备份")
            }
        }
    }
    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val json = withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                }
                if (json == null) snackbarHostState.showSnackbar("无法读取备份")
                else viewModel.importBackupOverwrite(json)
            }
        }
    }

    LaunchedEffect(Unit) {
        viewModel.messages.collect { snackbarHostState.showSnackbar(it) }
    }

    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route.orEmpty()
    val showMainNavigation = currentRoute in mainDestinations.map { it.route }.toSet()
    val currentCategory = mainDestinations.firstOrNull { it.route == currentRoute }?.category ?: LifeCategory.WEIGHT

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("元宝生活") },
                navigationIcon = {
                    if (!showMainNavigation) {
                        IconButton(onClick = { navController.popBackStack() }) {
                            Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "返回")
                        }
                    }
                },
                actions = {
                    if (showMainNavigation) {
                        Box {
                            IconButton(onClick = { overflowOpen = true }) {
                                Icon(Icons.Outlined.Menu, contentDescription = "更多操作")
                            }
                            DropdownMenu(
                                expanded = overflowOpen,
                                onDismissRequest = { overflowOpen = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text("批量管理") },
                                    leadingIcon = { Icon(Icons.Outlined.CheckBox, contentDescription = null) },
                                    onClick = {
                                        overflowOpen = false
                                        navController.navigate(Routes.Batch)
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("本地备份") },
                                    leadingIcon = { Icon(Icons.Outlined.Backup, contentDescription = null) },
                                    onClick = {
                                        overflowOpen = false
                                        backupDialogOpen = true
                                    }
                                )
                            }
                        }
                    }
                }
            )
        },
        floatingActionButton = {
            if (showMainNavigation) {
                FloatingActionButton(
                    onClick = { navController.navigate(Routes.editor(0L, currentCategory)) }
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = "新增" + currentCategory.label)
                }
            }
        },
        bottomBar = {
            if (showMainNavigation) {
                NavigationBar {
                    mainDestinations.forEach { destination ->
                        NavigationBarItem(
                            selected = currentRoute == destination.route,
                            onClick = {
                                navController.navigate(destination.route) {
                                    popUpTo(Routes.Weight) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(destination.icon, contentDescription = destination.label) },
                            label = { Text(destination.label) }
                        )
                    }
                }
            }
        }
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = Routes.Weight,
            modifier = Modifier.padding(padding)
        ) {
            composable(Routes.Weight) {
                WeightScreen(records, onEdit = { navController.navigate(Routes.editor(it, LifeCategory.WEIGHT)) }, onDelete = viewModel::delete)
            }
            composable(Routes.Health) {
                HealthScreen(records, onEdit = { navController.navigate(Routes.editor(it, LifeCategory.HEALTH)) }, onDelete = viewModel::delete)
            }
            composable(Routes.Diet) {
                DietScreen(records, onEdit = { navController.navigate(Routes.editor(it, LifeCategory.DIET)) }, onDelete = viewModel::delete)
            }
            composable(Routes.Footprint) {
                FootprintScreen(records, onEdit = { navController.navigate(Routes.editor(it, LifeCategory.FOOTPRINT)) }, onDelete = viewModel::delete)
            }
            composable(Routes.Event) {
                EventScreen(records, onEdit = { navController.navigate(Routes.editor(it, LifeCategory.EVENT)) }, onDelete = viewModel::delete)
            }
            composable(Routes.Batch) {
                BatchScreen(
                    records = records,
                    onEdit = { recordId ->
                        val record = records.firstOrNull { it.id == recordId }
                        navController.navigate(Routes.editor(recordId, record?.category ?: LifeCategory.WEIGHT))
                    },
                    onDelete = viewModel::deleteAll
                )
            }
            composable(
                route = Routes.Editor,
                arguments = listOf(
                    navArgument("recordId") { type = NavType.LongType; defaultValue = 0L },
                    navArgument("category") { type = NavType.StringType; defaultValue = LifeCategory.WEIGHT.name }
                )
            ) { entry ->
                val recordId = entry.arguments?.getLong("recordId") ?: 0L
                val category = entry.arguments?.getString("category")
                    ?.let { runCatching { LifeCategory.valueOf(it) }.getOrNull() }
                    ?: LifeCategory.WEIGHT
                RecordEditorScreen(
                    category = category,
                    record = records.firstOrNull { it.id == recordId },
                    onBack = { navController.popBackStack() },
                    onSave = { record ->
                        viewModel.save(record) { navController.popBackStack() }
                    }
                )
            }
        }
    }

    if (backupDialogOpen) {
        AlertDialog(
            onDismissRequest = { backupDialogOpen = false },
            title = { Text("本地备份") },
            text = { Text("导入会用备份内容替换当前所有生活记录。") },
            confirmButton = {
                TextButton(onClick = {
                    backupDialogOpen = false
                    exportLauncher.launch("yuanbao-life-backup.json")
                }) { Text("导出 JSON") }
            },
            dismissButton = {
                TextButton(onClick = {
                    backupDialogOpen = false
                    importLauncher.launch(arrayOf("application/json", "text/*", "*/*"))
                }) { Text("覆盖导入") }
            }
        )
    }
}

private object Routes {
    const val Weight = "weight"
    const val Health = "health"
    const val Diet = "diet"
    const val Footprint = "footprint"
    const val Event = "event"
    const val Batch = "batch"
    const val Editor = "editor?recordId={recordId}&category={category}"

    fun editor(recordId: Long, category: LifeCategory): String {
        return "editor?recordId=" + recordId + "&category=" + category.name
    }
}

private data class MainDestination(
    val route: String,
    val label: String,
    val category: LifeCategory,
    val icon: androidx.compose.ui.graphics.vector.ImageVector
)

private val mainDestinations = listOf(
    MainDestination(Routes.Weight, "体重", LifeCategory.WEIGHT, Icons.AutoMirrored.Outlined.ShowChart),
    MainDestination(Routes.Health, "健康", LifeCategory.HEALTH, Icons.Outlined.FavoriteBorder),
    MainDestination(Routes.Diet, "狗粮", LifeCategory.DIET, Icons.Outlined.Restaurant),
    MainDestination(Routes.Footprint, "足迹", LifeCategory.FOOTPRINT, Icons.Outlined.LocationOn),
    MainDestination(Routes.Event, "事件", LifeCategory.EVENT, Icons.Outlined.Celebration)
)
