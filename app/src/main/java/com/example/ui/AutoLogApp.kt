package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.LocalGasStation
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.ExpenseCategory
import com.example.data.FuelRecordEntity
import com.example.data.NoteCategory
import com.example.data.NoteEntity
import com.example.data.ReminderEntity
import com.example.data.ServiceRecordEntity
import com.example.ui.screens.AppearanceSettingsDialog
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.FuelRecordDialog
import com.example.ui.screens.FuelScreen
import com.example.ui.screens.JournalScreen
import com.example.ui.screens.NoteEditorDialog
import com.example.ui.screens.NotesScreen
import com.example.ui.screens.OdometerQuickDialog
import com.example.ui.screens.ReminderEditorDialog
import com.example.ui.screens.ServiceRecordDialog
import com.example.ui.screens.StatsAndRemindersScreen
import com.example.ui.screens.VehicleProfileDialog
import com.example.ui.theme.AutoLogBackdrop
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.LocalVisualStyle
import com.example.viewmodel.AutoLogViewModel

enum class AppTab(
    val routeId: String,
    val labelUk: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    DASHBOARD("dashboard", "Гараж", Icons.Rounded.DirectionsCar, Icons.Outlined.DirectionsCar),
    JOURNAL("journal", "Журнал", Icons.Rounded.Build, Icons.Outlined.Build),
    FUEL("fuel", "Паливо", Icons.Rounded.LocalGasStation, Icons.Outlined.LocalGasStation),
    STATS("stats", "Звіти", Icons.Rounded.Assessment, Icons.Outlined.Assessment),
    NOTES("notes", "Нотатки", Icons.Rounded.EditNote, Icons.Outlined.EditNote)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AutoLogApp(viewModel: AutoLogViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val visualStyle = LocalVisualStyle.current

    var currentTab by rememberSaveable { mutableStateOf(AppTab.DASHBOARD) }

    // Modal editors state
    var showServiceDialog by remember { mutableStateOf(false) }
    var editingService by remember { mutableStateOf<ServiceRecordEntity?>(null) }
    var defaultServiceCategory by remember { mutableStateOf(ExpenseCategory.ENGINE_OIL) }

    var showFuelDialog by remember { mutableStateOf(false) }
    var editingFuel by remember { mutableStateOf<FuelRecordEntity?>(null) }

    var showNoteDialog by remember { mutableStateOf(false) }
    var editingNote by remember { mutableStateOf<NoteEntity?>(null) }
    var notePrefillTitle by remember { mutableStateOf("") }
    var notePrefillCategory by remember { mutableStateOf(NoteCategory.ENGINE_OIL) }
    var notePrefillContent by remember { mutableStateOf("") }

    var showReminderDialog by remember { mutableStateOf(false) }
    var editingReminder by remember { mutableStateOf<ReminderEntity?>(null) }

    var showVehicleDialog by remember { mutableStateOf(false) }
    var showOdometerDialog by remember { mutableStateOf(false) }
    var showSettingsDialog by remember { mutableStateOf(false) }

    // Handle system back from any secondary tab back to Dashboard
    BackHandler(enabled = currentTab != AppTab.DASHBOARD) {
        currentTab = AppTab.DASHBOARD
    }

    LaunchedEffect(state.toastMessage) {
        state.toastMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearToast()
        }
    }

    AutoLogBackdrop {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isExpanded = maxWidth >= 840.dp

            Row(modifier = Modifier.fillMaxSize()) {
                if (isExpanded) {
                    NavigationRail(
                        containerColor = if (visualStyle.isLiquidGlass) {
                            MaterialTheme.colorScheme.surface.copy(alpha = if (visualStyle.isDark) 0.55f else 0.72f)
                        } else {
                            MaterialTheme.colorScheme.surface
                        },
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        AppTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    TabIconWithBadge(
                                        tab = tab,
                                        selected = selected,
                                        urgentCount = state.urgentRemindersCount
                                    )
                                },
                                label = { Text(tab.labelUk) },
                                modifier = Modifier.testTag("nav_${tab.routeId}")
                            )
                        }
                    }
                }

                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    containerColor = Color.Transparent,
                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    topBar = {
                        val topBarBg = if (visualStyle.isLiquidGlass) {
                            MaterialTheme.colorScheme.surface.copy(alpha = if (visualStyle.isDark) 0.42f else 0.68f)
                        } else {
                            MaterialTheme.colorScheme.surface
                        }
                        TopAppBar(
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = topBarBg,
                                titleContentColor = MaterialTheme.colorScheme.onSurface
                            ),
                            title = {
                                Text(
                                    text = when (currentTab) {
                                        AppTab.DASHBOARD -> "АвтоЖурнал"
                                        AppTab.JOURNAL -> "Журнал ТО та витрат"
                                        AppTab.FUEL -> "Паливо і калькулятор"
                                        AppTab.STATS -> "Статистика та звіти"
                                        AppTab.NOTES -> "Офлайн нотатки"
                                    },
                                    style = MaterialTheme.typography.titleLarge,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            actions = {
                                // Instant Liquid Glass Design On/Off button
                                IconButton(
                                    onClick = { viewModel.toggleLiquidGlass() },
                                    modifier = Modifier.testTag("topbar_liquid_glass_toggle")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoAwesome,
                                        contentDescription = if (state.prefs.isLiquidGlass) "Вимкнути Liquid Glass" else "Увімкнути Liquid Glass",
                                        tint = if (state.prefs.isLiquidGlass) ElectricCyan else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                // Instant Dark / Light Theme toggle button
                                IconButton(
                                    onClick = { viewModel.toggleDarkTheme() },
                                    modifier = Modifier.testTag("topbar_theme_toggle")
                                ) {
                                    Icon(
                                        imageVector = if (state.prefs.isDarkTheme) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                                        contentDescription = if (state.prefs.isDarkTheme) "Світла тема" else "Темна тема",
                                        tint = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                // Full settings button
                                IconButton(
                                    onClick = { showSettingsDialog = true },
                                    modifier = Modifier.testTag("topbar_settings_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Tune,
                                        contentDescription = "Налаштування оформлення",
                                        tint = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        )
                    },
                    bottomBar = {
                        if (!isExpanded) {
                            val navContainerColor = if (visualStyle.isLiquidGlass) {
                                MaterialTheme.colorScheme.surface.copy(alpha = if (visualStyle.isDark) 0.72f else 0.84f)
                            } else {
                                MaterialTheme.colorScheme.surface
                            }
                            NavigationBar(
                                containerColor = navContainerColor,
                                tonalElevation = if (visualStyle.isLiquidGlass) 0.dp else 4.dp,
                                modifier = if (visualStyle.isLiquidGlass) {
                                    Modifier.border(
                                        width = 0.8.dp,
                                        color = if (visualStyle.isDark) Color.White.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.8f)
                                    )
                                } else Modifier
                            ) {
                                AppTab.entries.forEach { tab ->
                                    val selected = currentTab == tab
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { currentTab = tab },
                                        icon = {
                                            TabIconWithBadge(
                                                tab = tab,
                                                selected = selected,
                                                urgentCount = state.urgentRemindersCount
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = tab.labelUk,
                                                style = MaterialTheme.typography.labelMedium,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        },
                                        modifier = Modifier.testTag("nav_${tab.routeId}")
                                    )
                                }
                            }
                        }
                    },
                    floatingActionButton = {
                        FloatingActionButton(
                            onClick = {
                                when (currentTab) {
                                    AppTab.DASHBOARD, AppTab.JOURNAL -> {
                                        editingService = null
                                        defaultServiceCategory = ExpenseCategory.ENGINE_OIL
                                        showServiceDialog = true
                                    }
                                    AppTab.FUEL -> {
                                        editingFuel = null
                                        showFuelDialog = true
                                    }
                                    AppTab.STATS -> {
                                        editingReminder = null
                                        showReminderDialog = true
                                    }
                                    AppTab.NOTES -> {
                                        editingNote = null
                                        notePrefillTitle = ""
                                        notePrefillCategory = NoteCategory.ENGINE_OIL
                                        notePrefillContent = ""
                                        showNoteDialog = true
                                    }
                                }
                            },
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier.testTag("primary_fab")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = "Додати запис"
                            )
                        }
                    }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .widthIn(max = 760.dp)
                        ) {
                            when (currentTab) {
                                AppTab.DASHBOARD -> DashboardScreen(
                                    state = state,
                                    onEditVehicle = { showVehicleDialog = true },
                                    onUpdateOdometer = { showOdometerDialog = true },
                                    onQuickAddService = { cat ->
                                        editingService = null
                                        defaultServiceCategory = cat
                                        showServiceDialog = true
                                    },
                                    onQuickAddFuel = {
                                        editingFuel = null
                                        showFuelDialog = true
                                    },
                                    onQuickAddNote = {
                                        editingNote = null
                                        notePrefillTitle = ""
                                        notePrefillCategory = NoteCategory.ENGINE_OIL
                                        notePrefillContent = ""
                                        showNoteDialog = true
                                    },
                                    onOpenReminders = { currentTab = AppTab.STATS },
                                    onStartTrip = { viewModel.startLiveTrip() },
                                    onTogglePauseTrip = { viewModel.togglePauseLiveTrip() },
                                    onStopTrip = { viewModel.stopAndSaveLiveTrip() },
                                    onCopyMessage = { viewModel.showToast(it) },
                                    contentPadding = innerPadding
                                )

                                AppTab.JOURNAL -> JournalScreen(
                                    state = state,
                                    onAddService = { cat ->
                                        editingService = null
                                        defaultServiceCategory = cat
                                        showServiceDialog = true
                                    },
                                    onEditService = { rec ->
                                        editingService = rec
                                        defaultServiceCategory = ExpenseCategory.fromName(rec.category)
                                        showServiceDialog = true
                                    },
                                    onDeleteService = { viewModel.deleteServiceRecord(it) },
                                    onEditFuel = { rec ->
                                        editingFuel = rec
                                        showFuelDialog = true
                                    },
                                    onDeleteFuel = { viewModel.deleteFuelRecord(it) },
                                    contentPadding = innerPadding
                                )

                                AppTab.FUEL -> FuelScreen(
                                    state = state,
                                    onAddFuel = {
                                        editingFuel = null
                                        showFuelDialog = true
                                    },
                                    onEditFuel = { rec ->
                                        editingFuel = rec
                                        showFuelDialog = true
                                    },
                                    onDeleteFuel = { viewModel.deleteFuelRecord(it) },
                                    onDeleteTrip = { viewModel.deleteTrip(it) },
                                    contentPadding = innerPadding
                                )

                                AppTab.STATS -> StatsAndRemindersScreen(
                                    state = state,
                                    onSelectPeriod = { viewModel.selectStatsPeriod(it) },
                                    onAddReminder = {
                                        editingReminder = null
                                        showReminderDialog = true
                                    },
                                    onEditReminder = { rem ->
                                        editingReminder = rem
                                        showReminderDialog = true
                                    },
                                    onToggleReminderDone = { viewModel.toggleReminderCompleted(it) },
                                    onDeleteReminder = { viewModel.deleteReminder(it) },
                                    onSendTestNotification = { viewModel.sendTestNotification() },
                                    onExportPdfToUri = { viewModel.exportPdfToUri(it) },
                                    onExportCsvToUri = { viewModel.exportCsvToUri(it) },
                                    onSharePdf = { cb -> viewModel.sharePdfReport(cb) },
                                    onShareCsv = { cb -> viewModel.shareCsvReport(cb) },
                                    contentPadding = innerPadding
                                )

                                AppTab.NOTES -> NotesScreen(
                                    state = state,
                                    onAddNote = { title, cat, body ->
                                        editingNote = null
                                        notePrefillTitle = title
                                        notePrefillCategory = cat
                                        notePrefillContent = body
                                        showNoteDialog = true
                                    },
                                    onEditNote = { note ->
                                        editingNote = note
                                        showNoteDialog = true
                                    },
                                    onTogglePin = { viewModel.togglePinNote(it) },
                                    onDeleteNote = { viewModel.deleteNote(it) },
                                    contentPadding = innerPadding
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Dialogs
    if (showServiceDialog) {
        ServiceRecordDialog(
            initialRecord = editingService,
            initialCategory = defaultServiceCategory,
            currentOdometerKm = state.vehicle.currentOdometerKm,
            currency = state.prefs.currency,
            onDismiss = { showServiceDialog = false },
            onSave = { rec, createRem ->
                viewModel.saveServiceRecord(rec, createRem)
                showServiceDialog = false
            }
        )
    }

    if (showFuelDialog) {
        FuelRecordDialog(
            initialRecord = editingFuel,
            vehicle = state.vehicle,
            currency = state.prefs.currency,
            onDismiss = { showFuelDialog = false },
            onSave = { rec ->
                viewModel.saveFuelRecord(rec)
                showFuelDialog = false
            }
        )
    }

    if (showNoteDialog) {
        NoteEditorDialog(
            initialNote = editingNote,
            prefillTitle = notePrefillTitle,
            prefillCategory = notePrefillCategory,
            prefillContent = notePrefillContent,
            currentOdometerKm = state.vehicle.currentOdometerKm,
            onDismiss = { showNoteDialog = false },
            onSave = { note ->
                viewModel.saveNote(note)
                showNoteDialog = false
            }
        )
    }

    if (showReminderDialog) {
        ReminderEditorDialog(
            initialReminder = editingReminder,
            currentOdometerKm = state.vehicle.currentOdometerKm,
            onDismiss = { showReminderDialog = false },
            onSave = { rem ->
                viewModel.saveReminder(rem)
                showReminderDialog = false
            }
        )
    }

    if (showVehicleDialog) {
        VehicleProfileDialog(
            vehicle = state.vehicle,
            onDismiss = { showVehicleDialog = false },
            onSave = { v ->
                viewModel.saveVehicle(v)
                showVehicleDialog = false
            }
        )
    }

    if (showOdometerDialog) {
        OdometerQuickDialog(
            currentKm = state.vehicle.currentOdometerKm,
            onDismiss = { showOdometerDialog = false },
            onSave = { km ->
                viewModel.updateOdometer(km)
                showOdometerDialog = false
            }
        )
    }

    if (showSettingsDialog) {
        AppearanceSettingsDialog(
            prefs = state.prefs,
            onToggleDark = { viewModel.toggleDarkTheme() },
            onToggleLiquidGlass = { viewModel.toggleLiquidGlass() },
            onSelectCurrency = { viewModel.setCurrency(it) },
            onToggleNotifications = { viewModel.setNotificationsEnabled(it) },
            onDismiss = { showSettingsDialog = false }
        )
    }
}

@Composable
private fun TabIconWithBadge(
    tab: AppTab,
    selected: Boolean,
    urgentCount: Int
) {
    val icon = if (selected) tab.selectedIcon else tab.unselectedIcon
    if (tab == AppTab.STATS && urgentCount > 0) {
        BadgedBox(
            badge = {
                Badge { Text(urgentCount.toString()) }
            }
        ) {
            Icon(imageVector = icon, contentDescription = tab.labelUk)
        }
    } else {
        Icon(imageVector = icon, contentDescription = tab.labelUk)
    }
}
