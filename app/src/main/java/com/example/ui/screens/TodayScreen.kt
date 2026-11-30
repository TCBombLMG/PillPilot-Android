package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.DailySummary
import com.example.model.DoseStatus
import com.example.model.Medication
import com.example.model.ScheduledDoseItem
import com.example.model.TimeOfDayPeriod
import com.example.notifications.NotificationHelper
import com.example.ui.components.AdherenceRing
import com.example.ui.components.EmptyMedicationsCard
import com.example.ui.components.IosGroupedCard
import com.example.ui.components.LightModeToggleButton
import com.example.ui.components.LowStockAlertBanner
import com.example.ui.components.LowStockBadge
import com.example.ui.components.MedicationAvatar
import com.example.ui.components.NotificationPermissionBanner
import com.example.ui.theme.IosBlue
import com.example.ui.theme.IosGreen
import com.example.ui.theme.IosOrange
import com.example.viewmodel.DoseTrackViewModel

@Composable
fun TodayScreen(
  selectedDateKey: String,
  dateKeys: List<String>,
  dailySummary: DailySummary,
  scheduledDoses: List<ScheduledDoseItem>,
  lowStockMedications: List<Medication>,
  hasMedications: Boolean,
  hasNotificationPermission: Boolean,
  isLightMode: Boolean,
  onToggleLightMode: () -> Unit,
  onSelectDate: (String) -> Unit,
  onSetDoseOutcome: (ScheduledDoseItem, DoseStatus?) -> Unit,
  onAddMedicationClick: () -> Unit,
  onRefillClick: (Medication) -> Unit,
  onRequestNotificationPermission: () -> Unit,
  onSendTestNotification: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val groupedDoses = remember(scheduledDoses) {
    TimeOfDayPeriod.entries.mapNotNull { period ->
      val items = scheduledDoses.filter { it.period == period }
      if (items.isEmpty()) null else period to items
    }
  }

  Box(
    modifier = modifier.fillMaxSize(),
    contentAlignment = Alignment.TopCenter,
  ) {
    LazyColumn(
      modifier = Modifier
        .widthIn(max = 840.dp)
        .fillMaxSize(),
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      // iOS Large Title Header
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = DoseTrackViewModel.formatFullDate(selectedDateKey),
              style = MaterialTheme.typography.labelLarge,
              color = MaterialTheme.colorScheme.primary,
            )
            Text(
              text = "Today's Schedule",
              style = MaterialTheme.typography.displaySmall,
              color = MaterialTheme.colorScheme.onBackground,
            )
          }

          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            LightModeToggleButton(
              isLightMode = isLightMode,
              onToggle = onToggleLightMode,
            )

            IconButton(
              onClick = onSendTestNotification,
              modifier = Modifier
                .size(48.dp)
                .testTag("today_test_notification_button"),
            ) {
              Icon(
                imageVector = Icons.Rounded.NotificationsActive,
                contentDescription = "Send test reminder",
                tint = MaterialTheme.colorScheme.primary,
              )
            }

            FilledTonalIconButton(
              onClick = onAddMedicationClick,
              colors = IconButtonDefaults.filledTonalIconButtonColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.primary,
              ),
              modifier = Modifier
                .size(48.dp)
                .testTag("today_add_med_button"),
            ) {
              Icon(Icons.Rounded.Add, contentDescription = "Add medication")
            }
          }
        }
      }

      // 7-Day Date Selector Strip
      item {
        val todayKey = DoseTrackViewModel.todayDateKey()
        LazyRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          items(dateKeys.takeLast(7)) { dateKey ->
            val (dayName, dayNum) = DoseTrackViewModel.formatDateChip(dateKey)
            val isSelected = dateKey == selectedDateKey
            val isToday = dateKey == todayKey
            Surface(
              onClick = { onSelectDate(dateKey) },
              shape = RoundedCornerShape(16.dp),
              color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
              border = if (isSelected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
              modifier = Modifier
                .width(52.dp)
                .minimumInteractiveComponentSize()
                .testTag("date_chip_$dateKey"),
            ) {
              Column(
                modifier = Modifier.padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
              ) {
                Text(
                  text = if (isToday) "Today" else dayName,
                  style = MaterialTheme.typography.labelSmall,
                  color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                  text = dayNum,
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                  color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface,
                )
              }
            }
          }
        }
      }

      if (!hasNotificationPermission) {
        item {
          NotificationPermissionBanner(onEnableClick = onRequestNotificationPermission)
        }
      }

      if (lowStockMedications.isNotEmpty()) {
        item {
          LowStockAlertBanner(
            lowStockMedications = lowStockMedications,
            onRefillClick = onRefillClick,
          )
        }
      }

      if (!hasMedications) {
        item {
          EmptyMedicationsCard(onAddClick = onAddMedicationClick)
        }
      } else {
        // Daily Summary Hero Card
        item {
          DailySummaryHeroCard(
            summary = dailySummary,
            nextPendingDose = scheduledDoses.firstOrNull { it.status == null },
          )
        }

        if (groupedDoses.isEmpty()) {
          item {
            IosGroupedCard {
              Text(
                text = "No active doses scheduled",
                style = MaterialTheme.typography.titleMedium,
              )
              Spacer(modifier = Modifier.height(4.dp))
              Text(
                text = "Enable a medication schedule in the Medications tab to see daily doses here.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        } else {
          groupedDoses.forEach { (period, itemsInPeriod) ->
            item(key = "header_${period.name}") {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(top = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = period.label,
                  style = MaterialTheme.typography.titleMedium,
                  color = MaterialTheme.colorScheme.onBackground,
                )
                val takenInPeriod = itemsInPeriod.count { it.isTaken }
                Text(
                  text = "$takenInPeriod/${itemsInPeriod.size} taken",
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }

            item(key = "group_${period.name}") {
              IosGroupedCard(contentPadding = PaddingValues(vertical = 4.dp)) {
                itemsInPeriod.forEachIndexed { idx, doseItem ->
                  ScheduledDoseRow(
                    item = doseItem,
                    onToggleTaken = {
                      val next = if (doseItem.isTaken) null else DoseStatus.TAKEN
                      onSetDoseOutcome(doseItem, next)
                    },
                    onToggleSkipped = {
                      val next = if (doseItem.isSkipped) null else DoseStatus.SKIPPED
                      onSetDoseOutcome(doseItem, next)
                    },
                    onRefillClick = { onRefillClick(doseItem.medication) },
                  )
                  if (idx < itemsInPeriod.lastIndex) {
                    Box(
                      modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 72.dp, end = 16.dp)
                        .height(1.dp)
                        .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                    )
                  }
                }
              }
            }
          }
        }
      }

      item {
        Spacer(modifier = Modifier.height(12.dp))
      }
    }
  }
}

