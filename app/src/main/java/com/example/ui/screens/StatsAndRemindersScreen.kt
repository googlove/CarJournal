package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddAlarm
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ExpenseCategory
import com.example.data.Formatters
import com.example.data.ReminderEntity
import com.example.data.StatsPeriod
import com.example.export.ReportExporter
import com.example.ui.components.CategoryIconBadge
import com.example.ui.components.DonutExpenseChart
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StackedTrendBarChart
import com.example.ui.theme.CatCvtOil
import com.example.ui.theme.CatEngineOil
import com.example.ui.theme.CatFuel
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.EmeraldOk
import com.example.ui.theme.GlassCard
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.WarmAmber
import com.example.viewmodel.AutoLogUiState

@Composable
fun StatsAndRemindersScreen(
    state: AutoLogUiState,
    onSelectPeriod: (StatsPeriod) -> Unit,
    onAddReminder: () -> Unit,
    onEditReminder: (ReminderEntity) -> Unit,
    onToggleReminderDone: (ReminderEntity) -> Unit,
    onDeleteReminder: (Long) -> Unit,
    onSendTestNotification: () -> Unit,
    onExportPdfToUri: (Uri) -> Unit,
    onExportCsvToUri: (Uri) -> Unit,
    onSharePdf: ((Intent) -> Unit) -> Unit,
    onShareCsv: ((Intent) -> Unit) -> Unit,
    contentPadding: PaddingValues
) {
    val context = LocalContext.current
    val currency = state.prefs.currency
    val stats = state.periodStats

    val savePdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri -> uri?.let(onExportPdfToUri) }

    val saveCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri -> uri?.let(onExportCsvToUri) }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) onSendTestNotification()
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("stats_list"),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = contentPadding.calculateTopPadding() + 8.dp,
            bottom = contentPadding.calculateBottomPadding() + 96.dp
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Period Switcher
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatsPeriod.entries.forEach { period ->
                    FilterChip(
                        selected = state.selectedPeriod == period,
                        onClick = { onSelectPeriod(period) },
                        label = { Text(period.titleUk, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("period_${period.name.lowercase()}")
                    )
                }
            }
        }

        // 2. Hero Total & Category Highlights
        item {
            GlassCard(modifier = Modifier.fillMaxWidth(), accentTint = MaterialTheme.colorScheme.primary) {
                Text(
                    text = "Усього витрачено (${state.selectedPeriod.titleUk.lowercase()})",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = Formatters.formatMoney(stats.totalSpent, currency),
                    style = MaterialTheme.typography.displaySmall.copy(
                        fontFamily = MonoFontFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BreakdownMiniTile("Бензин / Паливо", Formatters.formatMoney(stats.fuelSpent, currency), CatFuel, Modifier.weight(1f))
                    BreakdownMiniTile("Олива ДВЗ", Formatters.formatMoney(stats.engineOilSpent, currency), CatEngineOil, Modifier.weight(1f))
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BreakdownMiniTile("Олива CVT", Formatters.formatMoney(stats.cvtOilSpent, currency), CatCvtOil, Modifier.weight(1f))
                    BreakdownMiniTile("ТО / Запч / Мийка", Formatters.formatMoney(stats.maintenanceSpent + stats.washAndOtherSpent, currency), EmeraldOk, Modifier.weight(1f))
                }
                if (stats.partsSpent > 0.0 || stats.laborSpent > 0.0) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Запчастини: ${Formatters.formatMoney(stats.partsSpent, currency)}  •  Робота майстрів: ${Formatters.formatMoney(stats.laborSpent, currency)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // 3. Dedicated Fuel & Oil comparison table: Week / Month / Year
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Паливо та Олива: Тиждень / Місяць / Рік",
                    style = MaterialTheme.typography.titleMedium
                )
                Spacer(modifier = Modifier.height(10.dp))
                ComparisonHeaderRow()
                HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
                ComparisonDataRow(
                    period = "Тиждень",
                    fuel = Formatters.formatMoney(state.weekFuelSpent, currency),
                    oil = Formatters.formatMoney(state.weekOilSpent, currency),
                    total = Formatters.formatMoney(state.weekTotalSpent, currency)
                )
                ComparisonDataRow(
                    period = "Місяць",
                    fuel = Formatters.formatMoney(state.monthFuelSpent, currency),
                    oil = Formatters.formatMoney(state.monthOilSpent, currency),
                    total = Formatters.formatMoney(state.monthTotalSpent, currency)
                )
                ComparisonDataRow(
                    period = "Рік",
                    fuel = Formatters.formatMoney(state.yearFuelSpent, currency),
                    oil = Formatters.formatMoney(state.yearOilSpent, currency),
                    total = Formatters.formatMoney(state.yearTotalSpent, currency)
                )
            }
        }

        // 4. Donut Chart + Stacked Trend Chart
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text("Структура витрат за категоріями", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(14.dp))
                DonutExpenseChart(
                    items = stats.breakdown,
                    totalAmount = stats.totalSpent,
                    currency = currency
                )
            }
        }

        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text("Динаміка: Паливо vs Обслуговування", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(12.dp))
                StackedTrendBarChart(bars = stats.trendBars, currency = currency)
            }
        }

        // 5. PDF Report & Excel / CSV Export Card
        item {
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("export_reports_card"),
                accentTint = WarmAmber
            ) {
                Text("Експорт звітів (PDF та Excel / CSV)", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Повний звіт усіх витрат, заправок, замін оливи ДВЗ/CVT та нотаток. CSV відкривається у Microsoft Excel з коректною кирилицею.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { savePdfLauncher.launch(ReportExporter.defaultPdfFileName()) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("export_pdf_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Зберегти PDF")
                    }
                    IconButton(
                        onClick = {
                            onSharePdf { intent ->
                                context.startActivity(Intent.createChooser(intent, "Поділитися PDF звітом"))
                            }
                        },
                        modifier = Modifier.testTag("share_pdf_button")
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = "Поділитися PDF")
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilledTonalButton(
                        onClick = { saveCsvLauncher.launch(ReportExporter.defaultCsvFileName()) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("export_csv_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Rounded.TableChart, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Експорт Excel / CSV")
                    }
                    IconButton(
                        onClick = {
                            onShareCsv { intent ->
                                context.startActivity(Intent.createChooser(intent, "Поділитися Excel / CSV"))
                            }
                        },
                        modifier = Modifier.testTag("share_csv_button")
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = "Поділитися CSV")
                    }
                }
            }
        }

        // 6. Reminders & Push Notifications Section
        item {
            SectionHeader(
                title = "Нагадування та сповіщення",
                subtitle = "За пробігом (км) та датою з пуш-сповіщеннями"
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onAddReminder,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("add_reminder_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Rounded.AddAlarm, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Додати нагадування")
                }
                OutlinedButton(
                    onClick = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            onSendTestNotification()
                        }
                    },
                    modifier = Modifier.testTag("test_push_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Rounded.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Тест пуш")
                }
            }
        }

        if (state.reminders.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.NotificationsActive,
                    title = "Немає активних нагадувань",
                    description = "Встановіть нагадування про наступну заміну оливи, CVT, фільтрів, гальм або продовження автоцивілки.",
                    actionText = "Створити нагадування",
                    onAction = onAddReminder
                )
            }
        } else {
            items(state.reminders, key = { "rem_${it.id}" }) { rem ->
                ReminderCard(
                    reminder = rem,
                    currentOdometerKm = state.vehicle.currentOdometerKm,
                    onClick = { onEditReminder(rem) },
                    onToggleDone = { onToggleReminderDone(rem) },
                    onDelete = { onDeleteReminder(rem.id) }
                )
            }
        }
    }
}

