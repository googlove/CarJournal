package com.example.ui.screens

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ExpenseCategory
import com.example.data.Formatters
import com.example.data.FuelRecordEntity
import com.example.data.FuelType
import com.example.data.ServiceRecordEntity
import com.example.ui.components.CategoryIconBadge
import com.example.ui.components.EmptyStateCard
import com.example.ui.theme.CatFuel
import com.example.ui.theme.EmeraldOk
import com.example.ui.theme.GlassCard
import com.example.ui.theme.MonoFontFamily
import com.example.viewmodel.AutoLogUiState

private sealed interface JournalTimelineEntry {
    val dateMillis: Long
    val totalCost: Double
    val key: String

    data class Service(val item: ServiceRecordEntity) : JournalTimelineEntry {
        override val dateMillis: Long get() = item.dateMillis
        override val totalCost: Double get() = item.totalCost
        override val key: String get() = "svc_${item.id}"
    }

    data class Fuel(val item: FuelRecordEntity) : JournalTimelineEntry {
        override val dateMillis: Long get() = item.dateMillis
        override val totalCost: Double get() = item.totalCost
        override val key: String get() = "fuel_${item.id}"
    }
}

@Composable
fun JournalScreen(
    state: AutoLogUiState,
    onAddService: (ExpenseCategory) -> Unit,
    onEditService: (ServiceRecordEntity) -> Unit,
    onDeleteService: (Long) -> Unit,
    onEditFuel: (FuelRecordEntity) -> Unit,
    onDeleteFuel: (Long) -> Unit,
    contentPadding: PaddingValues
) {
    // Filter key: "ALL", "FUEL", or ExpenseCategory.name
    var selectedFilter by rememberSaveable { mutableStateOf("ALL") }
    val currency = state.prefs.currency

    val entries: List<JournalTimelineEntry> = buildList {
        if (selectedFilter == "ALL" || selectedFilter != "FUEL") {
            state.serviceRecords
                .filter { selectedFilter == "ALL" || it.category == selectedFilter }
                .forEach { add(JournalTimelineEntry.Service(it)) }
        }
        if (selectedFilter == "ALL" || selectedFilter == "FUEL") {
            state.fuelRecords.forEach { add(JournalTimelineEntry.Fuel(it)) }
        }
    }.sortedByDescending { it.dateMillis }

    val filteredTotal = entries.sumOf { it.totalCost }
    val filteredParts = entries.filterIsInstance<JournalTimelineEntry.Service>().sumOf { it.item.partsCost }
    val filteredLabor = entries.filterIsInstance<JournalTimelineEntry.Service>().sumOf { it.item.laborCost }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("journal_list"),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = contentPadding.calculateTopPadding() + 8.dp,
            bottom = contentPadding.calculateBottomPadding() + 96.dp
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Filter chips strip covering Engine Oil, CVT Oil, Fuel, TO, Filters, Brakes, Spark Plugs, Battery, Car Wash, etc.
        item {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                item {
                    FilterChip(
                        selected = selectedFilter == "ALL",
                        onClick = { selectedFilter = "ALL" },
                        label = { Text("Усі (${state.serviceRecords.size + state.fuelRecords.size})") }
                    )
                }
                item {
                    FilterChip(
                        selected = selectedFilter == ExpenseCategory.ENGINE_OIL.name,
                        onClick = { selectedFilter = ExpenseCategory.ENGINE_OIL.name },
                        label = { Text("Олива ДВЗ") }
                    )
                }
                item {
                    FilterChip(
                        selected = selectedFilter == ExpenseCategory.CVT_OIL.name,
                        onClick = { selectedFilter = ExpenseCategory.CVT_OIL.name },
                        label = { Text("Олива CVT") }
                    )
                }
                item {
                    FilterChip(
                        selected = selectedFilter == "FUEL",
                        onClick = { selectedFilter = "FUEL" },
                        label = { Text("Паливо") }
                    )
                }
                items(
                    ExpenseCategory.entries.filter {
                        it != ExpenseCategory.ENGINE_OIL && it != ExpenseCategory.CVT_OIL
                    }
                ) { cat ->
                    FilterChip(
                        selected = selectedFilter == cat.name,
                        onClick = { selectedFilter = cat.name },
                        label = { Text(cat.shortUk) }
                    )
                }
            }
        }

        // Filtered summary card
        item {
            GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = 14.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Записів у журналі: ${entries.size}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = Formatters.formatMoney(filteredTotal, currency),
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontFamily = MonoFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    if (filteredParts > 0.0 || filteredLabor > 0.0) {
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "Запчастини: ${Formatters.formatMoney(filteredParts, currency)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "Робота: ${Formatters.formatMoney(filteredLabor, currency)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        if (entries.isEmpty()) {
            item {
                val targetCat = ExpenseCategory.entries.firstOrNull { it.name == selectedFilter }
                    ?: ExpenseCategory.ENGINE_OIL
                EmptyStateCard(
                    icon = Icons.Rounded.Build,
                    title = "Журнал обслуговування порожній",
                    description = "Фіксуйте заміну моторної оливи, оливи в CVT, фільтри, колодки, свічки, акумулятор, автомийки та вартість робіт із запчастинами.",
                    actionText = "Додати перший запис",
                    onAction = { onAddService(targetCat) }
                )
            }
        } else {
            items(entries, key = { it.key }) { entry ->
                when (entry) {
                    is JournalTimelineEntry.Service -> ServiceRecordCard(
                        record = entry.item,
                        currency = currency,
                        onEdit = { onEditService(entry.item) },
                        onDelete = { onDeleteService(entry.item.id) }
                    )
                    is JournalTimelineEntry.Fuel -> FuelTimelineCard(
                        record = entry.item,
                        currency = currency,
                        onEdit = { onEditFuel(entry.item) },
                        onDelete = { onDeleteFuel(entry.item.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun ServiceRecordCard(
    record: ServiceRecordEntity,
    currency: String,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val cat = ExpenseCategory.fromName(record.category)
    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = 14.dp,
        onClick = onEdit
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top
        ) {
            CategoryIconBadge(
                icon = cat.icon,
                tint = cat.color,
                contentDescription = cat.titleUk
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = cat.shortUk,
                        style = MaterialTheme.typography.labelMedium,
                        color = cat.color
                    )
                    Text(
                        text = Formatters.formatDate(record.dateMillis),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = record.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (record.oilBrandOrSpec.isNotBlank()) {
                    Text(
                        text = record.oilBrandOrSpec,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        if (record.odometerKm > 0) {
                            Text(
                                text = "Пробіг: ${Formatters.formatKm(record.odometerKm)}",
                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (record.partsCost > 0.0 || record.laborCost > 0.0) {
                            Text(
                                text = "Запч: ${Formatters.formatMoney(record.partsCost, currency)} • Робота: ${Formatters.formatMoney(record.laborCost, currency)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Text(
                        text = Formatters.formatMoney(record.totalCost, currency),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                if (record.nextDueKm != null || record.serviceStation.isNotBlank() || record.notes.isNotBlank()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            record.nextDueKm?.let {
                                Surface(
                                    color = EmeraldOk.copy(alpha = 0.14f),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = "Наступна: ${Formatters.formatKm(it)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = EmeraldOk,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                            if (record.notes.isNotBlank()) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = record.notes,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Row {
                            IconButton(onClick = onEdit) {
                                Icon(
                                    Icons.Rounded.Edit,
                                    contentDescription = "Редагувати запис",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            IconButton(onClick = onDelete) {
                                Icon(
                                    Icons.Rounded.Delete,
                                    contentDescription = "Видалити запис",
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        IconButton(onClick = onEdit) {
                            Icon(
                                Icons.Rounded.Edit,
                                contentDescription = "Редагувати запис",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        IconButton(onClick = onDelete) {
                            Icon(
                                Icons.Rounded.Delete,
                                contentDescription = "Видалити запис",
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

@Composable
private fun FuelTimelineCard(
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
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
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
                        color = MaterialTheme.colorScheme.onSurface,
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
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${Formatters.formatDecimal(record.liters, 1)} л × ${Formatters.formatDecimal(record.pricePerLiter, 2)} $currency • ${Formatters.formatKm(record.odometerKm)}",
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = Formatters.formatMoney(record.totalCost, currency),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = CatFuel
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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
                    Row {
                        IconButton(onClick = onEdit) {
                            Icon(
                                Icons.Rounded.Edit,
                                contentDescription = "Редагувати заправку",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        IconButton(onClick = onDelete) {
                            Icon(
                                Icons.Rounded.Delete,
                                contentDescription = "Видалити заправку",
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
