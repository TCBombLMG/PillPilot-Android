package com.example.data

import android.content.Context
import com.example.data.local.DoseLogEntity
import com.example.data.local.DoseTrackDao
import com.example.data.local.DoseTrackDatabase
import com.example.data.local.MedicationEntity
import com.example.model.DoseLog
import com.example.model.DoseStatus
import com.example.model.MedColorKey
import com.example.model.Medication
import com.example.model.MedicationForm
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID

class MedicationRepository(private val dao: DoseTrackDao) {
  constructor(context: Context) : this(DoseTrackDatabase.getInstance(context).doseTrackDao())

  fun observeMedications(): Flow<List<Medication>> =
    dao.observeMedications().map { entities ->
      entities.map { it.toDomain() }
    }

  fun observeDoseLogs(): Flow<List<DoseLog>> =
    dao.observeDoseLogs().map { entities ->
      entities.map { it.toDomain() }
    }

  suspend fun saveMedication(
    existingId: String?,
    name: String,
    dosage: String,
    form: MedicationForm,
    stockCount: Long,
    refillThreshold: Long,
    doseAmount: Long,
    reminderTimes: List<String>,
    colorKey: MedColorKey,
    notes: String,
    active: Boolean,
  ): Result<Unit> {
    val cleanName = name.trim()
    val cleanDosage = dosage.trim()
    val cleanNotes = notes.trim()
    val cleanTimes = reminderTimes.distinct().sorted().take(6)

    if (cleanName.isEmpty() || cleanName.length > 80) {
      return Result.failure(IllegalArgumentException("Medication name must be 1 to 80 characters."))
    }
    if (cleanDosage.length > 40) {
      return Result.failure(IllegalArgumentException("Dosage label must be 40 characters or fewer."))
    }
    if (stockCount !in 0L..10000L) {
      return Result.failure(IllegalArgumentException("Stock amount must be between 0 and 10,000."))
    }
    if (refillThreshold !in 0L..1000L) {
      return Result.failure(IllegalArgumentException("Refill threshold must be between 0 and 1,000."))
    }
    if (doseAmount !in 1L..100L) {
      return Result.failure(IllegalArgumentException("Dose amount must be between 1 and 100."))
    }
    if (cleanTimes.isEmpty()) {
      return Result.failure(IllegalArgumentException("Please add at least one daily reminder time."))
    }
    if (cleanNotes.length > 250) {
      return Result.failure(IllegalArgumentException("Notes must be 250 characters or fewer."))
    }

    return try {
      val now = System.currentTimeMillis()
      val id = existingId?.takeIf { it.isNotBlank() } ?: UUID.randomUUID().toString()
      val existing = if (!existingId.isNullOrBlank()) dao.getMedicationById(existingId) else null
      val entity = MedicationEntity(
        id = id,
        name = cleanName,
        dosage = cleanDosage,
        form = form.name,
        stockCount = stockCount,
        refillThreshold = refillThreshold,
        doseAmount = doseAmount,
        reminderTimesCsv = cleanTimes.joinToString(","),
        colorKey = colorKey.name,
        notes = cleanNotes,
        active = active,
        createdAtMillis = existing?.createdAtMillis ?: now,
        updatedAtMillis = now,
      )
      dao.upsertMedication(entity)
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Result.failure(e)
    }
  }

  suspend fun refillStock(
    medication: Medication,
    addAmount: Long,
  ): Result<Long> {
    if (addAmount !in 1L..5000L) {
      return Result.failure(IllegalArgumentException("Refill amount must be between 1 and 5,000."))
    }
    val newStock = (medication.stockCount + addAmount).coerceIn(0L, 10000L)
    return try {
      dao.updateMedicationStock(
        id = medication.id,
        stockCount = newStock,
        updatedAtMillis = System.currentTimeMillis(),
      )
      Result.success(newStock)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Result.failure(e)
    }
  }

  suspend fun deleteMedication(medicationId: String): Result<Unit> {
    return try {
      dao.deleteMedicationWithLogs(medicationId)
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Result.failure(e)
    }
  }

  suspend fun clearAllLocalData(): Result<Unit> {
    return try {
      dao.clearAllData()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Result.failure(e)
    }
  }

  suspend fun setDoseOutcome(
    medication: Medication,
    dateKey: String,
    slotTime: String,
    existingLog: DoseLog?,
    targetStatus: DoseStatus?,
  ): Result<Long> {
    val logId = buildDoseLogId(dateKey, medication.id, slotTime)
    return try {
      val now = System.currentTimeMillis()
      val wasTaken = existingLog?.parsedStatus == DoseStatus.TAKEN
      val willBeTaken = targetStatus == DoseStatus.TAKEN
      val stockDelta = when {
        !wasTaken && willBeTaken -> -medication.doseAmount
        wasTaken && !willBeTaken -> medication.doseAmount
        else -> 0L
      }
      val newStock = if (stockDelta != 0L) {
        (medication.stockCount + stockDelta).coerceIn(0L, 10000L)
      } else {
        null
      }

      val logEntity = if (targetStatus != null) {
        DoseLogEntity(
          id = logId,
          medicationId = medication.id,
          medicationName = medication.name.take(80),
          dosage = medication.dosage.take(40),
          dateKey = dateKey,
          slotTime = slotTime,
          doseAmount = medication.doseAmount.coerceIn(1L, 100L),
          status = targetStatus.name,
          createdAtMillis = existingLog?.createdAtMillis ?: now,
          updatedAtMillis = now,
        )
      } else {
        null
      }

      dao.applyDoseOutcome(
        logToUpsert = logEntity,
        logIdToDelete = if (targetStatus == null && existingLog != null) logId else null,
        medicationId = medication.id,
        newStockCount = newStock,
        nowMillis = now,
      )
      Result.success(newStock ?: medication.stockCount)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Result.failure(e)
    }
  }

  companion object {
    fun buildDoseLogId(dateKey: String, medicationId: String, slotTime: String): String {
      val cleanTime = slotTime.replace(":", "")
      return "${dateKey}_${medicationId}_$cleanTime"
    }

    private fun MedicationEntity.toDomain(): Medication =
      Medication(
        id = id,
        name = name,
        dosage = dosage,
        form = form,
        stockCount = stockCount,
        refillThreshold = refillThreshold,
        doseAmount = doseAmount,
        reminderTimes = reminderTimesCsv
          .split(",")
          .map { it.trim() }
          .filter { it.isNotEmpty() }
          .ifEmpty { listOf("08:00") },
        colorKey = colorKey,
        notes = notes,
        active = active,
        createdAtMillis = createdAtMillis,
        updatedAtMillis = updatedAtMillis,
      )

    private fun DoseLogEntity.toDomain(): DoseLog =
      DoseLog(
        id = id,
        medicationId = medicationId,
        medicationName = medicationName,
        dosage = dosage,
        dateKey = dateKey,
        slotTime = slotTime,
        doseAmount = doseAmount,
        status = status,
        createdAtMillis = createdAtMillis,
        updatedAtMillis = updatedAtMillis,
      )
  }
}
