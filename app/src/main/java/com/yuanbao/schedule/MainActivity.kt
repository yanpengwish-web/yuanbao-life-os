package com.yuanbao.schedule

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CheckBox
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Today
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.ViewWeek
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
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.yuanbao.schedule.calendar.CalendarEvent
import com.yuanbao.schedule.calendar.CalendarReader
import com.yuanbao.schedule.notification.SystemAlarmHelper
import com.yuanbao.schedule.pomodoro.PomodoroActivity
import com.yuanbao.schedule.settings.MainTab
import com.yuanbao.schedule.ui.pomodoro.PomodoroSetupDialog
import com.yuanbao.schedule.ui.screen.batch.BatchScreen
import com.yuanbao.schedule.ui.screen.completed.CompletedScreen
import com.yuanbao.schedule.ui.screen.day.DayScreen
import com.yuanbao.schedule.ui.screen.detail.DetailScreen
import com.yuanbao.schedule.ui.screen.month.MonthScreen
import com.yuanbao.schedule.ui.screen.note.NoteScreen
import com.yuanbao.schedule.ui.screen.quadrant.QuadrantScreen
import com.yuanbao.schedule.ui.screen.settings.SettingsScreen
import com.yuanbao.schedule.ui.screen.week.WeekScreen
import com.yuanbao.schedule.ui.theme.YuanbaoTheme
import com.yuanbao.schedule.ui.viewmodel.TodoViewModel
import com.yuanbao.schedule.ui.viewmodel.TodoViewModelFactory
import com.yuanbao.schedule.widget.WidgetUpdater
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

