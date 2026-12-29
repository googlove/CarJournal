package com.example.viewmodel

import android.app.Application
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppPreferences
import com.example.data.AutoLogDatabase
import com.example.data.AutoLogRepository
import com.example.data.ExpenseCategory
import com.example.data.FuelRecordEntity
import com.example.data.NoteEntity
import com.example.data.PreferencesStore
import com.example.data.ReminderEntity
import com.example.data.ServiceRecordEntity
import com.example.data.StatsPeriod
import com.example.data.TripRecordEntity
import com.example.data.VehicleEntity
import com.example.export.ReportExporter
import com.example.location.LiveTripState
import com.example.location.LiveTripTracker
import com.example.notifications.ReminderNotificationManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Calendar
import kotlin.math.max

data class MaintenanceHealthItem(
    val category: ExpenseCategory,
    val lastRecord: ServiceRecordEntity?,
    val intervalKm: Int,
    val kmSinceLast: Int,
    val kmRemaining: Int,
    val progressFraction: Float, // 0f = freshly replaced, 1f = due/overdue
    val isOverdue: Boolean
)

data class CategoryBreakdownItem(
    val label: String,
    val amount: Double,
    val color: androidx.compose.ui.graphics.Color,
    val share: Float
)

data class TrendBarItem(
    val label: String,
    val fuelAmount: Double,
    val serviceAmount: Double
) {
    val total: Double get() = fuelAmount + serviceAmount
}

data class PeriodStats(
    val totalSpent: Double = 0.0,
    val fuelSpent: Double = 0.0,
    val engineOilSpent: Double = 0.0,
    val cvtOilSpent: Double = 0.0,
    val maintenanceSpent: Double = 0.0,
    val washAndOtherSpent: Double = 0.0,
    val partsSpent: Double = 0.0,
    val laborSpent: Double = 0.0,
    val litersBought: Double = 0.0,
    val breakdown: List<CategoryBreakdownItem> = emptyList(),
    val trendBars: List<TrendBarItem> = emptyList()
)

data class AutoLogUiState(
    val vehicle: VehicleEntity = VehicleEntity(),
    val serviceRecords: List<ServiceRecordEntity> = emptyList(),
    val fuelRecords: List<FuelRecordEntity> = emptyList(),
    val notes: List<NoteEntity> = emptyList(),
    val reminders: List<ReminderEntity> = emptyList(),
    val trips: List<TripRecordEntity> = emptyList(),
    val prefs: AppPreferences = AppPreferences(),
    val liveTrip: LiveTripState = LiveTripState(),
    val selectedPeriod: StatsPeriod = StatsPeriod.MONTH,
    val periodStats: PeriodStats = PeriodStats(),
    val weekFuelSpent: Double = 0.0,
    val monthFuelSpent: Double = 0.0,
    val yearFuelSpent: Double = 0.0,
    val weekOilSpent: Double = 0.0,
    val monthOilSpent: Double = 0.0,
    val yearOilSpent: Double = 0.0,
    val weekTotalSpent: Double = 0.0,
    val monthTotalSpent: Double = 0.0,
    val yearTotalSpent: Double = 0.0,
    val healthItems: List<MaintenanceHealthItem> = emptyList(),
    val urgentRemindersCount: Int = 0,
    val toastMessage: String? = null
)

class AutoLogViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AutoLogDatabase.getInstance(application)
    private val repository = AutoLogRepository(db)
    private val preferencesStore = PreferencesStore(application)
    private val tripTracker = LiveTripTracker(application)

    private val selectedPeriodFlow = MutableStateFlow(StatsPeriod.MONTH)
    private val toastFlow = MutableStateFlow<String?>(null)

    init {
        ReminderNotificationManager.ensureChannel(application)
        viewModelScope.launch {
            repository.ensureVehicleExists()
        }
    }

    private val coreDataFlow = combine(
        repository.vehicleFlow,
        repository.serviceRecordsFlow,
        repository.fuelRecordsFlow,
        repository.notesFlow,
        repository.remindersFlow
    ) { vehicle, services, fuels, notes, reminders ->
        CoreBundle(vehicle, services, fuels, notes, reminders)
    }

    val uiState: StateFlow<AutoLogUiState> = combine(
        coreDataFlow,
        repository.tripsFlow,
        preferencesStore.preferencesFlow,
        tripTracker.state,
        selectedPeriodFlow,
        toastFlow
    ) { arr ->
        val core = arr[0] as CoreBundle
        @Suppress("UNCHECKED_CAST")
        val trips = arr[1] as List<TripRecordEntity>
        val prefs = arr[2] as AppPreferences
        val liveTrip = arr[3] as LiveTripState
        val selectedPeriod = arr[4] as StatsPeriod
        val toast = arr[5] as String?

        val now = System.currentTimeMillis()
        val periodStats = computePeriodStats(core.services, core.fuels, selectedPeriod, now)
        val weekStats = computePeriodStats(core.services, core.fuels, StatsPeriod.WEEK, now)
        val monthStats = computePeriodStats(core.services, core.fuels, StatsPeriod.MONTH, now)
        val yearStats = computePeriodStats(core.services, core.fuels, StatsPeriod.YEAR, now)

        val healthItems = computeMaintenanceHealth(core.vehicle, core.services)
        val urgentCount = core.reminders.count { r ->
            !r.isCompleted && (
                (r.targetOdometerKm != null && core.vehicle.currentOdometerKm > 0 && r.targetOdometerKm - core.vehicle.currentOdometerKm <= 1000) ||
                    (r.targetDateMillis != null && r.targetDateMillis - now <= 7L * 24 * 60 * 60 * 1000)
                )
        }

        AutoLogUiState(
            vehicle = core.vehicle,
            serviceRecords = core.services,
            fuelRecords = core.fuels,
            notes = core.notes,
            reminders = core.reminders,
            trips = trips,
            prefs = prefs,
            liveTrip = liveTrip,
            selectedPeriod = selectedPeriod,
            periodStats = periodStats,
            weekFuelSpent = weekStats.fuelSpent,
            monthFuelSpent = monthStats.fuelSpent,
            yearFuelSpent = yearStats.fuelSpent,
            weekOilSpent = weekStats.engineOilSpent + weekStats.cvtOilSpent,
            monthOilSpent = monthStats.engineOilSpent + monthStats.cvtOilSpent,
            yearOilSpent = yearStats.engineOilSpent + yearStats.cvtOilSpent,
            weekTotalSpent = weekStats.totalSpent,
            monthTotalSpent = monthStats.totalSpent,
            yearTotalSpent = yearStats.totalSpent,
            healthItems = healthItems,
            urgentRemindersCount = urgentCount,
            toastMessage = toast
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = AutoLogUiState()
    )

    fun clearToast() {
        toastFlow.value = null
    }

    fun showToast(msg: String) {
        toastFlow.value = msg
    }

    fun selectStatsPeriod(period: StatsPeriod) {
        selectedPeriodFlow.value = period
    }

    fun toggleDarkTheme() {
        viewModelScope.launch {
            preferencesStore.setDarkTheme(!uiState.value.prefs.isDarkTheme)
        }
    }

    fun toggleLiquidGlass() {
        viewModelScope.launch {
            preferencesStore.setLiquidGlass(!uiState.value.prefs.isLiquidGlass)
        }
    }

    fun setCurrency(currency: String) {
        viewModelScope.launch {
            preferencesStore.setCurrency(currency)
        }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesStore.setNotificationsEnabled(enabled)
        }
    }

    fun saveVehicle(vehicle: VehicleEntity) {
        viewModelScope.launch {
            repository.saveVehicle(vehicle)
            checkMileageReminders(vehicle.currentOdometerKm)
            toastFlow.value = "Профіль авто збережено"
        }
    }

    fun updateOdometer(newKm: Int) {
        viewModelScope.launch {
            repository.updateOdometer(newKm)
            checkMileageReminders(newKm)
            toastFlow.value = "Пробіг оновлено"
        }
    }

    fun saveServiceRecord(record: ServiceRecordEntity, autoCreateReminder: Boolean) {
        viewModelScope.launch {
            repository.saveServiceRecord(record, autoCreateReminder)
            if (record.odometerKm > 0) {
                checkMileageReminders(record.odometerKm)
            }
            toastFlow.value = "Запис обслуговування збережено"
        }
    }

    fun deleteServiceRecord(id: Long) {
        viewModelScope.launch {
            repository.deleteServiceRecord(id)
            toastFlow.value = "Запис видалено"
        }
    }

    fun saveFuelRecord(record: FuelRecordEntity) {
        viewModelScope.launch {
            repository.saveFuelRecord(record)
            if (record.odometerKm > 0) {
                checkMileageReminders(record.odometerKm)
            }
            toastFlow.value = "Заправку збережено"
        }
    }

    fun deleteFuelRecord(id: Long) {
        viewModelScope.launch {
            repository.deleteFuelRecord(id)
            toastFlow.value = "Заправку видалено"
        }
    }

    fun saveNote(note: NoteEntity) {
        viewModelScope.launch {
            repository.saveNote(note)
            toastFlow.value = "Нотатку збережено офлайн"
        }
    }

    fun togglePinNote(note: NoteEntity) {
        viewModelScope.launch {
            repository.togglePinNote(note)
        }
    }

    fun deleteNote(id: Long) {
        viewModelScope.launch {
            repository.deleteNote(id)
            toastFlow.value = "Нотатку видалено"
        }
    }

    fun saveReminder(reminder: ReminderEntity) {
        viewModelScope.launch {
            val id = repository.saveReminder(reminder)
            val saved = reminder.copy(id = if (reminder.id == 0L) id else reminder.id)
            if (uiState.value.prefs.notificationsEnabled) {
                ReminderNotificationManager.scheduleReminderAlarm(getApplication(), saved)
            }
            toastFlow.value = "Нагадування збережено"
        }
    }

    fun toggleReminderCompleted(reminder: ReminderEntity) {
        viewModelScope.launch {
            repository.toggleReminderCompleted(reminder)
            if (!reminder.isCompleted) {
                ReminderNotificationManager.cancelReminderAlarm(getApplication(), reminder.id)
            }
        }
    }

    fun deleteReminder(id: Long) {
        viewModelScope.launch {
            ReminderNotificationManager.cancelReminderAlarm(getApplication(), id)
            repository.deleteReminder(id)
            toastFlow.value = "Нагадування видалено"
        }
    }

    fun sendTestNotification() {
        val ctx = getApplication<Application>()
        if (!ReminderNotificationManager.hasNotificationPermission(ctx)) {
            toastFlow.value = "Надайте дозвіл на сповіщення у налаштуваннях"
            return
        }
        val car = uiState.value.vehicle.name
        ReminderNotificationManager.showNotification(
            context = ctx,
            notificationId = 9999,
            title = "АвтоЖурнал • $car",
            body = "Пуш-сповіщення працюють! Ви отримуватимете нагадування про заміну оливи, CVT та ТО."
        )
        toastFlow.value = "Тестове сповіщення надіслано"
    }

    // Live GPS Trip controls
    fun startLiveTrip(): Boolean {
        val v = uiState.value.vehicle
        return tripTracker.startTrip(
            avgConsumptionPer100Km = v.avgConsumptionPer100Km,
            pricePerLiter = v.defaultFuelPricePerLiter,
            currentTankLiters = v.currentFuelLiters
        )
    }

    fun togglePauseLiveTrip() {
        tripTracker.togglePause()
    }

    fun stopAndSaveLiveTrip() {
        val finished = tripTracker.stopTrip()
        if (finished.distanceKm >= 0.05) {
            viewModelScope.launch {
                val trip = TripRecordEntity(
                    startTimeMillis = finished.startTimeMillis,
                    endTimeMillis = System.currentTimeMillis(),
                    distanceKm = finished.distanceKm,
                    fuelUsedLiters = finished.fuelUsedLiters,
                    fuelCost = finished.fuelCost,
                    avgSpeedKmh = finished.avgSpeedKmh,
                    maxSpeedKmh = finished.maxSpeedKmh,
                    consumptionRateUsed = uiState.value.vehicle.avgConsumptionPer100Km
                )
                repository.saveTripAndApplyToVehicle(trip)
                checkMileageReminders(uiState.value.vehicle.currentOdometerKm + finished.distanceKm.toInt())
                toastFlow.value = "Поїздку збережено: ${String.format("%.2f", finished.distanceKm)} км"
            }
        } else {
            toastFlow.value = "Поїздку зупинено (відстань < 50 м)"
        }
    }

    fun deleteTrip(id: Long) {
        viewModelScope.launch {
            repository.deleteTrip(id)
        }
    }

    // Export helpers
    fun exportPdfToUri(uri: Uri) {
        viewModelScope.launch {
            runCatching {
                val snapshot = repository.getSnapshotForExport()
                val currency = uiState.value.prefs.currency
                withContext(Dispatchers.IO) {
                    getApplication<Application>().contentResolver.openOutputStream(uri)?.use { out ->
                        ReportExporter.writePdfToStream(snapshot, currency, out)
                    }
                }
            }.onSuccess {
                toastFlow.value = "PDF звіт успішно збережено"
            }.onFailure {
                toastFlow.value = "Помилка збереження PDF: ${it.localizedMessage ?: "невідома"}"
            }
        }
    }

    fun exportCsvToUri(uri: Uri) {
        viewModelScope.launch {
            runCatching {
                val snapshot = repository.getSnapshotForExport()
                val currency = uiState.value.prefs.currency
                withContext(Dispatchers.IO) {
                    getApplication<Application>().contentResolver.openOutputStream(uri)?.use { out ->
                        ReportExporter.writeCsvToStream(snapshot, currency, out)
                    }
                }
            }.onSuccess {
                toastFlow.value = "Excel / CSV таблицю збережено"
            }.onFailure {
                toastFlow.value = "Помилка експорту CSV: ${it.localizedMessage ?: "невідома"}"
            }
        }
    }

    fun sharePdfReport(onReady: (Intent) -> Unit) {
        viewModelScope.launch {
            runCatching {
                val snapshot = repository.getSnapshotForExport()
                val currency = uiState.value.prefs.currency
                withContext(Dispatchers.IO) {
                    ReportExporter.exportAndSharePdf(getApplication(), snapshot, currency)
                }
            }.onSuccess(onReady).onFailure {
                toastFlow.value = "Не вдалося підготувати PDF"
            }
        }
    }

    fun shareCsvReport(onReady: (Intent) -> Unit) {
        viewModelScope.launch {
            runCatching {
                val snapshot = repository.getSnapshotForExport()
                val currency = uiState.value.prefs.currency
                withContext(Dispatchers.IO) {
                    ReportExporter.exportAndShareCsv(getApplication(), snapshot, currency)
                }
            }.onSuccess(onReady).onFailure {
                toastFlow.value = "Не вдалося підготувати CSV"
            }
        }
    }

    private fun checkMileageReminders(odometerKm: Int) {
        ReminderNotificationManager.checkOdometerReminders(
            context = getApplication(),
            currentOdometerKm = odometerKm,
            reminders = uiState.value.reminders,
            notificationsEnabled = uiState.value.prefs.notificationsEnabled
        )
    }

    private fun computeMaintenanceHealth(
        vehicle: VehicleEntity,
        services: List<ServiceRecordEntity>
    ): List<MaintenanceHealthItem> {
        val tracked = ExpenseCategory.entries.filter { it.isMaintenanceHealthTracked }
        return tracked.map { cat ->
            val last = services
                .filter { it.category == cat.name }
                .maxByOrNull { max(it.odometerKm.toLong(), it.dateMillis) }
            val interval = when {
                last?.nextDueKm != null && last.nextDueKm > last.odometerKm -> last.nextDueKm - last.odometerKm
                else -> cat.defaultIntervalKm
            }
            if (last == null) {
                MaintenanceHealthItem(
                    category = cat,
                    lastRecord = null,
                    intervalKm = interval,
                    kmSinceLast = 0,
                    kmRemaining = interval,
                    progressFraction = 0f,
                    isOverdue = false
                )
            } else {
                val since = (vehicle.currentOdometerKm - last.odometerKm).coerceAtLeast(0)
                val targetKm = last.nextDueKm ?: (last.odometerKm + interval)
                val remaining = targetKm - vehicle.currentOdometerKm
                val progress = if (interval > 0) (since.toFloat() / interval.toFloat()).coerceIn(0f, 1f) else 0f
                MaintenanceHealthItem(
                    category = cat,
                    lastRecord = last,
                    intervalKm = interval,
                    kmSinceLast = since,
                    kmRemaining = remaining,
                    progressFraction = progress,
                    isOverdue = remaining <= 0
                )
            }
        }
    }

    private fun computePeriodStats(
        services: List<ServiceRecordEntity>,
        fuels: List<FuelRecordEntity>,
        period: StatsPeriod,
        now: Long
    ): PeriodStats {
        val start = period.startMillis(now)
        val filteredSvc = services.filter { it.dateMillis >= start }
        val filteredFuel = fuels.filter { it.dateMillis >= start }

        val fuelSpent = filteredFuel.sumOf { it.totalCost }
        val litersBought = filteredFuel.sumOf { it.liters }
        val engineOil = filteredSvc.filter { it.category == ExpenseCategory.ENGINE_OIL.name }.sumOf { it.totalCost }
        val cvtOil = filteredSvc.filter { it.category == ExpenseCategory.CVT_OIL.name }.sumOf { it.totalCost }
        val washAndOther = filteredSvc.filter {
            it.category in setOf(
                ExpenseCategory.CAR_WASH.name,
                ExpenseCategory.PARKING.name,
                ExpenseCategory.INSURANCE.name,
                ExpenseCategory.OTHER.name
            )
        }.sumOf { it.totalCost }
        val maintenance = filteredSvc.sumOf { it.totalCost } - engineOil - cvtOil - washAndOther
        val total = fuelSpent + filteredSvc.sumOf { it.totalCost }

        val partsSpent = filteredSvc.sumOf { it.partsCost }
        val laborSpent = filteredSvc.sumOf { it.laborCost }

        val breakdownRaw = mutableListOf<Triple<String, Double, androidx.compose.ui.graphics.Color>>()
        if (fuelSpent > 0.0) breakdownRaw.add(Triple("Паливо", fuelSpent, com.example.ui.theme.CatFuel))
        ExpenseCategory.entries.forEach { cat ->
            val sum = filteredSvc.filter { it.category == cat.name }.sumOf { it.totalCost }
            if (sum > 0.0) breakdownRaw.add(Triple(cat.shortUk, sum, cat.color))
        }
        val breakdown = breakdownRaw
            .sortedByDescending { it.second }
            .map { (label, amt, col) ->
                CategoryBreakdownItem(
                    label = label,
                    amount = amt,
                    color = col,
                    share = if (total > 0.0) (amt / total).toFloat() else 0f
                )
            }

        val trendBars = buildTrendBars(filteredSvc, filteredFuel, period, now)

        return PeriodStats(
            totalSpent = total,
            fuelSpent = fuelSpent,
            engineOilSpent = engineOil,
            cvtOilSpent = cvtOil,
            maintenanceSpent = maintenance.coerceAtLeast(0.0),
            washAndOtherSpent = washAndOther,
            partsSpent = partsSpent,
            laborSpent = laborSpent,
            litersBought = litersBought,
            breakdown = breakdown,
            trendBars = trendBars
        )
    }

    private fun buildTrendBars(
        services: List<ServiceRecordEntity>,
        fuels: List<FuelRecordEntity>,
        period: StatsPeriod,
        now: Long
    ): List<TrendBarItem> {
        val monthShort = arrayOf("Січ", "Лют", "Бер", "Кві", "Тра", "Чер", "Лип", "Сер", "Вер", "Жов", "Лис", "Гру")
        val dayShort = arrayOf("Нд", "Пн", "Вт", "Ср", "Чт", "Пт", "Сб")

        return when (period) {
            StatsPeriod.WEEK -> {
                (6 downTo 0).map { daysAgo ->
                    val cal = Calendar.getInstance().apply {
                        timeInMillis = now
                        add(Calendar.DAY_OF_YEAR, -daysAgo)
                        set(Calendar.HOUR_OF_DAY, 0)
                        set(Calendar.MINUTE, 0)
                        set(Calendar.SECOND, 0)
                        set(Calendar.MILLISECOND, 0)
                    }
                    val startMs = cal.timeInMillis
                    val endMs = startMs + 24L * 60 * 60 * 1000
                    val fAmt = fuels.filter { it.dateMillis in startMs until endMs }.sumOf { it.totalCost }
                    val sAmt = services.filter { it.dateMillis in startMs until endMs }.sumOf { it.totalCost }
                    TrendBarItem(dayShort[cal.get(Calendar.DAY_OF_WEEK) - 1], fAmt, sAmt)
                }
            }
            StatsPeriod.MONTH -> {
                (3 downTo 0).map { weeksAgo ->
                    val endMs = now - weeksAgo * 7L * 24 * 60 * 60 * 1000
                    val startMs = endMs - 7L * 24 * 60 * 60 * 1000
                    val fAmt = fuels.filter { it.dateMillis in startMs until endMs }.sumOf { it.totalCost }
                    val sAmt = services.filter { it.dateMillis in startMs until endMs }.sumOf { it.totalCost }
                    TrendBarItem("Тиж ${4 - weeksAgo}", fAmt, sAmt)
                }
            }
            StatsPeriod.YEAR, StatsPeriod.ALL -> {
                (5 downTo 0).map { monthsAgo ->
                    val cal = Calendar.getInstance().apply {
                        timeInMillis = now
                        add(Calendar.MONTH, -monthsAgo)
                        set(Calendar.DAY_OF_MONTH, 1)
                        set(Calendar.HOUR_OF_DAY, 0)
                        set(Calendar.MINUTE, 0)
                        set(Calendar.SECOND, 0)
                        set(Calendar.MILLISECOND, 0)
                    }
                    val startMs = cal.timeInMillis
                    val nextCal = (cal.clone() as Calendar).apply { add(Calendar.MONTH, 1) }
                    val endMs = nextCal.timeInMillis
                    val fAmt = fuels.filter { it.dateMillis in startMs until endMs }.sumOf { it.totalCost }
                    val sAmt = services.filter { it.dateMillis in startMs until endMs }.sumOf { it.totalCost }
                    TrendBarItem(monthShort[cal.get(Calendar.MONTH)], fAmt, sAmt)
                }
            }
        }
    }

    private data class CoreBundle(
        val vehicle: VehicleEntity,
        val services: List<ServiceRecordEntity>,
        val fuels: List<FuelRecordEntity>,
        val notes: List<NoteEntity>,
        val reminders: List<ReminderEntity>
    )
}
