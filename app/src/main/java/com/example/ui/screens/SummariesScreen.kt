package com.example.ui.screens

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.RemoveCircleOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.DailySummary
import com.example.model.DoseLog
import com.example.model.DoseStatus
import com.example.model.Medication
import com.example.model.TimeOfDayPeriod
import com.example.notifications.NotificationHelper
import com.example.ui.components.EmptyMedicationsCard
import com.example.ui.components.IosGroupedCard
import com.example.ui.components.LightModeToggleButton
import com.example.ui.theme.IosBlue
import com.example.ui.theme.IosGreen
import com.example.ui.theme.IosOrange
import com.example.ui.theme.IosRed
import com.example.viewmodel.DoseTrackViewModel

@Composable
fun SummariesScreen(
  medications: List<Medication>,
  doseLogs: List<DoseLog>,
  selectedDateKey: String,
  isLightMode: Boolean,
  onToggleLightMode: () -> Unit,
  onSelectDate: (String) -> Unit,
  onAddMedicationClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val last7Keys = remember { DoseTrackViewModel.recentDateKeys(7) }
  val weeklySummaries = remember(medications, doseLogs, last7Keys) {
    last7Keys.map { key -> DoseTrackViewModel.buildDailySummary(medications, doseLogs, key) }
  }
  val selectedSummary = remember(medications, doseLogs, selectedDateKey) {
    DoseTrackViewModel.buildDailySummary(medications, doseLogs, selectedDateKey)
  }
  val selectedDayDoses = remember(medications, doseLogs, selectedDateKey) {
    DoseTrackViewModel.buildScheduleForDate(medications, doseLogs, selectedDateKey)
  }

  val totalWeekScheduled = weeklySummaries.sumOf { it.totalScheduled }
  val totalWeekTaken = weeklySummaries.sumOf { it.takenCount }
  val weeklyAdherence = if (totalWeekScheduled == 0) 0 else ((totalWeekTaken * 100f) / totalWeekScheduled).toInt()
  val streakDays = remember(weeklySummaries) {
    weeklySummaries.reversed().takeWhile { it.totalScheduled > 0 && it.takenCount == it.totalScheduled }.count()
  }
  val refillForecast = remember(medications) {
    medications.filter { it.active }.sortedBy { it.estimatedDaysLeft }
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
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "Weekly & Daily Reports",
              style = MaterialTheme.typography.labelLarge,
              color = MaterialTheme.colorScheme.primary,
            )
            Text(
              text = "Daily Summaries",
              style = MaterialTheme.typography.displaySmall,
              color = MaterialTheme.colorScheme.onBackground,
            )
          }
          LightModeToggleButton(
            isLightMode = isLightMode,
            onToggle = onToggleLightMode,
          )
        }
      }

      if (medications.isEmpty()) {
        item {
          EmptyMedicationsCard(onAddClick = onAddMedicationClick)
        }
      } else {
        // Weekly KPI Row
        item {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            IosGroupedCard(modifier = Modifier.weight(1f)) {
              Text(
                text = "7-Day Adherence",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Spacer(modifier = Modifier.height(6.dp))
              Text(
                text = "$weeklyAdherence%",
                style = MaterialTheme.typography.headlineMedium,
                color = IosGreen,
              )
              Text(
                text = "$totalWeekTaken of $totalWeekScheduled doses",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }

            IosGroupedCard(modifier = Modifier.weight(1f)) {
              Text(
                text = "Current Streak",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Spacer(modifier = Modifier.height(6.dp))
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                  imageVector = Icons.Rounded.LocalFireDepartment,
                  contentDescription = null,
                  tint = IosOrange,
                  modifier = Modifier.size(26.dp),
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                  text = "$streakDays ${if (streakDays == 1) "day" else "days"}",
                  style = MaterialTheme.typography.headlineMedium,
                  color = MaterialTheme.colorScheme.onSurface,
                )
              }
              Text(
                text = "100% daily completion",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }

        // Interactive 7-Day Adherence Bar Chart
        item {
          WeeklyBarChartCard(
            summaries = weeklySummaries,
            selectedDateKey = selectedDateKey,
            onSelectDate = onSelectDate,
          )
        }

        // Detailed Summary for Selected Day
        item {
          IosGroupedCard {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column {
                Text(
                  text = DoseTrackViewModel.formatFullDate(selectedDateKey),
                  style = MaterialTheme.typography.titleMedium,
                )
                Text(
                  text = "${selectedSummary.takenCount} taken • ${selectedSummary.skippedCount} skipped • ${selectedSummary.pendingCount} pending",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.primaryContainer,
              ) {
                Text(
                  text = "${selectedSummary.adherencePercent}%",
                  style = MaterialTheme.typography.labelLarge,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                )
              }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Period Breakdown Chips
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              TimeOfDayPeriod.entries.forEach { period ->
                val (taken, total) = selectedSummary.periodStats[period] ?: (0 to 0)
                Surface(
                  modifier = Modifier.weight(1f),
                  shape = RoundedCornerShape(12.dp),
                  color = MaterialTheme.colorScheme.surfaceVariant,
                ) {
                  Column(
                    modifier = Modifier.padding(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                  ) {
                    Text(
                      text = period.label,
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                      text = "$taken/$total",
                      style = MaterialTheme.typography.titleSmall,
                      fontWeight = FontWeight.Bold,
                    )
                  }
                }
              }
            }

            if (selectedDayDoses.isNotEmpty()) {
              Spacer(modifier = Modifier.height(14.dp))
              selectedDayDoses.forEachIndexed { idx, dose ->
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  val (icon, tint, label) = when (dose.status) {
                    DoseStatus.TAKEN -> Triple(Icons.Rounded.CheckCircle, IosGreen, "Taken")
                    DoseStatus.SKIPPED -> Triple(Icons.Rounded.RemoveCircleOutline, IosOrange, "Skipped")
                    null -> Triple(Icons.Rounded.RadioButtonUnchecked, MaterialTheme.colorScheme.onSurfaceVariant, "Pending")
                  }
                  Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = tint,
                    modifier = Modifier.size(20.dp),
                  )
                  Spacer(modifier = Modifier.width(10.dp))
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = dose.medication.name,
                      style = MaterialTheme.typography.bodyMedium,
                      fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                      text = "${NotificationHelper.formatTime12Hour(dose.slotTime)} • ${dose.medication.doseAmount} ${dose.medication.parsedForm.unitLabel(dose.medication.doseAmount)}",
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                  Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = tint,
                    fontWeight = FontWeight.SemiBold,
                  )
                }
                if (idx < selectedDayDoses.lastIndex) {
                  Box(
                    modifier = Modifier
                      .fillMaxWidth()
                      .height(1.dp)
                      .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                  )
                }
              }
            }
          }
        }

        // Refill Forecast
        if (refillForecast.isNotEmpty()) {
          item {
            Text(
              text = "Supply & Refill Forecast",
              style = MaterialTheme.typography.titleMedium,
            )
          }

          items(refillForecast, key = { "forecast_${it.id}" }) { med ->
            val urgentColor = when {
              med.isOutOfStock -> IosRed
              med.needsRefill -> IosOrange
              else -> IosGreen
            }
            IosGroupedCard {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(text = med.name, style = MaterialTheme.typography.titleSmall)
                  Text(
                    text = "${med.stockCount} ${med.parsedForm.unitLabel(med.stockCount)} remaining • ${med.dailyUnitsNeeded}/day",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                Surface(
                  shape = RoundedCornerShape(50),
                  color = urgentColor.copy(alpha = 0.14f),
                ) {
                  Text(
                    text = if (med.isOutOfStock) "Refill now" else "~${med.estimatedDaysLeft}d left",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = urgentColor,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                  )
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
private fun WeeklyBarChartCard(
  summaries: List<DailySummary>,
  selectedDateKey: String,
  onSelectDate: (String) -> Unit,
) {
  IosGroupedCard {
    Text(
      text = "Last 7 Days",
      style = MaterialTheme.typography.titleMedium,
    )
    Text(
      text = "Tap a day to view its full dose summary",
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Spacer(modifier = Modifier.height(16.dp))

    Row(
      modifier = Modifier
        .fillMaxWidth()
        .height(136.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.Bottom,
    ) {
      summaries.forEach { day ->
        val (dayName, _) = DoseTrackViewModel.formatDateChip(day.dateKey)
        val isSelected = day.dateKey == selectedDateKey
        val barColor = when {
          day.totalScheduled == 0 -> MaterialTheme.colorScheme.outlineVariant
          day.adherencePercent >= 80 -> IosGreen
          day.adherencePercent > 0 -> IosBlue
          else -> MaterialTheme.colorScheme.outlineVariant
        }
        val barFraction = if (day.totalScheduled == 0) 0.08f else day.adherenceRatio.coerceAtLeast(0.12f)

        Column(
          modifier = Modifier
            .weight(1f)
            .clip(RoundedCornerShape(10.dp))
            .clickable { onSelectDate(day.dateKey) }
            .padding(vertical = 4.dp)
            .testTag("summary_bar_${day.dateKey}"),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.Bottom,
        ) {
          Text(
            text = "${day.adherencePercent}%",
            style = MaterialTheme.typography.labelSmall,
            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
          )
          Spacer(modifier = Modifier.height(6.dp))
          Box(
            modifier = Modifier
              .width(22.dp)
              .height(74.dp)
              .clip(RoundedCornerShape(8.dp))
              .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.BottomCenter,
          ) {
            Box(
              modifier = Modifier
                .fillMaxWidth()
                .height((74f * barFraction).dp)
                .clip(RoundedCornerShape(8.dp))
                .background(barColor),
            )
          }
          Spacer(modifier = Modifier.height(6.dp))
          Box(
            modifier = Modifier
              .clip(CircleShape)
              .background(if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent)
              .padding(horizontal = 6.dp, vertical = 2.dp),
          ) {
            Text(
              text = dayName,
              style = MaterialTheme.typography.labelSmall,
              color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
              fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
            )
          }
        }
      }
    }
  }
}
