package com.example.ui.screens

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.NoteAdd
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.ExpenseCategory
import com.example.data.Formatters
import com.example.data.FuelType
import com.example.ui.components.CategoryIconBadge
import com.example.ui.components.FuelTankGaugeBar
import com.example.ui.components.SectionHeader
import com.example.ui.theme.CatEngineOil
import com.example.ui.theme.CatFuel
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldOk
import com.example.ui.theme.GlassCard
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.WarmAmber
import com.example.viewmodel.AutoLogUiState
import com.example.viewmodel.MaintenanceHealthItem

@Composable
fun DashboardScreen(
    state: AutoLogUiState,
    onEditVehicle: () -> Unit,
    onUpdateOdometer: () -> Unit,
    onQuickAddService: (ExpenseCategory) -> Unit,
    onQuickAddFuel: () -> Unit,
    onQuickAddNote: () -> Unit,
    onOpenReminders: () -> Unit,
    onStartTrip: () -> Boolean,
    onTogglePauseTrip: () -> Unit,
    onStopTrip: () -> Unit,
    onCopyMessage: (String) -> Unit,
    contentPadding: PaddingValues
) {
    val vehicle = state.vehicle
    val currency = state.prefs.currency
    val clipboard = LocalClipboardManager.current

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        val granted = result[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            result[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            onStartTrip()
        } else {
            onCopyMessage("Для GPS-підрахунку пального потрібен дозвіл на локацію")
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("dashboard_list"),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = contentPadding.calculateTopPadding() + 8.dp,
            bottom = contentPadding.calculateBottomPadding() + 96.dp
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Hero Vehicle Card with generated automotive illustration
        item {
            VehicleHeroCard(
                vehicleName = vehicle.name,
                plate = vehicle.plateNumber,
                year = vehicle.year,
                engineSpec = vehicle.engineSpec,
                fuelType = FuelType.fromName(vehicle.fuelType).titleUk,
                odometerKm = vehicle.currentOdometerKm,
                onEditVehicle = onEditVehicle,
                onUpdateOdometer = onUpdateOdometer
            )
        }

        // Urgent reminders alert banner
        if (state.urgentRemindersCount > 0) {
            item {
                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("urgent_reminders_banner"),
                    accentTint = CoralAlert,
                    onClick = onOpenReminders
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CategoryIconBadge(
                            icon = Icons.Rounded.NotificationsActive,
                            tint = CoralAlert,
                            contentDescription = "Термінові нагадування"
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Потрібне обслуговування (${state.urgentRemindersCount})",
                                style = MaterialTheme.typography.titleMedium,
                                color = CoralAlert
                            )
                            Text(
                                text = "Натисніть, щоб переглянути нагадування за пробігом або датою",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // 2. Fuel Tank Level & Estimated Range Card
        item {
            val currentLiters = if (state.liveTrip.isTracking) {
                state.liveTrip.remainingTankLiters
            } else {
                vehicle.currentFuelLiters
            }
            val estRangeKm = if (vehicle.avgConsumptionPer100Km > 0.1) {
                ((currentLiters / vehicle.avgConsumptionPer100Km) * 100.0).toInt()
            } else 0

            GlassCard(modifier = Modifier.fillMaxWidth(), accentTint = CatFuel) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.LocalGasStation,
                            contentDescription = "Бак пального",
                            tint = CatFuel,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Бак • ${Formatters.formatDecimal(currentLiters, 1)} / ${Formatters.formatDecimal(vehicle.tankCapacityLiters, 0)} л",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                    Text(
                        text = "~${Formatters.formatKm(estRangeKm)}",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = EmeraldOk
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                FuelTankGaugeBar(
                    currentLiters = currentLiters,
                    tankCapacityLiters = vehicle.tankCapacityLiters
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Сер. витрата: ${Formatters.formatDecimal(vehicle.avgConsumptionPer100Km, 1)} л/100 км",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Ціна: ${Formatters.formatDecimal(vehicle.defaultFuelPricePerLiter, 2)} $currency/л",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // 3. Live GPS Driving Fuel & Cost Tracker
        item {
            LiveDrivingTrackerCard(
                state = state,
                currency = currency,
                onRequestStart = {
                    val started = onStartTrip()
                    if (!started) {
                        locationPermissionLauncher.launch(
                            arrayOf(
                                Manifest.permission.ACCESS_FINE_LOCATION,
                                Manifest.permission.ACCESS_COARSE_LOCATION
                            )
                        )
                    }
                },
                onTogglePause = onTogglePauseTrip,
                onStop = onStopTrip
            )
        }

        // 4. Quick Actions Row
        item {
            SectionHeader(title = "Швидкі дії")
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QuickActionTile(
                    icon = Icons.Rounded.WaterDrop,
                    label = "Олива / CVT",
                    tint = CatEngineOil,
                    tag = "quick_add_oil",
                    onClick = { onQuickAddService(ExpenseCategory.ENGINE_OIL) },
                    modifier = Modifier.weight(1f)
                )
                QuickActionTile(
                    icon = Icons.Rounded.LocalGasStation,
                    label = "Заправка",
                    tint = CatFuel,
                    tag = "quick_add_fuel",
                    onClick = onQuickAddFuel,
                    modifier = Modifier.weight(1f)
                )
                QuickActionTile(
                    icon = Icons.Rounded.Build,
                    label = "ТО / Витрата",
                    tint = EmeraldOk,
                    tag = "quick_add_service",
                    onClick = { onQuickAddService(ExpenseCategory.TO_SERVICE) },
                    modifier = Modifier.weight(1f)
                )
                QuickActionTile(
                    icon = Icons.Rounded.NoteAdd,
                    label = "Нотатка",
                    tint = ElectricCyan,
                    tag = "quick_add_note",
                    onClick = onQuickAddNote,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // 5. Spending Snapshot Strip (Week / Month / Year)
        item {
            SectionHeader(title = "Витрати на авто", subtitle = "Загальні витрати (паливо + ТО + сервіс)")
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                PeriodMiniCard(
                    title = "Тиждень",
                    total = Formatters.formatMoney(state.weekTotalSpent, currency),
                    sub = "Паливо: ${Formatters.formatMoney(state.weekFuelSpent, currency)}",
                    modifier = Modifier.weight(1f)
                )
                PeriodMiniCard(
                    title = "Місяць",
                    total = Formatters.formatMoney(state.monthTotalSpent, currency),
                    sub = "Олива: ${Formatters.formatMoney(state.monthOilSpent, currency)}",
                    modifier = Modifier.weight(1f)
                )
                PeriodMiniCard(
                    title = "Рік",
                    total = Formatters.formatMoney(state.yearTotalSpent, currency),
                    sub = "Паливо: ${Formatters.formatMoney(state.yearFuelSpent, currency)}",
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // 6. Maintenance Health Indicators (Oil, CVT, Filters, Brakes, Spark Plugs, Battery)
        item {
            SectionHeader(
                title = "Ресурс обслуговування",
                subtitle = "Натисніть на вузол, щоб зафіксувати заміну"
            )
            Spacer(modifier = Modifier.height(10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                state.healthItems.forEach { item ->
                    MaintenanceHealthRow(
                        item = item,
                        onClick = { onQuickAddService(item.category) }
                    )
                }
            }
        }

        // 7. Technical Specs & Documents Passport Card ("Все чого не вистачає")
        item {
            SectionHeader(
                title = "Техпаспорт і специфікації",
                actionLabel = "Змінити",
                onActionClick = onEditVehicle
            )
            Spacer(modifier = Modifier.height(8.dp))
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                SpecRow(
                    label = "VIN-код",
                    value = vehicle.vin.ifBlank { "Не вказано" },
                    trailingIcon = if (vehicle.vin.isNotBlank()) Icons.Rounded.ContentCopy else null,
                    onTrailingClick = {
                        if (vehicle.vin.isNotBlank()) {
                            clipboard.setText(AnnotatedString(vehicle.vin))
                            onCopyMessage("VIN скопійовано")
                        }
                    }
                )
                SpecRow(label = "Моторна олива", value = vehicle.engineOilSpec.ifBlank { "—" })
                SpecRow(label = "Олива CVT / КПП", value = vehicle.cvtFluidSpec.ifBlank { "—" })
                SpecRow(label = "Шини / Тиск", value = "${vehicle.tireSize} • ${vehicle.tirePressure}")
                SpecRow(label = "Акумулятор", value = vehicle.batterySpec.ifBlank { "—" })
                if (vehicle.insuranceExpiryMillis > 0L) {
                    SpecRow(label = "Автоцивілка до", value = Formatters.formatDate(vehicle.insuranceExpiryMillis))
                }
                if (vehicle.techInspectionExpiryMillis > 0L) {
                    SpecRow(label = "Техогляд до", value = Formatters.formatDate(vehicle.techInspectionExpiryMillis))
                }
            }
        }
    }
}

@Composable
private fun VehicleHeroCard(
    vehicleName: String,
    plate: String,
    year: Int,
    engineSpec: String,
    fuelType: String,
    odometerKm: Int,
    onEditVehicle: () -> Unit,
    onUpdateOdometer: () -> Unit
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_car_hero_1798476380377)
    } else null

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(16f / 9.2f)
            .clip(RoundedCornerShape(26.dp))
    ) {
        AsyncImage(
            model = R.drawable.img_car_hero_1798476380377,
            contentDescription = "Ілюстрація автомобіля $vehicleName",
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            Color(0xFF060C18).copy(alpha = 0.90f),
                            Color(0xFF060C18).copy(alpha = 0.56f),
                            Color.Transparent
                        )
                    )
                )
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color.Transparent, Color(0xFF060C18).copy(alpha = 0.78f))
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    if (plate.isNotBlank()) {
                        Surface(
                            color = Color.White.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = plate,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = MonoFontFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                    }
                    Text(
                        text = vehicleName,
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "$year • $engineSpec • $fuelType",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFCBD5E1),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                IconButton(
                    onClick = onEditVehicle,
                    modifier = Modifier.testTag("edit_vehicle_button")
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.18f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = "Редагувати авто",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Surface(
                    onClick = onUpdateOdometer,
                    shape = RoundedCornerShape(14.dp),
                    color = ElectricCyan.copy(alpha = 0.22f),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("odometer_chip")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Speed,
                            contentDescription = "Одометр",
                            tint = ElectricCyan,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = Formatters.formatKm(odometerKm),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = MonoFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "Оновити пробіг",
                            tint = ElectricCyan,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LiveDrivingTrackerCard(
    state: AutoLogUiState,
    currency: String,
    onRequestStart: () -> Unit,
    onTogglePause: () -> Unit,
    onStop: () -> Unit
) {
    val trip = state.liveTrip
    val accent = if (trip.isTracking) EmeraldOk else ElectricCyan

    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("live_trip_card"),
        accentTint = accent
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                CategoryIconBadge(
                    icon = if (trip.isTracking) Icons.Rounded.GpsFixed else Icons.Rounded.DirectionsCar,
                    tint = accent,
                    contentDescription = "GPS трекер поїздки"
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = if (trip.isTracking) "Поїздка активна (GPS)" else "Автопідрахунок в русі",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = trip.statusMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (trip.isTracking) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (trip.isTracking) {
                Surface(
                    color = accent.copy(alpha = 0.18f),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        text = "${Formatters.formatDecimal(trip.currentSpeedKmh, 0)} км/г",
                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFontFamily),
                        color = accent,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }
        }

        AnimatedVisibility(visible = trip.isTracking) {
            Column {
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LiveMetricBox(
                        label = "Відстань",
                        value = "${Formatters.formatDecimal(trip.distanceKm, 2)} км",
                        modifier = Modifier.weight(1f)
                    )
                    LiveMetricBox(
                        label = "Витрачено",
                        value = "${Formatters.formatDecimal(trip.fuelUsedLiters, 2)} л",
                        modifier = Modifier.weight(1f)
                    )
                    LiveMetricBox(
                        label = "Вартість",
                        value = Formatters.formatMoney(trip.fuelCost, currency),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (!trip.isTracking) {
            Button(
                onClick = onRequestStart,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("start_gps_trip_button"),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Почати поїздку (GPS-лічильник пального)")
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onTogglePause,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("pause_gps_trip_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(
                        imageVector = if (trip.isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                        contentDescription = null
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (trip.isPaused) "Продовжити" else "Пауза")
                }
                Button(
                    onClick = onStop,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("stop_gps_trip_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Rounded.Stop, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Завершити")
                }
            }
        }
    }
}

@Composable
private fun LiveMetricBox(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
            .padding(vertical = 8.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall.copy(
                fontFamily = MonoFontFamily,
                fontWeight = FontWeight.Bold
            ),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun QuickActionTile(
    icon: ImageVector,
    label: String,
    tint: Color,
    tag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    GlassCard(
        modifier = modifier.testTag(tag),
        contentPadding = 10.dp,
        accentTint = tint,
        onClick = onClick
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(tint.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(20.dp))
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun PeriodMiniCard(
    title: String,
    total: String,
    sub: String,
    modifier: Modifier = Modifier
) {
    GlassCard(modifier = modifier, contentPadding = 12.dp) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = total,
            style = MaterialTheme.typography.titleMedium.copy(
                fontFamily = MonoFontFamily,
                fontWeight = FontWeight.Bold
            ),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = sub,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun MaintenanceHealthRow(
    item: MaintenanceHealthItem,
    onClick: () -> Unit
) {
    val barColor = when {
        item.lastRecord == null -> MaterialTheme.colorScheme.outline
        item.isOverdue -> CoralAlert
        item.progressFraction >= 0.8f -> WarmAmber
        else -> EmeraldOk
    }

    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = 14.dp,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CategoryIconBadge(
                icon = item.category.icon,
                tint = item.category.color,
                contentDescription = item.category.titleUk
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = item.category.titleUk,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = when {
                            item.lastRecord == null -> "Немає запису"
                            item.isOverdue -> "Прострочено ${Formatters.formatKm(-item.kmRemaining)}"
                            else -> "Ще ${Formatters.formatKm(item.kmRemaining)}"
                        },
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = barColor
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { if (item.lastRecord == null) 0f else item.progressFraction },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(99.dp)),
                    color = barColor,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    strokeCap = StrokeCap.Round
                )
                Spacer(modifier = Modifier.height(4.dp))
                val lastInfo = item.lastRecord?.let {
                    "Остання заміна: ${Formatters.formatKm(it.odometerKm)} (${Formatters.formatDate(it.dateMillis)})"
                } ?: "Інтервал: ${Formatters.formatKm(item.intervalKm)} • Натисніть щоб додати"
                Text(
                    text = lastInfo,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun SpecRow(
    label: String,
    value: String,
    trailingIcon: ImageVector? = null,
    onTrailingClick: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontFamily = MonoFontFamily,
                    fontWeight = FontWeight.Medium
                ),
                color = MaterialTheme.colorScheme.onSurface
            )
            if (trailingIcon != null && onTrailingClick != null) {
                IconButton(onClick = onTrailingClick) {
                    Icon(
                        imageVector = trailingIcon,
                        contentDescription = "Копіювати $label",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}
