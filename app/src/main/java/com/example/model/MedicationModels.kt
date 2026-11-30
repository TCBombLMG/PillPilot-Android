package com.example.model

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.IosBlue
import com.example.ui.theme.IosGreen
import com.example.ui.theme.IosIndigo
import com.example.ui.theme.IosOrange
import com.example.ui.theme.IosPink
import com.example.ui.theme.IosTeal

enum class MedicationForm(val label: String, val unitSingular: String, val unitPlural: String) {
  TABLET("Tablet", "tablet", "tablets"),
  CAPSULE("Capsule", "capsule", "capsules"),
  LIQUID("Liquid", "mL", "mL"),
  INHALER("Inhaler", "puff", "puffs"),
  DROPS("Drops", "drop", "drops"),
  INJECTION("Injection", "dose", "doses");

  fun unitLabel(count: Long): String = if (count == 1L) unitSingular else unitPlural

  companion object {
    fun fromString(raw: String): MedicationForm =
      entries.firstOrNull { it.name == raw } ?: TABLET
  }
}

enum class MedColorKey(val label: String, val color: Color) {
  BLUE("Blue", IosBlue),
  GREEN("Green", IosGreen),
  ORANGE("Orange", IosOrange),
  INDIGO("Indigo", IosIndigo),
  TEAL("Teal", IosTeal),
  PINK("Pink", IosPink);

  companion object {
    fun fromString(raw: String): MedColorKey =
      entries.firstOrNull { it.name == raw } ?: BLUE
  }
}

enum class DoseStatus {
  TAKEN,
  SKIPPED;

  companion object {
    fun fromString(raw: String): DoseStatus? =
      entries.firstOrNull { it.name == raw }
  }
}

enum class TimeOfDayPeriod(val label: String) {
  MORNING("Morning"),
  AFTERNOON("Afternoon"),
  EVENING("Evening");

  companion object {
    fun fromSlotTime(slotTime: String): TimeOfDayPeriod {
      val hour = slotTime.substringBefore(":").toIntOrNull() ?: 8
      return when (hour) {
        in 5..11 -> MORNING
        in 12..16 -> AFTERNOON
        else -> EVENING
      }
    }
  }
}

data class Medication(
  val id: String = "",
  val name: String = "",
  val dosage: String = "",
  val form: String = MedicationForm.TABLET.name,
  val stockCount: Long = 0L,
  val refillThreshold: Long = 7L,
  val doseAmount: Long = 1L,
  val reminderTimes: List<String> = listOf("08:00"),
  val colorKey: String = MedColorKey.BLUE.name,
  val notes: String = "",
  val active: Boolean = true,
  val createdAtMillis: Long = 0L,
  val updatedAtMillis: Long = 0L,
) {
  val parsedForm: MedicationForm
    get() = MedicationForm.fromString(form)

  val parsedColor: MedColorKey
    get() = MedColorKey.fromString(colorKey)

  val dailyUnitsNeeded: Long
    get() = doseAmount.coerceAtLeast(1L) * reminderTimes.size.coerceAtLeast(1)

  val estimatedDaysLeft: Int
    get() = if (dailyUnitsNeeded <= 0L) 0 else (stockCount.coerceAtLeast(0L) / dailyUnitsNeeded).toInt()

  val needsRefill: Boolean
    get() = active && stockCount <= refillThreshold

  val isOutOfStock: Boolean
    get() = active && stockCount <= 0L
}

data class DoseLog(
  val id: String = "",
  val medicationId: String = "",
  val medicationName: String = "",
  val dosage: String = "",
  val dateKey: String = "",
  val slotTime: String = "",
  val doseAmount: Long = 1L,
  val status: String = DoseStatus.TAKEN.name,
  val createdAtMillis: Long = 0L,
  val updatedAtMillis: Long = 0L,
) {
  val parsedStatus: DoseStatus?
    get() = DoseStatus.fromString(status)
}

data class ScheduledDoseItem(
  val medication: Medication,
  val slotTime: String,
  val period: TimeOfDayPeriod,
  val log: DoseLog?,
) {
  val status: DoseStatus?
    get() = log?.parsedStatus

  val isTaken: Boolean
    get() = status == DoseStatus.TAKEN

  val isSkipped: Boolean
    get() = status == DoseStatus.SKIPPED
}

data class DailySummary(
  val dateKey: String,
  val totalScheduled: Int,
  val takenCount: Int,
  val skippedCount: Int,
  val pendingCount: Int,
  val periodStats: Map<TimeOfDayPeriod, Pair<Int, Int>>,
) {
  val adherenceRatio: Float
    get() = if (totalScheduled == 0) 0f else takenCount.toFloat() / totalScheduled.toFloat()

  val adherencePercent: Int
    get() = (adherenceRatio * 100f).toInt()
}
