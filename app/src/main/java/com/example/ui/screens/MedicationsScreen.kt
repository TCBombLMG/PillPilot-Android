package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.Medication
import com.example.notifications.NotificationHelper
import com.example.ui.components.EmptyMedicationsCard
import com.example.ui.components.IosGroupedCard
import com.example.ui.components.LightModeToggleButton
import com.example.ui.components.LowStockBadge
import com.example.ui.components.MedicationAvatar
import com.example.ui.theme.IosBlue
import com.example.ui.theme.IosGreen
import com.example.ui.theme.IosOrange
import com.example.ui.theme.IosRed

@Composable
fun MedicationsScreen(
  medications: List<Medication>,
  searchQuery: String,
  isLightMode: Boolean,
  onToggleLightMode: () -> Unit,
  onSearchQueryChange: (String) -> Unit,
  onAddMedicationClick: () -> Unit,
  onEditMedicationClick: (Medication) -> Unit,
  onRefillClick: (Medication) -> Unit,
  onTestReminderClick: (Medication) -> Unit,
  modifier: Modifier = Modifier,
) {
  val filtered = remember(medications, searchQuery) {
    val q = searchQuery.trim().lowercase()
    if (q.isEmpty()) medications
    else medications.filter {
      it.name.lowercase().contains(q) || it.dosage.lowercase().contains(q)
    }
  }

  val lowCount = medications.count { it.needsRefill }

  Box(
    modifier = modifier.fillMaxSize(),
    contentAlignment = Alignment.TopCenter,
  ) {
    LazyColumn(
      modifier = Modifier
        .widthIn(max = 840.dp)
        .fillMaxSize(),
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column {
            Text(
              text = "${medications.size} tracked • $lowCount need refill",
              style = MaterialTheme.typography.labelLarge,
              color = if (lowCount > 0) IosOrange else MaterialTheme.colorScheme.primary,
            )
            Text(
              text = "Medications",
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
            FilledTonalIconButton(
              onClick = onAddMedicationClick,
              colors = IconButtonDefaults.filledTonalIconButtonColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.primary,
              ),
              modifier = Modifier
                .size(48.dp)
                .testTag("meds_add_button"),
            ) {
              Icon(Icons.Rounded.Add, contentDescription = "Add medication")
            }
          }
        }
      }

      if (medications.isNotEmpty()) {
        item {
          OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchQueryChange,
            placeholder = { Text("Search medications...") },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
              focusedContainerColor = MaterialTheme.colorScheme.surface,
              unfocusedContainerColor = MaterialTheme.colorScheme.surface,
              unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
            ),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("med_search_input"),
          )
        }
      }

      if (medications.isEmpty()) {
        item {
          EmptyMedicationsCard(onAddClick = onAddMedicationClick)
        }
      } else if (filtered.isEmpty()) {
        item {
          IosGroupedCard {
            Text(
              text = "No matches found",
              style = MaterialTheme.typography.titleMedium,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              text = "Try a different medication name or clear your search.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      } else {
        items(filtered, key = { it.id }) { med ->
          MedicationInventoryCard(
            medication = med,
            onEditClick = { onEditMedicationClick(med) },
            onRefillClick = { onRefillClick(med) },
            onTestReminderClick = { onTestReminderClick(med) },
          )
        }
      }

      item {
        Spacer(modifier = Modifier.height(12.dp))
      }
    }
  }
}

@Composable
private fun MedicationInventoryCard(
  medication: Medication,
  onEditClick: () -> Unit,
  onRefillClick: () -> Unit,
  onTestReminderClick: () -> Unit,
) {
  val stockColor = when {
    medication.isOutOfStock -> IosRed
    medication.needsRefill -> IosOrange
    else -> IosGreen
  }
  val referenceCapacity = (medication.refillThreshold * 3L).coerceAtLeast(30L)
  val progress = (medication.stockCount.toFloat() / referenceCapacity.toFloat()).coerceIn(0f, 1f)

  IosGroupedCard(onClick = onEditClick) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      MedicationAvatar(
        colorKey = medication.parsedColor,
        form = medication.parsedForm,
        size = 48.dp,
      )
      Spacer(modifier = Modifier.width(12.dp))
      Column(modifier = Modifier.weight(1f)) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Text(
            text = medication.name,
            style = MaterialTheme.typography.titleMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          if (!medication.active) {
            Surface(
              shape = RoundedCornerShape(50),
              color = MaterialTheme.colorScheme.surfaceVariant,
            ) {
              Text(
                text = "Paused",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
              )
            }
          }
        }
        val subtitleParts = buildList {
          if (medication.dosage.isNotBlank()) add(medication.dosage)
          add(medication.parsedForm.label)
          add("${medication.doseAmount} per dose")
        }
        Text(
          text = subtitleParts.joinToString(" • "),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      IconButton(
        onClick = onTestReminderClick,
        modifier = Modifier.size(48.dp),
      ) {
        Icon(
          imageVector = Icons.Rounded.NotificationsActive,
          contentDescription = "Test reminder for ${medication.name}",
          tint = IosBlue,
        )
      }

      IconButton(
        onClick = onEditClick,
        modifier = Modifier.size(48.dp),
      ) {
        Icon(
          imageVector = Icons.Rounded.Edit,
          contentDescription = "Edit ${medication.name}",
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }

    Spacer(modifier = Modifier.height(14.dp))

    // Stock Progress & Days Remaining
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = "${medication.stockCount} ${medication.parsedForm.unitLabel(medication.stockCount)} in stock",
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        color = stockColor,
      )
      if (medication.needsRefill) {
        LowStockBadge(medication = medication)
      } else {
        Text(
          text = "~${medication.estimatedDaysLeft} days left • Alert at ≤ ${medication.refillThreshold}",
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }

    Spacer(modifier = Modifier.height(8.dp))

    LinearProgressIndicator(
      progress = { progress },
      color = stockColor,
      trackColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
      modifier = Modifier
        .fillMaxWidth()
        .height(8.dp)
        .clip(RoundedCornerShape(50)),
    )

    Spacer(modifier = Modifier.height(12.dp))

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = "Daily: " + medication.reminderTimes.sorted().joinToString(", ") {
          NotificationHelper.formatTime12Hour(it)
        },
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.weight(1f),
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
      )
      Spacer(modifier = Modifier.width(8.dp))
      FilledTonalButton(
        onClick = onRefillClick,
        shape = RoundedCornerShape(50),
        colors = ButtonDefaults.filledTonalButtonColors(
          containerColor = if (medication.needsRefill) stockColor else MaterialTheme.colorScheme.primaryContainer,
          contentColor = if (medication.needsRefill) Color.White else MaterialTheme.colorScheme.primary,
        ),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
        modifier = Modifier.testTag("refill_button_${medication.id}"),
      ) {
        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(4.dp))
        Text("Refill", style = MaterialTheme.typography.labelMedium)
      }
    }
  }
}
