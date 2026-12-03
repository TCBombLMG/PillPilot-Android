package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "medications")
data class MedicationEntity(
  @PrimaryKey val id: String,
  val name: String,
  val dosage: String,
  val form: String,
  val stockCount: Long,
  val refillThreshold: Long,
  val doseAmount: Long,
  val reminderTimesCsv: String,
  val colorKey: String,
  val notes: String,
  val active: Boolean,
  val createdAtMillis: Long,
  val updatedAtMillis: Long,
)

@Entity(tableName = "dose_logs")
data class DoseLogEntity(
  @PrimaryKey val id: String,
  val medicationId: String,
  val medicationName: String,
  val dosage: String,
  val dateKey: String,
  val slotTime: String,
  val doseAmount: Long,
  val status: String,
  val createdAtMillis: Long,
  val updatedAtMillis: Long,
)

@Dao
interface DoseTrackDao {
  @Query("SELECT * FROM medications ORDER BY name COLLATE NOCASE ASC")
  fun observeMedications(): Flow<List<MedicationEntity>>

  @Query("SELECT * FROM medications WHERE id = :id LIMIT 1")
  suspend fun getMedicationById(id: String): MedicationEntity?

  @Query("SELECT * FROM dose_logs ORDER BY dateKey DESC, slotTime ASC")
  fun observeDoseLogs(): Flow<List<DoseLogEntity>>

  @Upsert
  suspend fun upsertMedication(entity: MedicationEntity)

  @Query("UPDATE medications SET stockCount = :stockCount, updatedAtMillis = :updatedAtMillis WHERE id = :id")
  suspend fun updateMedicationStock(id: String, stockCount: Long, updatedAtMillis: Long)

  @Query("DELETE FROM medications WHERE id = :id")
  suspend fun deleteMedicationById(id: String)

  @Query("DELETE FROM dose_logs WHERE medicationId = :medicationId")
  suspend fun deleteLogsForMedication(medicationId: String)

  @Upsert
  suspend fun upsertDoseLog(entity: DoseLogEntity)

  @Query("DELETE FROM dose_logs WHERE id = :id")
  suspend fun deleteDoseLogById(id: String)

  @Transaction
  suspend fun deleteMedicationWithLogs(medicationId: String) {
    deleteMedicationById(medicationId)
    deleteLogsForMedication(medicationId)
  }

  @Transaction
  suspend fun applyDoseOutcome(
    logToUpsert: DoseLogEntity?,
    logIdToDelete: String?,
    medicationId: String,
    newStockCount: Long?,
    nowMillis: Long,
  ) {
    if (logIdToDelete != null) {
      deleteDoseLogById(logIdToDelete)
    } else if (logToUpsert != null) {
      upsertDoseLog(logToUpsert)
    }
    if (newStockCount != null) {
      updateMedicationStock(medicationId, newStockCount, nowMillis)
    }
  }

  @Query("DELETE FROM medications")
  suspend fun deleteAllMedications()

  @Query("DELETE FROM dose_logs")
  suspend fun deleteAllDoseLogs()

  @Transaction
  suspend fun clearAllData() {
    deleteAllDoseLogs()
    deleteAllMedications()
  }
}

@Database(
  entities = [MedicationEntity::class, DoseLogEntity::class],
  version = 1,
  exportSchema = false,
)
abstract class DoseTrackDatabase : RoomDatabase() {
  abstract fun doseTrackDao(): DoseTrackDao

  companion object {
    @Volatile
    private var INSTANCE: DoseTrackDatabase? = null

    fun getInstance(context: Context): DoseTrackDatabase {
      return INSTANCE ?: synchronized(this) {
        INSTANCE ?: Room.databaseBuilder(
          context.applicationContext,
          DoseTrackDatabase::class.java,
          "dosetrack.db",
        ).build().also { INSTANCE = it }
      }
    }
  }
}