@Composable
private fun BreakdownMiniTile(
    label: String,
    value: String,
    accent: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = accent.copy(alpha = 0.12f),
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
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
}

@Composable
private fun ComparisonHeaderRow() {
    Row(modifier = Modifier.fillMaxWidth()) {
        Text("Період", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
        Text("Бензин", style = MaterialTheme.typography.labelMedium, color = CatFuel, modifier = Modifier.weight(1f))
        Text("Олива", style = MaterialTheme.typography.labelMedium, color = CatEngineOil, modifier = Modifier.weight(1f))
        Text("Разом", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
    }
}

@Composable
private fun ComparisonDataRow(period: String, fuel: String, oil: String, total: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(period, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
        Text(fuel, style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily), modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(oil, style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily), modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(total, style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold), modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun ReminderCard(
    reminder: ReminderEntity,
    currentOdometerKm: Int,
    onClick: () -> Unit,
    onToggleDone: () -> Unit,
    onDelete: () -> Unit
) {
    val cat = ExpenseCategory.fromName(reminder.category)
    val now = System.currentTimeMillis()
    val kmDiff = reminder.targetOdometerKm?.let { it - currentOdometerKm }
    val daysDiff = reminder.targetDateMillis?.let { ((it - now) / (24L * 60 * 60 * 1000)).toInt() }
    val isUrgent = !reminder.isCompleted && (
        (kmDiff != null && currentOdometerKm > 0 && kmDiff <= 1000) ||
            (daysDiff != null && daysDiff <= 7)
        )

    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = 12.dp,
        accentTint = if (isUrgent) CoralAlert else null,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onToggleDone) {
                Icon(
                    imageVector = if (reminder.isCompleted) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                    contentDescription = if (reminder.isCompleted) "Позначити активним" else "Виконано",
                    tint = if (reminder.isCompleted) EmeraldOk else cat.color,
                    modifier = Modifier.size(24.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = reminder.title,
                    style = MaterialTheme.typography.titleSmall.copy(
                        textDecoration = if (reminder.isCompleted) TextDecoration.LineThrough else TextDecoration.None
                    ),
                    color = if (reminder.isCompleted) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
                )
                val meta = buildList {
                    reminder.targetOdometerKm?.let {
                        val remStr = if (currentOdometerKm > 0 && kmDiff != null) {
                            if (kmDiff <= 0) " (прострочено ${Formatters.formatKm(-kmDiff)})"
                            else " (ще ${Formatters.formatKm(kmDiff)})"
                        } else ""
                        add("${Formatters.formatKm(it)}$remStr")
                    }
                    reminder.targetDateMillis?.let {
                        add(Formatters.formatDate(it))
                    }
                }.joinToString(" • ")
                if (meta.isNotBlank()) {
                    Text(
                        text = meta,
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily),
                        color = if (isUrgent) CoralAlert else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (reminder.notes.isNotBlank()) {
                    Text(
                        text = reminder.notes,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            IconButton(onClick = onDelete) {
                Icon(
                    Icons.Rounded.Delete,
                    contentDescription = "Видалити нагадування",
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
