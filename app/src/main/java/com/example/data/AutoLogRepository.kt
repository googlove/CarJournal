package com.example.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlin.math.max
import kotlin.math.min

class AutoLogRepository(private val db: AutoLogDatabase) {

    val vehicleFlow: Flow<VehicleEntity> = db.vehicleDao().observeVehicle().map { it ?: VehicleEntity() }
    val serviceRecordsFlow: Flow<List<ServiceRecordEntity>> = db.serviceRecordDao().observeAll()
    val fuelRecordsFlow: Flow<List<FuelRecordEntity>> = db.fuelRecordDao().observeAll()
    val notesFlow: Flow<List<NoteEntity>> = db.noteDao().observeAll()
    val remindersFlow: Flow<List<ReminderEntity>> = db.reminderDao().observeAll()
    val tripsFlow: Flow<List<TripRecordEntity>> = db.tripDao().observeAll()

    suspend fun ensureVehicleExists(): VehicleEntity {
        val existing = db.vehicleDao().getVehicleOnce()
        if (existing != null) return existing
        val defaultVehicle = VehicleEntity()
        db.vehicleDao().upsertVehicle(defaultVehicle)
        return defaultVehicle
    }

    suspend fun saveVehicle(vehicle: VehicleEntity) {
        db.vehicleDao().upsertVehicle(vehicle.copy(id = 1))
    }

    suspend fun updateOdometer(newOdometerKm: Int) {
        val current = ensureVehicleExists()
        if (newOdometerKm >= 0) {
            db.vehicleDao().upsertVehicle(current.copy(currentOdometerKm = newOdometerKm))
        }
    }

    suspend fun saveServiceRecord(record: ServiceRecordEntity, autoCreateReminder: Boolean = false): Long {
        val computedTotal = record.partsCost + record.laborCost
        val normalized = record.copy(totalCost = if (computedTotal > 0.0) computedTotal else record.totalCost)
        val id = db.serviceRecordDao().upsert(normalized)

        // Advance vehicle odometer if this service odometer is higher
        val vehicle = ensureVehicleExists()
        if (normalized.odometerKm > vehicle.currentOdometerKm) {
            db.vehicleDao().upsertVehicle(vehicle.copy(currentOdometerKm = normalized.odometerKm))
        }

        // Optionally create a matching next-maintenance reminder
        if (autoCreateReminder && (normalized.nextDueKm != null || normalized.nextDueDateMillis != null)) {
            val cat = ExpenseCategory.fromName(normalized.category)
            db.reminderDao().upsert(
                ReminderEntity(
                    title = "Наступна: ${cat.titleUk}",
                    category = normalized.category,
                    targetOdometerKm = normalized.nextDueKm,
                    targetDateMillis = normalized.nextDueDateMillis,
                    notes = normalized.oilBrandOrSpec.ifBlank { normalized.title }
                )
            )
        }
        return id
    }

    suspend fun deleteServiceRecord(id: Long) {
        db.serviceRecordDao().deleteById(id)
    }

    suspend fun saveFuelRecord(record: FuelRecordEntity): Long {
        val existing = db.fuelRecordDao().getAllOnce()
        // Automatically calculate L/100km from previous fill-up with lower odometer
        val prevRecord = existing
            .filter { it.id != record.id && it.odometerKm > 0 && it.odometerKm < record.odometerKm }
            .maxByOrNull { it.odometerKm }

        val computedConsumption = if (prevRecord != null && record.liters > 0.0) {
            val deltaKm = record.odometerKm - prevRecord.odometerKm
            if (deltaKm >= 10) {
                (record.liters / deltaKm.toDouble()) * 100.0
            } else null
        } else record.calculatedConsumption

        val totalCost = if (record.totalCost > 0.0) record.totalCost else record.liters * record.pricePerLiter
        val normalized = record.copy(
            totalCost = totalCost,
            calculatedConsumption = computedConsumption
        )
        val id = db.fuelRecordDao().upsert(normalized)

        // Update vehicle odometer, fuel tank liters, default fuel price, and running avg consumption
        val vehicle = ensureVehicleExists()
        val updatedOdometer = max(vehicle.currentOdometerKm, normalized.odometerKm)
        val updatedFuelLiters = if (normalized.isFullTank) {
            vehicle.tankCapacityLiters
        } else {
            min(vehicle.tankCapacityLiters, vehicle.currentFuelLiters + normalized.liters)
        }
        val allAfter = db.fuelRecordDao().getAllOnce()
        val consumptions = allAfter.mapNotNull { it.calculatedConsumption }.filter { it in 2.0..40.0 }
        val avgConsumption = if (consumptions.isNotEmpty()) consumptions.average() else vehicle.avgConsumptionPer100Km
        val updatedPrice = if (normalized.pricePerLiter > 0.0) normalized.pricePerLiter else vehicle.defaultFuelPricePerLiter

        db.vehicleDao().upsertVehicle(
            vehicle.copy(
                currentOdometerKm = updatedOdometer,
                currentFuelLiters = updatedFuelLiters,
                avgConsumptionPer100Km = avgConsumption,
                defaultFuelPricePerLiter = updatedPrice
            )
        )
        return id
    }

    suspend fun deleteFuelRecord(id: Long) {
        db.fuelRecordDao().deleteById(id)
    }

    suspend fun saveNote(note: NoteEntity): Long {
        return db.noteDao().upsert(note.copy(updatedAt = System.currentTimeMillis()))
    }

    suspend fun togglePinNote(note: NoteEntity) {
        db.noteDao().update(note.copy(isPinned = !note.isPinned, updatedAt = System.currentTimeMillis()))
    }

    suspend fun deleteNote(id: Long) {
        db.noteDao().deleteById(id)
    }

    suspend fun saveReminder(reminder: ReminderEntity): Long {
        return db.reminderDao().upsert(reminder)
    }

    suspend fun toggleReminderCompleted(reminder: ReminderEntity) {
        db.reminderDao().update(reminder.copy(isCompleted = !reminder.isCompleted))
    }

    suspend fun deleteReminder(id: Long) {
        db.reminderDao().deleteById(id)
    }

    suspend fun saveTripAndApplyToVehicle(trip: TripRecordEntity): Long {
        val id = db.tripDao().insert(trip)
        val vehicle = ensureVehicleExists()
        val addedKm = trip.distanceKm.toInt()
        val remainingFuel = max(0.0, vehicle.currentFuelLiters - trip.fuelUsedLiters)
        db.vehicleDao().upsertVehicle(
            vehicle.copy(
                currentOdometerKm = vehicle.currentOdometerKm + addedKm,
                currentFuelLiters = remainingFuel
            )
        )
        return id
    }

    suspend fun deleteTrip(id: Long) {
        db.tripDao().deleteById(id)
    }

    suspend fun getSnapshotForExport(): ExportSnapshot {
        return ExportSnapshot(
            vehicle = ensureVehicleExists(),
            serviceRecords = db.serviceRecordDao().getAllOnce(),
            fuelRecords = db.fuelRecordDao().getAllOnce(),
            notes = db.noteDao().getAllOnce(),
            reminders = db.reminderDao().getAllOnce(),
            trips = db.tripDao().getAllOnce()
        )
    }
}

data class ExportSnapshot(
    val vehicle: VehicleEntity,
    val serviceRecords: List<ServiceRecordEntity>,
    val fuelRecords: List<FuelRecordEntity>,
    val notes: List<NoteEntity>,
    val reminders: List<ReminderEntity>,
    val trips: List<TripRecordEntity>
)
