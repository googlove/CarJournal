package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.AppPreferences
import com.example.data.ExpenseCategory
import com.example.data.Formatters
import com.example.data.FuelRecordEntity
import com.example.data.FuelType
import com.example.data.NoteCategory
import com.example.data.NoteEntity
import com.example.data.ReminderEntity
import com.example.data.ServiceRecordEntity
import com.example.data.VehicleEntity
import com.example.ui.theme.MonoFontFamily

@Composable
fun ServiceRecordDialog(
    initialRecord: ServiceRecordEntity?,
    initialCategory: ExpenseCategory,
    currentOdometerKm: Int,
    currency: String,
    onDismiss: () -> Unit,
    onSave: (ServiceRecordEntity, Boolean) -> Unit
) {
    var category by remember {
        mutableStateOf(
            initialRecord?.let { ExpenseCategory.fromName(it.category) } ?: initialCategory
        )
    }
    var title by remember { mutableStateOf(initialRecord?.title ?: category.titleUk) }
    var odometer by remember {
        mutableStateOf(
            (initialRecord?.odometerKm ?: currentOdometerKm).takeIf { it > 0 }?.toString() ?: ""
        )
    }
    var partsCost by remember {
        mutableStateOf(initialRecord?.partsCost?.takeIf { it > 0.0 }?.toString() ?: "")
    }
    var laborCost by remember {
        mutableStateOf(initialRecord?.laborCost?.takeIf { it > 0.0 }?.toString() ?: "")
    }
    var oilSpec by remember { mutableStateOf(initialRecord?.oilBrandOrSpec ?: "") }
    var station by remember { mutableStateOf(initialRecord?.serviceStation ?: "") }
    var nextDueKm by remember {
        val suggested = initialRecord?.nextDueKm ?: if (currentOdometerKm > 0 && category.defaultIntervalKm > 0) {
            currentOdometerKm + category.defaultIntervalKm
        } else null
        mutableStateOf(suggested?.toString() ?: "")
    }
    var notes by remember { mutableStateOf(initialRecord?.notes ?: "") }
    var createReminder by remember { mutableStateOf(initialRecord == null && category.defaultIntervalKm > 0) }

    val partsVal = partsCost.replace(',', '.').toDoubleOrNull() ?: 0.0
    val laborVal = laborCost.replace(',', '.').toDoubleOrNull() ?: 0.0
    val totalVal = partsVal + laborVal

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (initialRecord == null) "Новий запис ТО / витрати" else "Редагувати запис",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Категорія", style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(ExpenseCategory.entries) { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = {
                                val oldDefault = category.titleUk
                                category = cat
                                if (title.isBlank() || title == oldDefault) title = cat.titleUk
                                if (initialRecord == null && cat.defaultIntervalKm > 0) {
                                    val odo = odometer.toIntOrNull() ?: currentOdometerKm
                                    if (odo > 0) nextDueKm = (odo + cat.defaultIntervalKm).toString()
                                }
                            },
                            label = { Text(cat.shortUk) }
                        )
                    }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Назва роботи / витрати") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("service_title_input")
                )

                OutlinedTextField(
                    value = odometer,
                    onValueChange = { odometer = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Пробіг (км)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("service_odometer_input")
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = partsCost,
                        onValueChange = { partsCost = it },
                        label = { Text("Запчастини ($currency)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("service_parts_input")
                    )
                    OutlinedTextField(
                        value = laborCost,
                        onValueChange = { laborCost = it },
                        label = { Text("Робота ($currency)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("service_labor_input")
                    )
                }

                Text(
                    text = "Загальна вартість: ${Formatters.formatMoney(totalVal, currency)}",
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontFamily = MonoFontFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = MaterialTheme.colorScheme.primary
                )

                val specLabel = when (category) {
                    ExpenseCategory.ENGINE_OIL -> "Марка та в'язкість оливи (напр. 0W-20, 4.2 л)"
                    ExpenseCategory.CVT_OIL -> "Рідина CVT та тип заміни (часткова / повна)"
                    else -> "Бренд запчастин / специфікація"
                }
                OutlinedTextField(
                    value = oilSpec,
                    onValueChange = { oilSpec = it },
                    label = { Text(specLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = station,
                    onValueChange = { station = it },
                    label = { Text("СТО / Місце обслуговування") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = nextDueKm,
                    onValueChange = { nextDueKm = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Наступна заміна на пробігу (км)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                if (initialRecord == null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = createReminder,
                            onCheckedChange = { createReminder = it }
                        )
                        Text(
                            text = "Створити нагадування про наступну заміну",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Примітки") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val rec = ServiceRecordEntity(
                        id = initialRecord?.id ?: 0L,
                        category = category.name,
                        title = title.trim().ifBlank { category.titleUk },
                        dateMillis = initialRecord?.dateMillis ?: System.currentTimeMillis(),
                        odometerKm = odometer.toIntOrNull() ?: currentOdometerKm,
                        partsCost = partsVal,
                        laborCost = laborVal,
                        totalCost = totalVal,
                        oilBrandOrSpec = oilSpec.trim(),
                        serviceStation = station.trim(),
                        notes = notes.trim(),
                        nextDueKm = nextDueKm.toIntOrNull(),
                        nextDueDateMillis = initialRecord?.nextDueDateMillis
                    )
                    onSave(rec, createReminder)
                },
                modifier = Modifier.testTag("save_service_button")
            ) {
                Text("Зберегти")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Скасувати") }
        }
    )
}

@Composable
fun FuelRecordDialog(
    initialRecord: FuelRecordEntity?,
    vehicle: VehicleEntity,
    currency: String,
    onDismiss: () -> Unit,
    onSave: (FuelRecordEntity) -> Unit
) {
    var fuelType by remember {
        mutableStateOf(
            FuelType.fromName(initialRecord?.fuelType ?: vehicle.fuelType)
        )
    }
    var liters by remember { mutableStateOf(initialRecord?.liters?.takeIf { it > 0 }?.toString() ?: "") }
    var price by remember {
        mutableStateOf(
            (initialRecord?.pricePerLiter ?: vehicle.defaultFuelPricePerLiter).takeIf { it > 0 }?.toString() ?: ""
        )
    }
    var odometer by remember {
        mutableStateOf(
            (initialRecord?.odometerKm ?: vehicle.currentOdometerKm).takeIf { it > 0 }?.toString() ?: ""
        )
    }
    var station by remember { mutableStateOf(initialRecord?.stationName ?: "") }
    var isFullTank by remember { mutableStateOf(initialRecord?.isFullTank ?: true) }
    var notes by remember { mutableStateOf(initialRecord?.notes ?: "") }

    val litersVal = liters.replace(',', '.').toDoubleOrNull() ?: 0.0
    val priceVal = price.replace(',', '.').toDoubleOrNull() ?: 0.0
    val totalVal = litersVal * priceVal

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (initialRecord == null) "Нова заправка" else "Редагувати заправку",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(FuelType.entries) { ft ->
                        FilterChip(
                            selected = fuelType == ft,
                            onClick = { fuelType = ft },
                            label = { Text(ft.titleUk) }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = liters,
                        onValueChange = { liters = it },
                        label = { Text("Літри (л)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("fuel_liters_input")
                    )
                    OutlinedTextField(
                        value = price,
                        onValueChange = { price = it },
                        label = { Text("Ціна ($currency/л)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("fuel_price_input")
                    )
                }
                Text(
                    text = "Сума заправки: ${Formatters.formatMoney(totalVal, currency)}",
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontFamily = MonoFontFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = MaterialTheme.colorScheme.primary
                )
                OutlinedTextField(
                    value = odometer,
                    onValueChange = { odometer = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Поточний пробіг (км)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("fuel_odometer_input")
                )
                OutlinedTextField(
                    value = station,
                    onValueChange = { station = it },
                    label = { Text("АЗС (OKKO, WOG, UPG...)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = isFullTank, onCheckedChange = { isFullTank = it })
                    Text("Заправлено до повного бака", style = MaterialTheme.typography.bodyMedium)
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Примітки") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val rec = FuelRecordEntity(
                        id = initialRecord?.id ?: 0L,
                        dateMillis = initialRecord?.dateMillis ?: System.currentTimeMillis(),
                        odometerKm = odometer.toIntOrNull() ?: vehicle.currentOdometerKm,
                        liters = litersVal,
                        pricePerLiter = priceVal,
                        totalCost = totalVal,
                        fuelType = fuelType.name,
                        isFullTank = isFullTank,
                        stationName = station.trim(),
                        calculatedConsumption = initialRecord?.calculatedConsumption,
                        notes = notes.trim()
                    )
                    onSave(rec)
                },
                modifier = Modifier.testTag("save_fuel_button")
            ) {
                Text("Зберегти")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Скасувати") }
        }
    )
}

@Composable
fun NoteEditorDialog(
    initialNote: NoteEntity?,
    prefillTitle: String,
    prefillCategory: NoteCategory,
    prefillContent: String,
    currentOdometerKm: Int,
    onDismiss: () -> Unit,
    onSave: (NoteEntity) -> Unit
) {
    var title by remember { mutableStateOf(initialNote?.title ?: prefillTitle) }
    var content by remember { mutableStateOf(initialNote?.content ?: prefillContent) }
    var category by remember {
        mutableStateOf(
            initialNote?.let { NoteCategory.fromName(it.category) } ?: prefillCategory
        )
    }
    var odometer by remember {
        mutableStateOf(
            (initialNote?.odometerKm ?: currentOdometerKm.takeIf { it > 0 })?.toString() ?: ""
        )
    }
    var isPinned by remember { mutableStateOf(initialNote?.isPinned ?: false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (initialNote == null) "Нова офлайн-нотатка" else "Редагувати нотатку",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(NoteCategory.entries) { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat.titleUk) }
                        )
                    }
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Заголовок (напр. Заміна колодок)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("note_title_input")
                )
                OutlinedTextField(
                    value = odometer,
                    onValueChange = { odometer = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Пробіг під час запису (км, необов'язково)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it },
                    label = { Text("Деталі (коли мінялось, марка, артикули)") },
                    minLines = 4,
                    maxLines = 8,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("note_content_input")
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = isPinned, onCheckedChange = { isPinned = it })
                    Text("Закріпити вгорі списку", style = MaterialTheme.typography.bodyMedium)
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val note = NoteEntity(
                        id = initialNote?.id ?: 0L,
                        title = title.trim().ifBlank { category.titleUk },
                        content = content.trim(),
                        category = category.name,
                        odometerKm = odometer.toIntOrNull(),
                        isPinned = isPinned,
                        createdAt = initialNote?.createdAt ?: System.currentTimeMillis(),
                        updatedAt = System.currentTimeMillis()
                    )
                    onSave(note)
                },
                modifier = Modifier.testTag("save_note_button")
            ) {
                Text("Зберегти")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Скасувати") }
        }
    )
}

@Composable
fun ReminderEditorDialog(
    initialReminder: ReminderEntity?,
    currentOdometerKm: Int,
    onDismiss: () -> Unit,
    onSave: (ReminderEntity) -> Unit
) {
    var category by remember {
        mutableStateOf(
            initialReminder?.let { ExpenseCategory.fromName(it.category) } ?: ExpenseCategory.ENGINE_OIL
        )
    }
    var title by remember { mutableStateOf(initialReminder?.title ?: "Заміна: ${category.titleUk}") }
    var targetKm by remember {
        val suggested = initialReminder?.targetOdometerKm ?: if (currentOdometerKm > 0 && category.defaultIntervalKm > 0) {
            currentOdometerKm + category.defaultIntervalKm
        } else null
        mutableStateOf(suggested?.toString() ?: "")
    }
    var daysFromNow by remember {
        val existingDays = initialReminder?.targetDateMillis?.let {
            ((it - System.currentTimeMillis()) / (24L * 60 * 60 * 1000)).toInt().coerceAtLeast(1)
        } ?: 90
        mutableIntStateOf(existingDays)
    }
    var useDate by remember { mutableStateOf(initialReminder?.targetDateMillis != null || initialReminder == null) }
    var notifyEnabled by remember { mutableStateOf(initialReminder?.isNotificationEnabled ?: true) }
    var notes by remember { mutableStateOf(initialReminder?.notes ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (initialReminder == null) "Нове нагадування" else "Редагувати нагадування",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(ExpenseCategory.entries) { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = {
                                category = cat
                                if (initialReminder == null) {
                                    title = "Заміна: ${cat.titleUk}"
                                    if (currentOdometerKm > 0 && cat.defaultIntervalKm > 0) {
                                        targetKm = (currentOdometerKm + cat.defaultIntervalKm).toString()
                                    }
                                }
                            },
                            label = { Text(cat.shortUk) }
                        )
                    }
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Назва нагадування") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("reminder_title_input")
                )
                OutlinedTextField(
                    value = targetKm,
                    onValueChange = { targetKm = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Нагадати на пробігу (км)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = useDate, onCheckedChange = { useDate = it })
                    Text("Нагадати за датою", style = MaterialTheme.typography.bodyMedium)
                }
                if (useDate) {
                    val targetMs = System.currentTimeMillis() + daysFromNow * 24L * 60 * 60 * 1000
                    Text(
                        text = "Дата сповіщення: ${Formatters.formatDate(targetMs)} (через $daysFromNow дн.)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(listOf(7 to "+7 дн", 30 to "+1 міс", 90 to "+3 міс", 180 to "+6 міс", 365 to "+1 рік")) { (d, lbl) ->
                            FilterChip(
                                selected = daysFromNow == d,
                                onClick = { daysFromNow = d },
                                label = { Text(lbl) }
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Пуш-сповіщення", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = notifyEnabled, onCheckedChange = { notifyEnabled = it })
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Примітка") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val targetDate = if (useDate) {
                        System.currentTimeMillis() + daysFromNow * 24L * 60 * 60 * 1000
                    } else null
                    val rem = ReminderEntity(
                        id = initialReminder?.id ?: 0L,
                        title = title.trim().ifBlank { category.titleUk },
                        category = category.name,
                        targetOdometerKm = targetKm.toIntOrNull(),
                        targetDateMillis = targetDate,
                        isCompleted = initialReminder?.isCompleted ?: false,
                        isNotificationEnabled = notifyEnabled,
                        notes = notes.trim()
                    )
                    onSave(rem)
                },
                modifier = Modifier.testTag("save_reminder_button")
            ) {
                Text("Зберегти")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Скасувати") }
        }
    )
}

@Composable
fun VehicleProfileDialog(
    vehicle: VehicleEntity,
    onDismiss: () -> Unit,
    onSave: (VehicleEntity) -> Unit
) {
    var name by remember { mutableStateOf(vehicle.name) }
    var plate by remember { mutableStateOf(vehicle.plateNumber) }
    var year by remember { mutableStateOf(vehicle.year.toString()) }
    var vin by remember { mutableStateOf(vehicle.vin) }
    var engine by remember { mutableStateOf(vehicle.engineSpec) }
    var fuelType by remember { mutableStateOf(FuelType.fromName(vehicle.fuelType)) }
    var tankCapacity by remember { mutableStateOf(Formatters.formatDecimal(vehicle.tankCapacityLiters, 0)) }
    var currentFuel by remember { mutableStateOf(Formatters.formatDecimal(vehicle.currentFuelLiters, 1)) }
    var odometer by remember { mutableStateOf(vehicle.currentOdometerKm.toString()) }
    var avgConsumption by remember { mutableStateOf(Formatters.formatDecimal(vehicle.avgConsumptionPer100Km, 1)) }
    var fuelPrice by remember { mutableStateOf(Formatters.formatDecimal(vehicle.defaultFuelPricePerLiter, 2)) }
    var engineOilSpec by remember { mutableStateOf(vehicle.engineOilSpec) }
    var cvtSpec by remember { mutableStateOf(vehicle.cvtFluidSpec) }
    var tireSize by remember { mutableStateOf(vehicle.tireSize) }
    var tirePressure by remember { mutableStateOf(vehicle.tirePressure) }
    var batterySpec by remember { mutableStateOf(vehicle.batterySpec) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Профіль автомобіля", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Назва авто (напр. Nissan Qashqai 2.0)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("vehicle_name_input")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = plate,
                        onValueChange = { plate = it.uppercase() },
                        label = { Text("Держномер") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = year,
                        onValueChange = { year = it.filter { c -> c.isDigit() }.take(4) },
                        label = { Text("Рік") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(0.7f)
                    )
                }
                OutlinedTextField(
                    value = engine,
                    onValueChange = { engine = it },
                    label = { Text("Двигун / КПП (напр. 2.0 CVT)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(FuelType.entries) { ft ->
                        FilterChip(
                            selected = fuelType == ft,
                            onClick = { fuelType = ft },
                            label = { Text(ft.titleUk) }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = tankCapacity,
                        onValueChange = { tankCapacity = it },
                        label = { Text("Об'єм бака (л)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("vehicle_tank_input")
                    )
                    OutlinedTextField(
                        value = currentFuel,
                        onValueChange = { currentFuel = it },
                        label = { Text("Зараз у баку (л)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = avgConsumption,
                        onValueChange = { avgConsumption = it },
                        label = { Text("Витрата л/100") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = fuelPrice,
                        onValueChange = { fuelPrice = it },
                        label = { Text("Ціна пального") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = odometer,
                    onValueChange = { odometer = it.filter { c -> c.isDigit() } },
                    label = { Text("Поточний пробіг (км)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                HorizontalDivider()
                OutlinedTextField(
                    value = vin,
                    onValueChange = { vin = it.uppercase() },
                    label = { Text("VIN-код") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = engineOilSpec,
                    onValueChange = { engineOilSpec = it },
                    label = { Text("Допуск моторної оливи") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = cvtSpec,
                    onValueChange = { cvtSpec = it },
                    label = { Text("Допуск оливи CVT / КПП") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = tireSize,
                        onValueChange = { tireSize = it },
                        label = { Text("Шини") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = tirePressure,
                        onValueChange = { tirePressure = it },
                        label = { Text("Тиск") },
                        singleLine = true,
                        modifier = Modifier.weight(0.8f)
                    )
                }
                OutlinedTextField(
                    value = batterySpec,
                    onValueChange = { batterySpec = it },
                    label = { Text("Акумулятор (АКБ)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val tank = (tankCapacity.replace(',', '.').toDoubleOrNull() ?: vehicle.tankCapacityLiters).coerceIn(10.0, 200.0)
                    val fuelNow = (currentFuel.replace(',', '.').toDoubleOrNull() ?: vehicle.currentFuelLiters).coerceIn(0.0, tank)
                    onSave(
                        vehicle.copy(
                            name = name.trim().ifBlank { "Мій автомобіль" },
                            plateNumber = plate.trim(),
                            year = year.toIntOrNull() ?: vehicle.year,
                            vin = vin.trim(),
                            engineSpec = engine.trim(),
                            fuelType = fuelType.name,
                            tankCapacityLiters = tank,
                            currentFuelLiters = fuelNow,
                            currentOdometerKm = odometer.toIntOrNull() ?: vehicle.currentOdometerKm,
                            avgConsumptionPer100Km = (avgConsumption.replace(',', '.').toDoubleOrNull() ?: vehicle.avgConsumptionPer100Km).coerceIn(1.0, 50.0),
                            defaultFuelPricePerLiter = (fuelPrice.replace(',', '.').toDoubleOrNull() ?: vehicle.defaultFuelPricePerLiter).coerceAtLeast(0.0),
                            engineOilSpec = engineOilSpec.trim(),
                            cvtFluidSpec = cvtSpec.trim(),
                            tireSize = tireSize.trim(),
                            tirePressure = tirePressure.trim(),
                            batterySpec = batterySpec.trim()
                        )
                    )
                },
                modifier = Modifier.testTag("save_vehicle_button")
            ) {
                Text("Зберегти")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Скасувати") }
        }
    )
}

@Composable
fun OdometerQuickDialog(
    currentKm: Int,
    onDismiss: () -> Unit,
    onSave: (Int) -> Unit
) {
    var input by remember { mutableStateOf(currentKm.takeIf { it > 0 }?.toString() ?: "") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Оновити пробіг", style = MaterialTheme.typography.titleLarge) },
        text = {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it.filter { ch -> ch.isDigit() } },
                label = { Text("Поточний пробіг на одометрі (км)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("odometer_quick_input")
            )
        },
        confirmButton = {
            TextButton(
                onClick = { input.toIntOrNull()?.let(onSave) },
                modifier = Modifier.testTag("save_odometer_button")
            ) {
                Text("Оновити")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Скасувати") }
        }
    )
}

@Composable
fun AppearanceSettingsDialog(
    prefs: AppPreferences,
    onToggleDark: () -> Unit,
    onToggleLiquidGlass: () -> Unit,
    onSelectCurrency: (String) -> Unit,
    onToggleNotifications: (Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Оформлення та налаштування", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Темна тема", style = MaterialTheme.typography.titleSmall)
                        Text(
                            if (prefs.isDarkTheme) "Увімкнено (темна палітра)" else "Вимкнено (світла палітра)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = prefs.isDarkTheme,
                        onCheckedChange = { onToggleDark() },
                        modifier = Modifier.testTag("settings_dark_theme_switch")
                    )
                }

                HorizontalDivider()

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Liquid Glass Design", style = MaterialTheme.typography.titleSmall)
                        Text(
                            if (prefs.isLiquidGlass) "Напівпрозоре скло, відблиски та градієнти" else "Класичний матовий Material 3",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = prefs.isLiquidGlass,
                        onCheckedChange = { onToggleLiquidGlass() },
                        modifier = Modifier.testTag("settings_liquid_glass_switch")
                    )
                }

                HorizontalDivider()

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Пуш-сповіщення ТО", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Сповіщення про пробіг і дату",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = prefs.notificationsEnabled,
                        onCheckedChange = onToggleNotifications
                    )
                }

                HorizontalDivider()

                Column {
                    Text("Валюта обліку", style = MaterialTheme.typography.titleSmall)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("₴", "$", "€", "zł").forEach { cur ->
                            FilterChip(
                                selected = prefs.currency == cur,
                                onClick = { onSelectCurrency(cur) },
                                label = { Text(cur) }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Готово") }
        }
    )
}
