package com.example.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R

object NotificationHelper {
  const val CHANNEL_DOSE_REMINDERS = "dose_reminders"
  const val CHANNEL_REFILL_ALERTS = "refill_alerts"

  fun ensureChannels(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

      val doseChannel = NotificationChannel(
        CHANNEL_DOSE_REMINDERS,
        context.getString(R.string.notification_channel_dose_name),
        NotificationManager.IMPORTANCE_HIGH,
      ).apply {
        description = context.getString(R.string.notification_channel_dose_desc)
      }

      val refillChannel = NotificationChannel(
        CHANNEL_REFILL_ALERTS,
        context.getString(R.string.notification_channel_refill_name),
        NotificationManager.IMPORTANCE_HIGH,
      ).apply {
        description = context.getString(R.string.notification_channel_refill_desc)
      }

      manager.createNotificationChannel(doseChannel)
      manager.createNotificationChannel(refillChannel)
    }
  }

  fun hasNotificationPermission(context: Context): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.POST_NOTIFICATIONS,
      ) == PackageManager.PERMISSION_GRANTED
    } else {
      true
    }
  }

  fun showDoseReminderNotification(
    context: Context,
    medicationId: String,
    medicationName: String,
    dosage: String,
    doseAmount: Long,
    unitLabel: String,
    slotTime: String,
    stockCount: Long,
    refillThreshold: Long,
  ) {
    ensureChannels(context)
    if (!hasNotificationPermission(context)) return

    val launchIntent = Intent(context, MainActivity::class.java).apply {
      flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
    }
    val contentPendingIntent = PendingIntent.getActivity(
      context,
      ("dose_${medicationId}_$slotTime").hashCode(),
      launchIntent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    val dosagePart = if (dosage.isNotBlank()) " ($dosage)" else ""
    val formattedTime = formatTime12Hour(slotTime)
    val baseBody = "Take $doseAmount $unitLabel • Scheduled for $formattedTime"
    val fullBody = if (stockCount <= refillThreshold) {
      "$baseBody. Running low: $stockCount $unitLabel left."
    } else {
      baseBody
    }

    val notification = NotificationCompat.Builder(context, CHANNEL_DOSE_REMINDERS)
      .setSmallIcon(R.drawable.ic_launcher_foreground)
      .setContentTitle("Time for $medicationName$dosagePart")
      .setContentText(fullBody)
      .setStyle(NotificationCompat.BigTextStyle().bigText(fullBody))
      .setPriority(NotificationCompat.PRIORITY_HIGH)
      .setAutoCancel(true)
      .setContentIntent(contentPendingIntent)
      .build()

    NotificationManagerCompat.from(context)
      .notify(("dose_${medicationId}_$slotTime").hashCode(), notification)
  }

  fun showLowStockRefillNotification(
    context: Context,
    medicationId: String,
    medicationName: String,
    stockCount: Long,
    daysLeft: Int,
    unitLabel: String,
  ) {
    ensureChannels(context)
    if (!hasNotificationPermission(context)) return

    val launchIntent = Intent(context, MainActivity::class.java).apply {
      flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
    }
    val contentPendingIntent = PendingIntent.getActivity(
      context,
      ("refill_$medicationId").hashCode(),
      launchIntent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    val title = if (stockCount <= 0L) {
      "Out of $medicationName — Order Refill"
    } else {
      "Refill Soon: $medicationName"
    }

    val body = if (stockCount <= 0L) {
      "You have 0 $unitLabel left. Order a refill and update your stock in DoseTrack."
    } else {
      "Only $stockCount $unitLabel left (~$daysLeft ${if (daysLeft == 1) "day" else "days"} of supply). Time to order more."
    }

    val notification = NotificationCompat.Builder(context, CHANNEL_REFILL_ALERTS)
      .setSmallIcon(R.drawable.ic_launcher_foreground)
      .setContentTitle(title)
      .setContentText(body)
      .setStyle(NotificationCompat.BigTextStyle().bigText(body))
      .setPriority(NotificationCompat.PRIORITY_HIGH)
      .setAutoCancel(true)
      .setContentIntent(contentPendingIntent)
      .build()

    NotificationManagerCompat.from(context)
      .notify(("refill_$medicationId").hashCode(), notification)
  }

  fun formatTime12Hour(slotTime: String): String {
    val parts = slotTime.split(":")
    val hour24 = parts.getOrNull(0)?.toIntOrNull() ?: 8
    val minute = parts.getOrNull(1)?.toIntOrNull() ?: 0
    val period = if (hour24 >= 12) "PM" else "AM"
    val hour12 = when {
      hour24 == 0 -> 12
      hour24 > 12 -> hour24 - 12
      else -> hour24
    }
    return String.format("%d:%02d %s", hour12, minute, period)
  }
}
