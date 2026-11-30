package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class DoseReminderReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context, intent: Intent) {
    val medId = intent.getStringExtra(EXTRA_MED_ID) ?: return
    val medName = intent.getStringExtra(EXTRA_MED_NAME) ?: "Medication"
    val dosage = intent.getStringExtra(EXTRA_DOSAGE) ?: ""
    val doseAmount = intent.getLongExtra(EXTRA_DOSE_AMOUNT, 1L)
    val unitLabel = intent.getStringExtra(EXTRA_UNIT_LABEL) ?: "dose"
    val slotTime = intent.getStringExtra(EXTRA_SLOT_TIME) ?: "08:00"
    val stockCount = intent.getLongExtra(EXTRA_STOCK_COUNT, 0L)
    val refillThreshold = intent.getLongExtra(EXTRA_REFILL_THRESHOLD, 7L)

    NotificationHelper.showDoseReminderNotification(
      context = context,
      medicationId = medId,
      medicationName = medName,
      dosage = dosage,
      doseAmount = doseAmount,
      unitLabel = unitLabel,
      slotTime = slotTime,
      stockCount = stockCount,
      refillThreshold = refillThreshold,
    )

    if (stockCount <= refillThreshold) {
      val estDays = if (doseAmount <= 0L) 0 else (stockCount / doseAmount).toInt()
      NotificationHelper.showLowStockRefillNotification(
        context = context,
        medicationId = medId,
        medicationName = medName,
        stockCount = stockCount,
        daysLeft = estDays,
        unitLabel = unitLabel,
      )
    }

    ReminderScheduler.scheduleNextDayForSlot(
      context = context,
      reminder = StoredReminder(
        medicationId = medId,
        medicationName = medName,
        dosage = dosage,
        doseAmount = doseAmount,
        unitLabel = unitLabel,
        slotTime = slotTime,
        stockCount = stockCount,
        refillThreshold = refillThreshold,
      ),
    )
  }

  companion object {
    const val EXTRA_MED_ID = "extra_med_id"
    const val EXTRA_MED_NAME = "extra_med_name"
    const val EXTRA_DOSAGE = "extra_dosage"
    const val EXTRA_DOSE_AMOUNT = "extra_dose_amount"
    const val EXTRA_UNIT_LABEL = "extra_unit_label"
    const val EXTRA_SLOT_TIME = "extra_slot_time"
    const val EXTRA_STOCK_COUNT = "extra_stock_count"
    const val EXTRA_REFILL_THRESHOLD = "extra_refill_threshold"
  }
}