@Composable
private fun DailySummaryHeroCard(
  summary: DailySummary,
  nextPendingDose: ScheduledDoseItem?,
) {
  IosGroupedCard {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      AdherenceRing(
        progress = summary.adherenceRatio,
        centerPrimaryText = "${summary.adherencePercent}%",
        centerSecondaryText = "${summary.takenCount}/${summary.totalScheduled}",
        accentColor = when {
          summary.totalScheduled == 0 -> IosBlue
          summary.adherencePercent >= 80 -> IosGreen
          summary.adherencePercent >= 40 -> IosBlue
          else -> IosOrange
        },
      )

      Spacer(modifier = Modifier.width(18.dp))

      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          text = "Daily Summary",
          style = MaterialTheme.typography.titleLarge,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
          StatMiniPill(label = "Taken", count = summary.takenCount, color = IosGreen)
          StatMiniPill(label = "Left", count = summary.pendingCount, color = IosBlue)
          if (summary.skippedCount > 0) {
            StatMiniPill(label = "Skipped", count = summary.skippedCount, color = IosOrange)
          }
        }
        if (nextPendingDose != null) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = Icons.Rounded.Schedule,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(15.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
              text = "Next: ${nextPendingDose.medication.name} at ${NotificationHelper.formatTime12Hour(nextPendingDose.slotTime)}",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        } else if (summary.totalScheduled > 0 && summary.pendingCount == 0) {
          Text(
            text = "All doses completed for this day",
            style = MaterialTheme.typography.bodySmall,
            color = IosGreen,
            fontWeight = FontWeight.SemiBold,
          )
        }
      }
    }
  }
}

@Composable
private fun StatMiniPill(label: String, count: Int, color: Color) {
  Column {
    Text(
      text = count.toString(),
      style = MaterialTheme.typography.titleMedium,
      fontWeight = FontWeight.Bold,
      color = color,
    )
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
  }
}

@Composable
private fun ScheduledDoseRow(
  item: ScheduledDoseItem,
  onToggleTaken: () -> Unit,
  onToggleSkipped: () -> Unit,
  onRefillClick: () -> Unit,
) {
  val med = item.medication
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clickable(onClick = onToggleTaken)
      .padding(horizontal = 14.dp, vertical = 12.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    MedicationAvatar(
      colorKey = med.parsedColor,
      form = med.parsedForm,
    )

    Spacer(modifier = Modifier.width(12.dp))

    Column(modifier = Modifier.weight(1f)) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Text(
          text = med.name,
          style = MaterialTheme.typography.titleMedium,
          color = if (item.isSkipped) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
          textDecoration = if (item.isSkipped) TextDecoration.LineThrough else TextDecoration.None,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        if (med.dosage.isNotBlank()) {
          Text(
            text = med.dosage,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      Spacer(modifier = Modifier.height(2.dp))

      Text(
        text = "${NotificationHelper.formatTime12Hour(item.slotTime)} • Take ${med.doseAmount} ${med.parsedForm.unitLabel(med.doseAmount)}",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )

      if (med.needsRefill) {
        Spacer(modifier = Modifier.height(6.dp))
        LowStockBadge(
          medication = med,
          modifier = Modifier.clickable(onClick = onRefillClick),
        )
      }
    }

    Spacer(modifier = Modifier.width(6.dp))

    // Skip button
    IconButton(
      onClick = onToggleSkipped,
      modifier = Modifier
        .size(48.dp)
        .testTag("skip_dose_${med.id}_${item.slotTime}"),
    ) {
      Box(
        modifier = Modifier
          .size(30.dp)
          .clip(CircleShape)
          .background(
            if (item.isSkipped) IosOrange.copy(alpha = 0.18f)
            else MaterialTheme.colorScheme.surfaceVariant
          ),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.Rounded.Close,
          contentDescription = if (item.isSkipped) "Undo skip" else "Skip dose",
          tint = if (item.isSkipped) IosOrange else MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.size(16.dp),
        )
      }
    }

    // Taken check circle
    IconButton(
      onClick = onToggleTaken,
      modifier = Modifier
        .size(48.dp)
        .testTag("take_dose_${med.id}_${item.slotTime}"),
    ) {
      Box(
        modifier = Modifier
          .size(34.dp)
          .clip(CircleShape)
          .background(if (item.isTaken) IosGreen else Color.Transparent)
          .then(
            if (!item.isTaken) {
              Modifier.background(MaterialTheme.colorScheme.primaryContainer)
            } else {
              Modifier
            }
          ),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.Rounded.Check,
          contentDescription = if (item.isTaken) "Undo taken" else "Mark taken",
          tint = if (item.isTaken) Color.White else MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(20.dp),
        )
      }
    }
  }
}
