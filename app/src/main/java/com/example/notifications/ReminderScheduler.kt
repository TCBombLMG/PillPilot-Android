package com.example.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.example.model.Medication
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar

data class StoredReminder(
  val medicationId: String,
  val medicationName: String,
  val dosage: String,
  val doseAmount: Long,
  val unitLabel: String,
  val slotTime: String,
  val stockCount: Long,
  val refillThreshold: Long,
)

object ReminderScheduler {
  private const val PREFS_NAME = "dosetrack_reminders_prefs"
  private const val KEY_REMINDERS_JSON = "scheduled_reminders_json"

  fun syncAllReminders(context: Context, medications: List<Medication>) {
    val appContext = context.applicationContext
    val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    // Cancel previously scheduled alarms first so deleted/edited slots never linger
    loadStoredReminders(appContext).forEach { oldReminder ->
      val pending = buildAlarmPendingIntent(appContext, oldReminder, PendingIntent.FLAG_NO_CREATE)
      if (pending != null) {
        alarmManager.cancel(pending)
        pending.cancel()
      }
    }

    val newReminders = buildList {
      medications.filter { it.active }.forEach { med ->
        med.reminderTimes.forEach { slotTime ->
          add(
            StoredReminder(
              medicationId = med.id,
              medicationName = med.name,
              dosage = med.dosage,
              doseAmount = med.doseAmount,
              unitLabel = med.parsedForm.unitLabel(med.doseAmount),
              slotTime = slotTime,
              stockCount = med.stockCount,
              refillThreshold = med.refillThreshold,
            )
          )
        }
      }
    }

    saveStoredReminders(appContext, newReminders)
    newReminders.forEach { reminder ->
      scheduleNextOccurrence(appContext, alarmManager, reminder, forceTomorrow = false)
    }
  }

  fun rescheduleStoredReminders(context: Context) {
    val appContext = context.applicationContext
    val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    loadStoredReminders(appContext).forEach { reminder ->
      scheduleNextOccurrence(appContext, alarmManager, reminder, forceTomorrow = false)
    }
  }

  fun scheduleNextDayForSlot(context: Context, reminder: StoredReminder) {
    val appContext = context.applicationContext
    val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    scheduleNextOccurrence(appContext, alarmManager, reminder, forceTomorrow = true)
  }

  private fun scheduleNextOccurrence(
    context: Context,
    alarmManager: AlarmManager,
    reminder: StoredReminder,
    forceTomorrow: Boolean,
  ) {
    val parts = reminder.slotTime.split(":")
    val hour = parts.getOrNull(0)?.toIntOrNull() ?: return
    val minute = parts.getOrNull(1)?.toIntOrNull() ?: return

    val now = Calendar.getInstance()
    val target = Calendar.getInstance().apply {
      set(Calendar.HOUR_OF_DAY, hour)
      set(Calendar.MINUTE, minute)
      set(Calendar.SECOND, 0)
      set(Calendar.MILLISECOND, 0)
      if (forceTomorrow || !after(now)) {
        add(Calendar.DAY_OF_YEAR, 1)
      }
    }

    val pendingIntent = buildAlarmPendingIntent(context, reminder, PendingIntent.FLAG_UPDATE_CURRENT)
      ?: return

    alarmManager.setAndAllowWhileIdle(
      AlarmManager.RTC_WAKEUP,
      target.timeInMillis,
      pendingIntent,
    )
  }

  private fun buildAlarmPendingIntent(
    context: Context,
    reminder: StoredReminder,
    flags: Int,
  ): PendingIntent? {
    val intent = Intent(context, DoseReminderReceiver::class.java).apply {
      putExtra(DoseReminderReceiver.EXTRA_MED_ID, reminder.medicationId)
      putExtra(DoseReminderReceiver.EXTRA_MED_NAME, reminder.medicationName)
      putExtra(DoseReminderReceiver.EXTRA_DOSAGE, reminder.dosage)
      putExtra(DoseReminderReceiver.EXTRA_DOSE_AMOUNT, reminder.doseAmount)
      putExtra(DoseReminderReceiver.EXTRA_UNIT_LABEL, reminder.unitLabel)
      putExtra(DoseReminderReceiver.EXTRA_SLOT_TIME, reminder.slotTime)
      putExtra(DoseReminderReceiver.EXTRA_STOCK_COUNT, reminder.stockCount)
      putExtra(DoseReminderReceiver.EXTRA_REFILL_THRESHOLD, reminder.refillThreshold)
    }
    val requestCode = ("alarm_${reminder.medicationId}_${reminder.slotTime}").hashCode()
    return PendingIntent.getBroadcast(
      context,
      requestCode,
      intent,
      flags or PendingIntent.FLAG_IMMUTABLE,
    )
  }

  private fun saveStoredReminders(context: Context, reminders: List<StoredReminder>) {
    val array = JSONArray()
    reminders.forEach { item ->
      val obj = JSONObject().apply {
        put("medicationId", item.medicationId)
        put("medicationName", item.medicationName)
        put("dosage", item.dosage)
        put("doseAmount", item.doseAmount)
        put("unitLabel", item.unitLabel)
        put("slotTime", item.slotTime)
        put("stockCount", item.stockCount)
        put("refillThreshold", item.refillThreshold)
      }
      array.put(obj)
    }
    context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      .edit()
      .putString(KEY_REMINDERS_JSON, array.toString())
      .apply()
  }

  private fun loadStoredReminders(context: Context): List<StoredReminder> {
    val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      .getString(KEY_REMINDERS_JSON, null) ?: return emptyList()
    return try {
      val array = JSONArray(raw)
      buildList {
        for (i in 0 until array.length()) {
          val obj = array.getJSONObject(i)
          add(
            StoredReminder(
              medicationId = obj.optString("medicationId"),
              medicationName = obj.optString("medicationName"),
              dosage = obj.optString("dosage"),
              doseAmount = obj.optLong("doseAmount", 1L),
              unitLabel = obj.optString("unitLabel", "tablet"),
              slotTime = obj.optString("slotTime", "08:00"),
              stockCount = obj.optLong("stockCount", 0L),
              refillThreshold = obj.optLong("refillThreshold", 7L),
            )
          )
        }
      }
    } catch (_: Exception) {
      emptyList()
    }
  }
}
