package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.Formatters
import com.example.data.FuelRecordEntity
import com.example.data.FuelType
import com.example.data.TripRecordEntity
import com.example.ui.components.CategoryIconBadge
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SectionHeader
import com.example.ui.theme.CatFuel
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldOk
import com.example.ui.theme.GlassCard
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.WarmAmber
import com.example.viewmodel.AutoLogUiState

@Composable
fun FuelScreen(
    state: AutoLogUiState,
    onAddFuel: () -> Unit,
    onEditFuel: (FuelRecordEntity) -> Unit,
    onDeleteFuel: (Long) -> Unit,
    onDeleteTrip: (Long) -> Unit,
    contentPadding: PaddingValues
) {
    val currency = state.prefs.currency
    val vehicle = state.vehicle

    // Calculator mode: 0 = L/100km calculator, 1 = Trip cost estimator
    var calcMode by rememberSaveable { mutableIntStateOf(0) }
    var distInput by rememberSaveable { mutableStateOf("450") }
    var litersInput by rememberSaveable { mutableStateOf("38") }
    var priceInput by rememberSaveable(vehicle.defaultFuelPricePerLiter) {
        mutableStateOf(Formatters.formatDecimal(vehicle.defaultFuelPricePerLiter, 2))
    }
    var avgConsInput by rememberSaveable(vehicle.avgConsumptionPer100Km) {
        mutableStateOf(Formatters.formatDecimal(vehicle.avgConsumptionPer100Km, 1))
    }
    var passengersInput by rememberSaveable { mutableStateOf("1") }

    val distVal = distInput.replace(',', '.').toDoubleOrNull() ?: 0.0
    val litersVal = litersInput.replace(',', '.').toDoubleOrNull() ?: 0.0
    val priceVal = priceInput.replace(',', '.').toDoubleOrNull() ?: 0.0
    val consVal = avgConsInput.replace(',', '.').toDoubleOrNull() ?: 0.0
    val passengersVal = (passengersInput.toIntOrNull() ?: 1).coerceAtLeast(1)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("fuel_list"),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = contentPadding.calculateTopPadding() + 8.dp,
            bottom = contentPadding.calculateBottomPadding() + 96.dp
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Fuel spending summary strip (Week / Month / Year)
        item {
            SectionHeader(
                title = "Витрати на пальне",
                subtitle = "Середня витрата: ${Formatters.formatDecimal(vehicle.avgConsumptionPer100Km, 1)} л/100 км"
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FuelStatBox("Тиждень", Formatters.formatMoney(state.weekFuelSpent, currency), Modifier.weight(1f))
                FuelStatBox("Місяць", Formatters.formatMoney(state.monthFuelSpent, currency), Modifier.weight(1f))
                FuelStatBox("Рік", Formatters.formatMoney(state.yearFuelSpent, currency), Modifier.weight(1f))
            }
        }

        // 2. Interactive Fuel Consumption Calculator per 100 km + Trip Cost Calculator
        item {
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("fuel_calculator_card"),
                accentTint = CatFuel
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CategoryIconBadge(
                        icon = Icons.Rounded.Calculate,
                        tint = CatFuel,
                        contentDescription = "Калькулятор витрати пального"
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text("Калькулятор пального", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Витрата на 100 км та вартість поїздки",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = calcMode == 0,
                        onClick = { calcMode = 0 },
                        label = { Text("Витрата л/100 км") },
                        modifier = Modifier.testTag("calc_mode_consumption")
                    )
                    FilterChip(
                        selected = calcMode == 1,
                        onClick = { calcMode = 1 },
                        label = { Text("Вартість поїздки") },
                        modifier = Modifier.testTag("calc_mode_trip")
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))

                if (calcMode == 0) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = distInput,
                            onValueChange = { distInput = it },
                            label = { Text("Пробіг (км)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("calc_distance_input")
                        )
                        OutlinedTextField(
                            value = litersInput,
                            onValueChange = { litersInput = it },
                            label = { Text("Пальне (л)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("calc_liters_input")
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = priceInput,
                        onValueChange = { priceInput = it },
                        label = { Text("Ціна за 1 літр ($currency)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    val per100 = if (distVal > 0.0) (litersVal / distVal) * 100.0 else 0.0
                    val totalCost = litersVal * priceVal
                    val costPerKm = if (distVal > 0.0) totalCost / distVal else 0.0

                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CalcResultPill(
                            label = "Витрата",
                            value = "${Formatters.formatDecimal(per100, 2)} л/100",
                            accent = CatFuel,
                            modifier = Modifier.weight(1f)
                        )
                        CalcResultPill(
                            label = "Ціна 1 км",
                            value = "${Formatters.formatDecimal(costPerKm, 2)} $currency",
                            accent = EmeraldOk,
                            modifier = Modifier.weight(1f)
                        )
                        CalcResultPill(
                            label = "Всього",
                            value = Formatters.formatMoney(totalCost, currency),
                            accent = WarmAmber,
                            modifier = Modifier.weight(1f)
                        )
                    }
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = distInput,
                            onValueChange = { distInput = it },
                            label = { Text("Відстань (км)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = avgConsInput,
                            onValueChange = { avgConsInput = it },
                            label = { Text("л / 100 км") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = priceInput,
                            onValueChange = { priceInput = it },
                            label = { Text("Ціна ($currency/л)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = passengersInput,
                            onValueChange = { passengersInput = it },
                            label = { Text("Пасажирів") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    val neededLiters = distVal * (consVal / 100.0)
                    val tripCost = neededLiters * priceVal
                    val perPerson = tripCost / passengersVal

                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CalcResultPill(
                            label = "Потрібно",
                            value = "${Formatters.formatDecimal(neededLiters, 1)} л",
                            accent = CatFuel,
                            modifier = Modifier.weight(1f)
                        )
                        CalcResultPill(
                            label = "Бюджет",
                            value = Formatters.formatMoney(tripCost, currency),
                            accent = WarmAmber,
                            modifier = Modifier.weight(1f)
                        )
                        CalcResultPill(
                            label = "На 1 ос.",
                            value = Formatters.formatMoney(perPerson, currency),
                            accent = EmeraldOk,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // 3. GPS Trips History (from Live Driving Tracker)
        if (state.trips.isNotEmpty()) {
            item {
                SectionHeader(
                    title = "Записані GPS-поїздки (${state.trips.size})",
                    subtitle = "Автоматичний підрахунок під час руху"
                )
            }
            items(state.trips, key = { "trip_${it.id}" }) { trip ->
                TripCard(trip = trip, currency = currency, onDelete = { onDeleteTrip(trip.id) })
            }
        }

        // 4. Fuel Fill-ups History
        item {
            SectionHeader(
                title = "Історія заправок (${state.fuelRecords.size})",
                actionLabel = "+ Заправка",
                onActionClick = onAddFuel
            )
        }

        if (state.fuelRecords.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.LocalGasStation,
                    title = "Заправок ще не додано",
                    description = "Записуйте літри, ціну та пробіг — застосунок автоматично підрахує фактичну витрату на 100 км і оновить рівень бака.",
                    actionText = "Додати заправку",
                    onAction = onAddFuel
                )
            }
        } else {
            items(state.fuelRecords, key = { "f_${it.id}" }) { rec ->
                FuelHistoryCard(
                    record = rec,
                    currency = currency,
                    onEdit = { onEditFuel(rec) },
                    onDelete = { onDeleteFuel(rec.id) }
                )
            }
        }
    }
}

@Composable
private fun FuelStatBox(label: String, value: String, modifier: Modifier = Modifier) {
    GlassCard(modifier = modifier, contentPadding = 12.dp, accentTint = CatFuel) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(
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
private fun CalcResultPill(
    label: String,
    value: String,
    accent: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(accent.copy(alpha = 0.14f))
            .padding(vertical = 10.dp, horizontal = 8.dp),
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
            color = accent,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun TripCard(
    trip: TripRecordEntity,
    currency: String,
    onDelete: () -> Unit
) {
    GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = 14.dp) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CategoryIconBadge(
                icon = Icons.Rounded.Route,
                tint = ElectricCyan,
                contentDescription = "GPS поїздка"
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${Formatters.formatDecimal(trip.distanceKm, 2)} км • ${Formatters.formatDecimal(trip.fuelUsedLiters, 2)} л",
                    style = MaterialTheme.typography.titleSmall.copy(fontFamily = MonoFontFamily)
                )
                Text(
                    text = "${Formatters.formatDateTime(trip.startTimeMillis)} • Макс: ${Formatters.formatDecimal(trip.maxSpeedKmh, 0)} км/г",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = Formatters.formatMoney(trip.fuelCost, currency),
                style = MaterialTheme.typography.titleSmall.copy(
                    fontFamily = MonoFontFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = WarmAmber
            )
            IconButton(onClick = onDelete) {
                Icon(
                    Icons.Rounded.Delete,
                    contentDescription = "Видалити поїздку",
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun FuelHistoryCard(
    record: FuelRecordEntity,
    currency: String,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = 14.dp,
        onClick = onEdit
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CategoryIconBadge(
                icon = Icons.Rounded.LocalGasStation,
                tint = CatFuel,
                contentDescription = "Заправка"
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = FuelType.fromName(record.fuelType).titleUk +
                            if (record.stationName.isNotBlank()) " • ${record.stationName}" else "",
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = Formatters.formatDate(record.dateMillis),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = "${Formatters.formatDecimal(record.liters, 1)} л × ${Formatters.formatDecimal(record.pricePerLiter, 2)} $currency • ${Formatters.formatKm(record.odometerKm)}",
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (record.isFullTank) {
                            Surface(color = EmeraldOk.copy(alpha = 0.14f), shape = RoundedCornerShape(8.dp)) {
                                Text(
                                    text = "Повний бак",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = EmeraldOk,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                        record.calculatedConsumption?.let { cons ->
                            Surface(color = CatFuel.copy(alpha = 0.14f), shape = RoundedCornerShape(8.dp)) {
                                Text(
                                    text = "${Formatters.formatDecimal(cons, 1)} л/100 км",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CatFuel,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = Formatters.formatMoney(record.totalCost, currency),
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontFamily = MonoFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = CatFuel
                        )
                        IconButton(onClick = onEdit) {
                            Icon(
                                Icons.Rounded.Edit,
                                contentDescription = "Редагувати",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        IconButton(onClick = onDelete) {
                            Icon(
                                Icons.Rounded.Delete,
                                contentDescription = "Видалити",
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
