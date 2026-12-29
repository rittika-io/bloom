package com.example.ui.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Bed
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CheckBox
import androidx.compose.material.icons.outlined.Desk
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LocalFlorist
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.Whatshot
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Bed
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.Desk
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocalFlorist
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Whatshot
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.AmbientParticlesCanvas
import com.example.ui.components.subtleBackdropBrush
import com.example.ui.screens.CalendarScreen
import com.example.ui.screens.FiveMinuteStartModal
import com.example.ui.screens.FocusRoomScreen
import com.example.ui.screens.GardenScreen
import com.example.ui.screens.GoalsScreen
import com.example.ui.screens.HabitsScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.InsightsScreen
import com.example.ui.screens.JournalScreen
import com.example.ui.screens.OverwhelmResetModal
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StudyDeckScreen
import com.example.ui.screens.SundayResetScreen
import com.example.ui.screens.TasksScreen
import com.example.ui.screens.ThemeStudioScreen
import com.example.ui.screens.VirtualRoomScreen
import com.example.ui.theme.LocalBloomStyle
import com.example.ui.viewmodel.BloomViewModel

enum class BloomRoute(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HOME("Home", Icons.Rounded.Home, Icons.Outlined.Home),
    HABITS("My Habits", Icons.Rounded.Spa, Icons.Outlined.Spa),
    TASKS("Tasks", Icons.Rounded.CheckBox, Icons.Outlined.CheckBox),
    FOCUS("Focus Room", Icons.Rounded.Timer, Icons.Outlined.Timer),
    STUDY_DECK("Study Deck", Icons.Rounded.Desk, Icons.Outlined.Desk),
    CALENDAR("Calendar", Icons.Rounded.CalendarMonth, Icons.Outlined.CalendarMonth),
    GOALS("My Goals", Icons.Rounded.Flag, Icons.Outlined.Flag),
    GARDEN("My Garden", Icons.Rounded.LocalFlorist, Icons.Outlined.LocalFlorist),
    ROOM("My Room", Icons.Rounded.Bed, Icons.Outlined.Bed),
    JOURNAL("Journal", Icons.Rounded.Book, Icons.Outlined.Book),
    INSIGHTS("Insights", Icons.Rounded.BarChart, Icons.Outlined.BarChart),
    THEME_STUDIO("Theme Studio", Icons.Rounded.Palette, Icons.Outlined.Palette),
    SETTINGS("Settings", Icons.Rounded.Settings, Icons.Outlined.Settings),
    SUNDAY_RESET("Sunday Reset", Icons.Rounded.Whatshot, Icons.Outlined.Whatshot)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BloomApp(viewModel: BloomViewModel) {
    var currentRoute by remember { mutableStateOf(BloomRoute.HOME) }
    var showMoreSheet by remember { mutableStateOf(false) }
    var openAddTaskOnTasks by remember { mutableStateOf(false) }
    var openAddHabitOnHabits by remember { mutableStateOf(false) }

    val toastMessage by viewModel.toast.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(toastMessage) {
        val msg = toastMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearToast()
        }
    }

    if (currentRoute != BloomRoute.HOME) {
        BackHandler { currentRoute = BloomRoute.HOME }
    }

    val reduced = LocalBloomStyle.current.reducedMotion

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(subtleBackdropBrush())
    ) {
        val isExpanded = maxWidth >= 840.dp
        AmbientParticlesCanvas(modifier = Modifier.fillMaxSize())

        if (isExpanded) {
            // Desktop / Tablet Persistent Sidebar with all 14 destinations
            Row(modifier = Modifier.fillMaxSize()) {
                Column(
                    modifier = Modifier
                        .width(236.dp)
                        .fillMaxHeight()
                        .background(MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.92f))
                        .padding(horizontal = 12.dp, vertical = 20.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        "B L O O M",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                    )
                    BloomRoute.entries.forEach { route ->
                        val active = currentRoute == route
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (active) MaterialTheme.colorScheme.primaryContainer else androidx.compose.ui.graphics.Color.Transparent,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { currentRoute = route }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    if (active) route.selectedIcon else route.unselectedIcon,
                                    contentDescription = route.label,
                                    tint = if (active) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    route.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (active) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
                Scaffold(
                    containerColor = androidx.compose.ui.graphics.Color.Transparent,
                    contentWindowInsets = WindowInsets.safeDrawing,
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    modifier = Modifier.weight(1f)
                ) { pad ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(pad)
                            .widthIn(max = 920.dp)
                            .align(Alignment.CenterVertically)
                    ) {
                        BloomRouteContent(
                            route = currentRoute,
                            viewModel = viewModel,
                            reducedMotion = reduced,
                            openAddTask = openAddTaskOnTasks,
                            onDismissAddTask = { openAddTaskOnTasks = false },
                            openAddHabit = openAddHabitOnHabits,
                            onDismissAddHabit = { openAddHabitOnHabits = false },
                            onNavigate = { currentRoute = it },
                            onQuickAddTask = {
                                openAddTaskOnTasks = true
                                currentRoute = BloomRoute.TASKS
                            },
                            onQuickAddHabit = {
                                openAddHabitOnHabits = true
                                currentRoute = BloomRoute.HABITS
                            }
                        )
                    }
                }
            }
        } else {
            // Mobile / Compact Adaptive Shell with M3 NavigationBar + Complete Menu Sheet
            Scaffold(
                containerColor = androidx.compose.ui.graphics.Color.Transparent,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                bottomBar = {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.96f),
                        modifier = Modifier.navigationBarsPadding()
                    ) {
                        val primaryTabs = listOf(
                            BloomRoute.HOME to "Home",
                            BloomRoute.HABITS to "Habits",
                            BloomRoute.TASKS to "Tasks",
                            BloomRoute.STUDY_DECK to "Study"
                        )
                        primaryTabs.forEach { (route, shortLabel) ->
                            val selected = currentRoute == route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentRoute = route },
                                icon = {
                                    Icon(
                                        if (selected) route.selectedIcon else route.unselectedIcon,
                                        contentDescription = route.label
                                    )
                                },
                                label = { Text(shortLabel) }
                            )
                        }
                        val moreSelected = currentRoute !in primaryTabs.map { it.first }
                        NavigationBarItem(
                            selected = moreSelected,
                            onClick = { showMoreSheet = true },
                            icon = {
                                Icon(
                                    if (moreSelected) Icons.Rounded.GridView else Icons.Outlined.GridView,
                                    contentDescription = "All spaces"
                                )
                            },
                            label = { Text("More") }
                        )
                    }
                }
            ) { innerPadding ->
                Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                    BloomRouteContent(
                        route = currentRoute,
                        viewModel = viewModel,
                        reducedMotion = reduced,
                        openAddTask = openAddTaskOnTasks,
                        onDismissAddTask = { openAddTaskOnTasks = false },
                        openAddHabit = openAddHabitOnHabits,
                        onDismissAddHabit = { openAddHabitOnHabits = false },
                        onNavigate = { currentRoute = it },
                        onQuickAddTask = {
                            openAddTaskOnTasks = true
                            currentRoute = BloomRoute.TASKS
                        },
                        onQuickAddHabit = {
                            openAddHabitOnHabits = true
                            currentRoute = BloomRoute.HABITS
                        }
                    )
                }
            }
        }
    }

    if (showMoreSheet) {
        ModalBottomSheet(
            onDismissRequest = { showMoreSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Explore BLOOM", style = MaterialTheme.typography.headlineSmall)
                Text(
                    "Every space in your personal life operating system",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(4.dp))
                val grid = BloomRoute.entries.chunked(2)
                grid.forEach { pair ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        pair.forEach { r ->
                            val selected = currentRoute == r
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable {
                                        currentRoute = r
                                        showMoreSheet = false
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        if (selected) r.selectedIcon else r.unselectedIcon,
                                        contentDescription = r.label,
                                        tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(r.label, style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }

    // Global Signature Modals
    FiveMinuteStartModal(viewModel = viewModel, onGoToFocus = { currentRoute = BloomRoute.FOCUS })
    OverwhelmResetModal(viewModel = viewModel, onGoToFocus = { currentRoute = BloomRoute.FOCUS })
}

@Composable
private fun BloomRouteContent(
    route: BloomRoute,
    viewModel: BloomViewModel,
    reducedMotion: Boolean,
    openAddTask: Boolean,
    onDismissAddTask: () -> Unit,
    openAddHabit: Boolean,
    onDismissAddHabit: () -> Unit,
    onNavigate: (BloomRoute) -> Unit,
    onQuickAddTask: () -> Unit,
    onQuickAddHabit: () -> Unit
) {
    AnimatedContent(
        targetState = route,
        transitionSpec = {
            if (reducedMotion) fadeIn(tween(0)) togetherWith fadeOut(tween(0))
            else fadeIn(tween(220)) togetherWith fadeOut(tween(160))
        },
        label = "bloom_route"
    ) { target ->
        when (target) {
            BloomRoute.HOME -> HomeScreen(viewModel, onNavigate, onQuickAddTask, onQuickAddHabit)
            BloomRoute.HABITS -> HabitsScreen(viewModel, openAddHabit, onDismissAddHabit)
            BloomRoute.TASKS -> TasksScreen(viewModel, openAddTask, onDismissAddTask)
            BloomRoute.FOCUS -> FocusRoomScreen(viewModel)
            BloomRoute.STUDY_DECK -> StudyDeckScreen(viewModel, onNavigate)
            BloomRoute.CALENDAR -> CalendarScreen(viewModel)
            BloomRoute.GOALS -> GoalsScreen(viewModel)
            BloomRoute.GARDEN -> GardenScreen(viewModel)
            BloomRoute.ROOM -> VirtualRoomScreen(viewModel)
            BloomRoute.JOURNAL -> JournalScreen(viewModel)
            BloomRoute.INSIGHTS -> InsightsScreen(viewModel)
            BloomRoute.THEME_STUDIO -> ThemeStudioScreen(viewModel)
            BloomRoute.SETTINGS -> SettingsScreen(viewModel, onNavigate)
            BloomRoute.SUNDAY_RESET -> SundayResetScreen(viewModel)
        }
    }
}