class MainActivity : ComponentActivity() {
    private var pendingTodoId by mutableLongStateOf(0L)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        AppGraph.init(this)
        pendingTodoId = intent.getLongExtra(EXTRA_TODO_ID, 0L)
        setContent {
            YuanbaoTheme {
                YuanbaoAppContent(pendingTodoId)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        pendingTodoId = intent.getLongExtra(EXTRA_TODO_ID, 0L)
    }

    companion object {
        const val EXTRA_TODO_ID = "todo_id"
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun YuanbaoAppContent(initialTodoId: Long) {
    val context = LocalContext.current
    val navController = rememberNavController()
    val viewModel: TodoViewModel = viewModel(
        factory = TodoViewModelFactory(AppGraph.repository, AppGraph.reminderScheduler)
    )
    val activeTodos by viewModel.activeTodos.collectAsState()
    val completedTodos by viewModel.completedTodos.collectAsState()
    val allTodos by viewModel.allTodos.collectAsState()
    val notes by viewModel.notes.collectAsState()
    val settings by AppGraph.settingsRepository.settings.collectAsState()
    val visibleDestinations = remember(settings.visibleTabs) {
        mainDestinations.filter { it.tab in settings.visibleTabs }
    }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var backupDialogOpen by remember { mutableStateOf(false) }
    var overflowOpen by remember { mutableStateOf(false) }
    var pomodoroDialogOpen by remember { mutableStateOf(false) }
    var noteNewRequest by remember { mutableIntStateOf(0) }
    var noteSaveRequest by remember { mutableIntStateOf(0) }
    var noteBatchRequest by remember { mutableIntStateOf(0) }
    var calendarEvents by remember { mutableStateOf<List<CalendarEvent>>(emptyList()) }
    val calendarReader = remember { CalendarReader(context) }

    fun reloadCalendar() {
        if (!AppGraph.settingsRepository.settings.value.readLocalCalendar || !calendarReader.canReadCalendar()) {
            calendarEvents = emptyList()
            return
        }
        scope.launch {
            calendarEvents = withContext(Dispatchers.IO) {
                calendarReader.readEvents(LocalDate.now().minusYears(2), LocalDate.now().plusYears(5))
            }
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {}
    val calendarPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        AppGraph.settingsRepository.setReadLocalCalendar(granted)
        if (granted) {
            reloadCalendar()
        } else {
            calendarEvents = emptyList()
            scope.launch { snackbarHostState.showSnackbar("未获得本地日历读取权限") }
        }
    }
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
    LaunchedEffect(Unit) {
        if (
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
    LaunchedEffect(settings.readLocalCalendar) {
        if (!settings.readLocalCalendar) {
            calendarEvents = emptyList()
        } else if (calendarReader.canReadCalendar()) {
            reloadCalendar()
        } else {
            calendarPermissionLauncher.launch(Manifest.permission.READ_CALENDAR)
        }
    }
    LaunchedEffect(initialTodoId) {
        if (initialTodoId > 0) navController.navigate(Routes.detail(initialTodoId))
    }
    LaunchedEffect(activeTodos) {
        WidgetUpdater.requestUpdate(context)
    }

    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route.orEmpty()
    val showMainNavigation = currentRoute in Routes.mainRoutes
    val showScheduleActions = currentRoute in Routes.scheduleRoutes

    LaunchedEffect(currentRoute, visibleDestinations) {
        if (currentRoute in Routes.mainRoutes && visibleDestinations.none { it.route == currentRoute }) {
            visibleDestinations.firstOrNull()?.let { destination ->
                navController.navigate(destination.route) {
                    popUpTo(Routes.Day) { saveState = true }
                    launchSingleTop = true
                    restoreState = true
                }
            }
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(if (currentRoute == Routes.Settings) "设置" else "元宝日程") },
                navigationIcon = {
                    when {
                        currentRoute == Routes.Note -> {
                            Row {
                                IconButton(onClick = { noteNewRequest++ }) {
                                    Icon(Icons.Outlined.Add, contentDescription = "新建笔记")
                                }
                                IconButton(onClick = { noteSaveRequest++ }) {
                                    Icon(Icons.Outlined.Save, contentDescription = "保存笔记")
                                }
                            }
                        }
                        showScheduleActions -> {
                            IconButton(onClick = { pomodoroDialogOpen = true }) {
                                Icon(Icons.Outlined.Timer, contentDescription = "番茄钟")
                            }
                        }
                        !showMainNavigation -> {
                            IconButton(onClick = { navController.popBackStack() }) {
                                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "返回")
                            }
                        }
                    }
                },
                actions = {
                    if (showMainNavigation) {
                        Box {
                            IconButton(onClick = { overflowOpen = true }) {
                                Icon(Icons.Outlined.Menu, contentDescription = "更多操作")
                            }
                            DropdownMenu(expanded = overflowOpen, onDismissRequest = { overflowOpen = false }) {
                                DropdownMenuItem(
                                    text = { Text("已完成") },
                                    leadingIcon = { Icon(Icons.Outlined.CheckCircle, contentDescription = null) },
                                    onClick = {
                                        overflowOpen = false
                                        navController.navigate(Routes.Completed)
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("批量操作") },
                                    leadingIcon = { Icon(Icons.Outlined.CheckBox, contentDescription = null) },
                                    onClick = {
                                        overflowOpen = false
                                        if (currentRoute == Routes.Note) {
                                            noteBatchRequest++
                                        } else {
                                            navController.navigate(Routes.Batch)
                                        }
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("备份") },
                                    leadingIcon = { Icon(Icons.Outlined.Backup, contentDescription = null) },
                                    onClick = {
                                        overflowOpen = false
                                        backupDialogOpen = true
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("设置") },
                                    leadingIcon = { Icon(Icons.Outlined.Settings, contentDescription = null) },
                                    onClick = {
                                        overflowOpen = false
                                        navController.navigate(Routes.Settings)
                                    }
                                )
                            }
                        }
                    }
                }
            )
        },
        floatingActionButton = {
            if (showScheduleActions) {
                FloatingActionButton(onClick = { navController.navigate(Routes.detail(0L)) }) {
                    Icon(Icons.Outlined.Add, contentDescription = "新建待办")
                }
            }
        },
        bottomBar = {
            if (showMainNavigation) {
                NavigationBar {
                    visibleDestinations.forEach { item ->
                        NavigationBarItem(
                            selected = currentRoute == item.route,
                            onClick = {
                                navController.navigate(item.route) {
                                    popUpTo(Routes.Day) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(item.icon, contentDescription = item.label) },
                            label = { Text(item.label) }
                        )
                    }
                }
            }
        }
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = Routes.Day,
            modifier = Modifier.padding(padding)
        ) {
            composable(Routes.Day) {
                DayScreen(activeTodos, { navController.navigate(Routes.detail(it)) }, viewModel::complete)
            }
            composable(Routes.Week) {
                WeekScreen(activeTodos, { navController.navigate(Routes.detail(it)) }, viewModel::complete)
            }
            composable(Routes.Month) {
                MonthScreen(
                    activeTodos = activeTodos,
                    calendarEvents = calendarEvents,
                    onEdit = { navController.navigate(Routes.detail(it)) },
                    onComplete = viewModel::complete
                )
            }
            composable(Routes.Quadrant) {
                QuadrantScreen(activeTodos, { navController.navigate(Routes.detail(it)) }, viewModel::complete)
            }
            composable(Routes.Note) {
                NoteScreen(
                    notes = notes,
                    newRequest = noteNewRequest,
                    saveRequest = noteSaveRequest,
                    batchRequest = noteBatchRequest,
                    onSave = viewModel::saveNote,
                    onDeleteNotes = viewModel::deleteNotes
                )
            }
            composable(Routes.Completed) {
                CompletedScreen(
                    completedTodos = completedTodos,
                    onEdit = { navController.navigate(Routes.detail(it)) },
                    onDelete = viewModel::deletePhysically
                )
            }
            composable(Routes.Batch) {
                BatchScreen(
                    activeTodos = activeTodos,
                    onEdit = { navController.navigate(Routes.detail(it)) },
                    onComplete = viewModel::completeAll,
                    onDelete = viewModel::deleteAll
                )
            }
            composable(Routes.Settings) {
                SettingsScreen(
                    settings = settings,
                    onTabVisibilityChange = { tab, visible ->
                        AppGraph.settingsRepository.setTabVisible(tab, visible)
                    },
                    onCalendarEnabledChange = { enabled ->
                        if (!enabled) {
                            AppGraph.settingsRepository.setReadLocalCalendar(false)
                        } else if (calendarReader.canReadCalendar()) {
                            AppGraph.settingsRepository.setReadLocalCalendar(true)
                        } else {
                            calendarPermissionLauncher.launch(Manifest.permission.READ_CALENDAR)
                        }
                    },
                    onPomodoroStyleChange = AppGraph.settingsRepository::setPomodoroStyle,
                    onPomodoroRingColorChange = AppGraph.settingsRepository::setPomodoroRingColor,
                    onPomodoroContentColorChange = AppGraph.settingsRepository::setPomodoroContentColor
                )
            }
            composable(
                route = Routes.Detail,
                arguments = listOf(navArgument("todoId") { type = NavType.LongType; defaultValue = 0L })
            ) { entry ->
                val todoId = entry.arguments?.getLong("todoId") ?: 0L
                val todo = allTodos.firstOrNull { it.id == todoId }
                DetailScreen(
                    todo = todo,
                    onBack = { navController.popBackStack() },
                    onSave = { entity, scheduleReminder ->
                        viewModel.save(entity, scheduleReminder) { savedId ->
                            if (scheduleReminder && entity.alarmReminderEnabled) {
                                val launched = SystemAlarmHelper.launch(context, entity.copy(id = savedId))
                                if (!launched) {
                                    scope.launch { snackbarHostState.showSnackbar("未找到可用的系统时钟应用") }
                                }
                            }
                            navController.popBackStack()
                        }
                    }
                )
            }
        }
    }

    if (backupDialogOpen) {
        AlertDialog(
            onDismissRequest = { backupDialogOpen = false },
            title = { Text("本地备份") },
            text = { Text("导入采用覆盖模式，会用备份内容替换当前本地待办和笔记。") },
            confirmButton = {
                TextButton(onClick = {
                    backupDialogOpen = false
                    exportLauncher.launch("yuanbao-schedule-backup.json")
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

    if (pomodoroDialogOpen) {
        PomodoroSetupDialog(
            onDismiss = { pomodoroDialogOpen = false },
            onConfirm = { minutes ->
                pomodoroDialogOpen = false
                context.startActivity(
                    PomodoroActivity.intent(
                        context = context,
                        minutes = minutes,
                        style = settings.pomodoroStyle,
                        ringColor = settings.pomodoroRingColor,
                        contentColor = settings.pomodoroContentColor
                    )
                )
            }
        )
    }
}

private object Routes {
    const val Day = "day"
    const val Week = "week"
    const val Month = "month"
    const val Quadrant = "quadrant"
    const val Note = "note"
    const val Completed = "completed"
    const val Batch = "batch"
    const val Settings = "settings"
    const val Detail = "detail?todoId={todoId}"
    val mainRoutes = setOf(Day, Week, Month, Quadrant, Note)
    val scheduleRoutes = setOf(Day, Week, Month, Quadrant)

    fun detail(todoId: Long) = "detail?todoId=$todoId"
}

private data class MainDestination(
    val tab: MainTab,
    val route: String,
    val label: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector
)

private val mainDestinations = listOf(
    MainDestination(MainTab.DAY, Routes.Day, "日视图", Icons.Outlined.Today),
    MainDestination(MainTab.WEEK, Routes.Week, "周视图", Icons.Outlined.ViewWeek),
    MainDestination(MainTab.MONTH, Routes.Month, "月视图", Icons.Outlined.CalendarMonth),
    MainDestination(MainTab.QUADRANT, Routes.Quadrant, "四象限", Icons.Outlined.GridView),
    MainDestination(MainTab.NOTE, Routes.Note, "笔记", Icons.Outlined.EditNote)
)
