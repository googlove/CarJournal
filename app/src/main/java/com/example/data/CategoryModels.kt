package com.example.data

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CarCrash
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.ElectricBolt
import androidx.compose.material.icons.rounded.LocalCarWash
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.LocalParking
import androidx.compose.material.icons.rounded.OilBarrel
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.TireRepair
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.ui.theme.CatBattery
import com.example.ui.theme.CatBrakes
import com.example.ui.theme.CatCarWash
import com.example.ui.theme.CatCvtOil
import com.example.ui.theme.CatEngineOil
import com.example.ui.theme.CatFilters
import com.example.ui.theme.CatFuel
import com.example.ui.theme.CatInsurance
import com.example.ui.theme.CatOther
import com.example.ui.theme.CatParking
import com.example.ui.theme.CatSparkPlugs
import com.example.ui.theme.CatTires
import com.example.ui.theme.CatToService
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

enum class ExpenseCategory(
    val titleUk: String,
    val shortUk: String,
    val color: Color,
    val icon: ImageVector,
    val defaultIntervalKm: Int,
    val isMaintenanceHealthTracked: Boolean = false
) {
    ENGINE_OIL("Моторна олива", "Олива ДВЗ", CatEngineOil, Icons.Rounded.WaterDrop, 10_000, true),
    CVT_OIL("Олива в CVT", "CVT олива", CatCvtOil, Icons.Rounded.Settings, 40_000, true),
    TO_SERVICE("Планове ТО", "ТО", CatToService, Icons.Rounded.Build, 15_000, false),
    FILTERS("Фільтри", "Фільтри", CatFilters, Icons.Rounded.Air, 10_000, true),
    BRAKES("Гальма та колодки", "Гальма", CatBrakes, Icons.Rounded.CarCrash, 30_000, true),
    SPARK_PLUGS("Свічки запалювання", "Свічки", CatSparkPlugs, Icons.Rounded.ElectricBolt, 40_000, true),
    BATTERY("Акумулятор", "АКБ", CatBattery, Icons.Rounded.BatteryChargingFull, 60_000, true),
    TIRES("Шини та розвал", "Шини", CatTires, Icons.Rounded.TireRepair, 20_000, false),
    CAR_WASH("Автомийка", "Мийка", CatCarWash, Icons.Rounded.LocalCarWash, 0, false),
    INSURANCE("Страховка / Документи", "Страховка", CatInsurance, Icons.Rounded.Shield, 0, false),
    PARKING("Паркування / Дороги", "Паркування", CatParking, Icons.Rounded.LocalParking, 0, false),
    OTHER("Ремонт / Інше", "Інше", CatOther, Icons.Rounded.DirectionsCar, 0, false);

    companion object {
        fun fromName(name: String): ExpenseCategory =
            entries.firstOrNull { it.name == name } ?: OTHER
    }
}

enum class NoteCategory(
    val titleUk: String,
    val color: Color,
    val icon: ImageVector
) {
    ENGINE_OIL("Моторна олива", CatEngineOil, Icons.Rounded.WaterDrop),
    CVT_OIL("Олива CVT", CatCvtOil, Icons.Rounded.Settings),
    BRAKES("Колодки / Гальма", CatBrakes, Icons.Rounded.CarCrash),
    FILTERS("Фільтри", CatFilters, Icons.Rounded.Air),
    SPARK_PLUGS("Свічки", CatSparkPlugs, Icons.Rounded.ElectricBolt),
    BATTERY("Акумулятор", CatBattery, Icons.Rounded.BatteryChargingFull),
    SERVICE("ТО / Ремонт", CatToService, Icons.Rounded.Build),
    FUEL("Паливо", CatFuel, Icons.Rounded.LocalGasStation),
    GENERAL("Загальне", CatOther, Icons.Rounded.OilBarrel);

    companion object {
        fun fromName(name: String): NoteCategory =
            entries.firstOrNull { it.name == name } ?: GENERAL
    }
}

enum class StatsPeriod(val titleUk: String) {
    WEEK("Тиждень"),
    MONTH("Місяць"),
    YEAR("Рік"),
    ALL("Увесь час");

    fun startMillis(nowMillis: Long = System.currentTimeMillis()): Long {
        val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        return when (this) {
            WEEK -> {
                cal.add(Calendar.DAY_OF_YEAR, -7)
                cal.timeInMillis
            }
            MONTH -> {
                cal.add(Calendar.DAY_OF_YEAR, -30)
                cal.timeInMillis
            }
            YEAR -> {
                cal.add(Calendar.DAY_OF_YEAR, -365)
                cal.timeInMillis
            }
            ALL -> 0L
        }
    }
}

enum class FuelType(val titleUk: String) {
    PETROL_95("Бензин А-95"),
    PETROL_92("Бензин А-92"),
    PETROL_100("Бензин А-100"),
    DIESEL("Дизель"),
    LPG("Газ (LPG)"),
    HYBRID("Гібрид (Бензин)");

    companion object {
        fun fromName(name: String): FuelType =
            entries.firstOrNull { it.name == name } ?: PETROL_95
    }
}

object Formatters {
    private val ukLocale = Locale("uk", "UA")

    fun formatMoney(amount: Double, currency: String = "₴"): String {
        val nf = NumberFormat.getNumberInstance(ukLocale).apply {
            maximumFractionDigits = if (amount >= 1000) 0 else 2
            minimumFractionDigits = 0
        }
        return "${nf.format(amount)} $currency"
    }

    fun formatKm(km: Int): String {
        val nf = NumberFormat.getIntegerInstance(ukLocale)
        return "${nf.format(km)} км"
    }

    fun formatDecimal(value: Double, decimals: Int = 1): String {
        return String.format(Locale.US, "%.${decimals}f", value)
    }

    fun formatDate(millis: Long): String {
        if (millis <= 0L) return "—"
        return SimpleDateFormat("dd.MM.yyyy", ukLocale).format(Date(millis))
    }

    fun formatDateTime(millis: Long): String {
        if (millis <= 0L) return "—"
        return SimpleDateFormat("dd.MM.yyyy HH:mm", ukLocale).format(Date(millis))
    }

    fun formatShortDate(millis: Long): String {
        if (millis <= 0L) return "—"
        return SimpleDateFormat("dd MMM", ukLocale).format(Date(millis))
    }
}
