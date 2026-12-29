package com.example.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface VehicleDao {
    @Query("SELECT * FROM vehicle_profile WHERE id = 1")
    fun observeVehicle(): Flow<VehicleEntity?>

    @Query("SELECT * FROM vehicle_profile WHERE id = 1")
    suspend fun getVehicleOnce(): VehicleEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertVehicle(vehicle: VehicleEntity)
}

@Dao
interface ServiceRecordDao {
    @Query("SELECT * FROM service_records ORDER BY dateMillis DESC, id DESC")
    fun observeAll(): Flow<List<ServiceRecordEntity>>

    @Query("SELECT * FROM service_records ORDER BY dateMillis DESC, id DESC")
    suspend fun getAllOnce(): List<ServiceRecordEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(record: ServiceRecordEntity): Long

    @Delete
    suspend fun delete(record: ServiceRecordEntity)

    @Query("DELETE FROM service_records WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface FuelRecordDao {
    @Query("SELECT * FROM fuel_records ORDER BY dateMillis DESC, id DESC")
    fun observeAll(): Flow<List<FuelRecordEntity>>

    @Query("SELECT * FROM fuel_records ORDER BY dateMillis DESC, id DESC")
    suspend fun getAllOnce(): List<FuelRecordEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(record: FuelRecordEntity): Long

    @Delete
    suspend fun delete(record: FuelRecordEntity)

    @Query("DELETE FROM fuel_records WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface NoteDao {
    @Query("SELECT * FROM notes ORDER BY isPinned DESC, updatedAt DESC, id DESC")
    fun observeAll(): Flow<List<NoteEntity>>

    @Query("SELECT * FROM notes ORDER BY isPinned DESC, updatedAt DESC, id DESC")
    suspend fun getAllOnce(): List<NoteEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(note: NoteEntity): Long

    @Update
    suspend fun update(note: NoteEntity)

    @Query("DELETE FROM notes WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface ReminderDao {
    @Query("SELECT * FROM reminders ORDER BY isCompleted ASC, targetDateMillis ASC, targetOdometerKm ASC")
    fun observeAll(): Flow<List<ReminderEntity>>

    @Query("SELECT * FROM reminders ORDER BY isCompleted ASC, targetDateMillis ASC, targetOdometerKm ASC")
    suspend fun getAllOnce(): List<ReminderEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(reminder: ReminderEntity): Long

    @Update
    suspend fun update(reminder: ReminderEntity)

    @Query("DELETE FROM reminders WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface TripDao {
    @Query("SELECT * FROM trips ORDER BY startTimeMillis DESC, id DESC")
    fun observeAll(): Flow<List<TripRecordEntity>>

    @Query("SELECT * FROM trips ORDER BY startTimeMillis DESC, id DESC")
    suspend fun getAllOnce(): List<TripRecordEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(trip: TripRecordEntity): Long

    @Query("DELETE FROM trips WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Database(
    entities = [
        VehicleEntity::class,
        ServiceRecordEntity::class,
        FuelRecordEntity::class,
        NoteEntity::class,
        ReminderEntity::class,
        TripRecordEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AutoLogDatabase : RoomDatabase() {
    abstract fun vehicleDao(): VehicleDao
    abstract fun serviceRecordDao(): ServiceRecordDao
    abstract fun fuelRecordDao(): FuelRecordDao
    abstract fun noteDao(): NoteDao
    abstract fun reminderDao(): ReminderDao
    abstract fun tripDao(): TripDao

    companion object {
        @Volatile
        private var INSTANCE: AutoLogDatabase? = null

        fun getInstance(context: Context): AutoLogDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AutoLogDatabase::class.java,
                    "avtozhurnal_offline.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
