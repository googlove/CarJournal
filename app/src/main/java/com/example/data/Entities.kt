package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "vehicle_profile")
data class VehicleEntity(
    @PrimaryKey val id: Int = 1,
    val name: String = "Мій автомобіль",
    val plateNumber: String = "",
    val year: Int = 2020,
    val vin: String = "",
    val engineSpec: String = "2.0L CVT",
    val fuelType: String = FuelType.PETROL_95.name,
    val tankCapacityLiters: Double = 55.0,
    val currentFuelLiters: Double = 42.0,
    val currentOdometerKm: Int = 0,
    val avgConsumptionPer100Km: Double = 8.5,
    val defaultFuelPricePerLiter: Double = 56.0,
    val engineOilSpec: String = "0W-20 / 5W-30",
    val cvtFluidSpec: String = "CVT Fluid FE / NS-3",
    val tireSize: String = "225/65 R17",
    val tirePressure: String = "2.3 бар",
    val batterySpec: String = "12V 60Ah",
    val insuranceExpiryMillis: Long = 0L,
    val techInspectionExpiryMillis: Long = 0L
)

@Entity(tableName = "service_records")
data class ServiceRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val category: String, // ExpenseCategory.name
    val title: String,
    val dateMillis: Long = System.currentTimeMillis(),
    val odometerKm: Int = 0,
    val partsCost: Double = 0.0,
    val laborCost: Double = 0.0,
    val totalCost: Double = partsCost + laborCost,
    val oilBrandOrSpec: String = "", // Used for Engine Oil viscosity / CVT fluid spec / parts brand
    val serviceStation: String = "",
    val notes: String = "",
    val nextDueKm: Int? = null,
    val nextDueDateMillis: Long? = null
)

@Entity(tableName = "fuel_records")
data class FuelRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val dateMillis: Long = System.currentTimeMillis(),
    val odometerKm: Int = 0,
    val liters: Double = 0.0,
    val pricePerLiter: Double = 0.0,
    val totalCost: Double = 0.0,
    val fuelType: String = FuelType.PETROL_95.name,
    val isFullTank: Boolean = true,
    val stationName: String = "",
    val calculatedConsumption: Double? = null, // L/100km
    val notes: String = ""
)

@Entity(tableName = "notes")
data class NoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val content: String,
    val category: String = NoteCategory.GENERAL.name,
    val odometerKm: Int? = null,
    val isPinned: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "reminders")
data class ReminderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val category: String = ExpenseCategory.ENGINE_OIL.name,
    val targetOdometerKm: Int? = null,
    val targetDateMillis: Long? = null,
    val isCompleted: Boolean = false,
    val isNotificationEnabled: Boolean = true,
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "trips")
data class TripRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val startTimeMillis: Long,
    val endTimeMillis: Long,
    val distanceKm: Double,
    val fuelUsedLiters: Double,
    val fuelCost: Double,
    val avgSpeedKmh: Double,
    val maxSpeedKmh: Double,
    val consumptionRateUsed: Double
)
