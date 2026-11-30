package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Medication
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.InputChip
import androidx.compose.material3.InputChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.MedColorKey
import com.example.model.Medication
import com.example.model.MedicationForm
import com.example.notifications.NotificationHelper
import java.util.Locale

private enum class DailyFrequencyPreset(
  val label: String,
  val defaultTimes: List<String>,
) {
  ONCE("1x / day", listOf("08:00")),
  TWICE("2x / day", listOf("08:00", "20:00")),
  THREE("3x / day", listOf("08:00", "14:00", "20:00")),
  CUSTOM("Custom", emptyList()),
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun MedicationEntryForm(
  existing: Medication?,
  isSaving: Boolean,
  onCancel: () -> Unit,
  onSave: (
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
  ) -> Unit,
  onDelete: ((Medication) -> Unit)? = null,
  modifier: Modifier = Modifier,
) {
  var name by remember(existing) { mutableStateOf(existing?.name ?: "") }
  var dosage by remember(existing) { mutableStateOf(existing?.dosage ?: "") }
  var selectedForm by remember(existing) {
    mutableStateOf(existing?.parsedForm ?: MedicationForm.TABLET)
  }
  var stockText by remember(existing) {
    mutableStateOf((existing?.stockCount ?: 30L).toString())
  }
  var thresholdText by remember(existing) {
    mutableStateOf((existing?.refillThreshold ?: 7L).toString())
  }
  var doseAmountText by remember(existing) {
    mutableStateOf((existing?.doseAmount ?: 1L).toString())
  }
  var reminderTimes by remember(existing) {
    mutableStateOf(existing?.reminderTimes?.ifEmpty { listOf("08:00") } ?: listOf("08:00"))
  }
  var selectedColor by remember(existing) {
    mutableStateOf(existing?.parsedColor ?: MedColorKey.BLUE)
  }
  var notes by remember(existing) { mutableStateOf(existing?.notes ?: "") }
  var isActiveSchedule by remember(existing) { mutableStateOf(existing?.active ?: true) }
  var validationError by remember { mutableStateOf<String?>(null) }
  var editingTimeSlot by remember { mutableStateOf<String?>(null) }
  var showAddTimePicker by remember { mutableStateOf(false) }
  var showDeleteConfirm by remember { mutableStateOf(false) }

  val stockNum = stockText.toLongOrNull() ?: 0L
  val thresholdNum = thresholdText.toLongOrNull() ?: 0L
  val doseNum = (doseAmountText.toLongOrNull() ?: 1L).coerceAtLeast(1L)
  val dailyTotalUnits = doseNum * reminderTimes.size.coerceAtLeast(1)
  val estimatedDaysLeft = if (dailyTotalUnits <= 0L) 0 else (stockNum / dailyTotalUnits).toInt()

  var selectedPreset by remember(existing) {
    val sorted = existing?.reminderTimes?.sorted()
    val initial = when {
      existing == null -> DailyFrequencyPreset.ONCE
      existing.doseAmount != 1L -> DailyFrequencyPreset.CUSTOM
      sorted == DailyFrequencyPreset.ONCE.defaultTimes -> DailyFrequencyPreset.ONCE
      sorted == DailyFrequencyPreset.TWICE.defaultTimes -> DailyFrequencyPreset.TWICE
      sorted == DailyFrequencyPreset.THREE.defaultTimes -> DailyFrequencyPreset.THREE
      else -> DailyFrequencyPreset.CUSTOM
    }
    mutableStateOf(initial)
  }

  fun validateAndSubmit() {
    val stock = stockText.toLongOrNull()
    val threshold = thresholdText.toLongOrNull()
    val dose = doseAmountText.toLongOrNull()
    when {
      name.trim().isEmpty() -> validationError = "Enter a medication name."
      stock == null || stock !in 0L..10000L ->
        validationError = "Total quantity must be between 0 and 10,000."
      threshold == null || threshold !in 0L..1000L ->
        validationError = "Refill alert threshold must be between 0 and 1,000."
      dose == null || dose !in 1L..100L ->
        validationError = "Dose per intake must be between 1 and 100."
      reminderTimes.isEmpty() ->
        validationError = "Add at least one daily dosage time."
      else -> {
        validationError = null
        onSave(
          existing?.id,
          name,
          dosage,
          selectedForm,
          stock,
          threshold,
          dose,
          reminderTimes,
          selectedColor,
          notes,
          isActiveSchedule,
        )
      }
    }
  }

  Column(
    modifier = modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    // Top Header
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      TextButton(onClick = onCancel) {
        Text("Cancel")
      }
      Text(
        text = if (existing == null) "New Medication" else "Edit Medication",
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
      )
      FilledTonalButton(
        onClick = ::validateAndSubmit,
        enabled = !isSaving,
        shape = RoundedCornerShape(50),
        modifier = Modifier.testTag("save_medication_top_button"),
      ) {
        Text(text = if (isSaving) "Saving..." else "Save")
      }
    }

    // Live Material You Expressive Preview Banner
    val previewContainerColor by animateColorAsState(
      targetValue = if (stockNum <= thresholdNum && isActiveSchedule) {
        MaterialTheme.colorScheme.tertiaryContainer
      } else {
        MaterialTheme.colorScheme.primaryContainer
      },
      animationSpec = spring(),
      label = "preview_container_color",
    )
    val previewContentColor = if (stockNum <= thresholdNum && isActiveSchedule) {
      MaterialTheme.colorScheme.onTertiaryContainer
    } else {
      MaterialTheme.colorScheme.onPrimaryContainer
    }

    Surface(
      shape = RoundedCornerShape(24.dp),
      color = previewContainerColor,
      modifier = Modifier.fillMaxWidth(),
    ) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        MedicationAvatar(
          colorKey = selectedColor,
          form = selectedForm,
          size = 52.dp,
        )
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = name.trim().ifEmpty { "Medication Preview" },
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = previewContentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          val strengthText = if (dosage.isNotBlank()) "${dosage.trim()} • " else ""
          Text(
            text = "$strengthText$stockNum ${selectedForm.unitLabel(stockNum)} total • ${reminderTimes.size}x daily",
            style = MaterialTheme.typography.bodySmall,
            color = previewContentColor.copy(alpha = 0.85f),
          )
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text = if (stockNum <= thresholdNum) {
              "Refill alert active (~$estimatedDaysLeft days supply)"
            } else {
              "Lasts ~$estimatedDaysLeft days ($dailyTotalUnits ${selectedForm.unitLabel(dailyTotalUnits)}/day)"
            },
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = previewContentColor,
          )
        }
      }
    }

    AnimatedVisibility(visible = !validationError.isNullOrBlank()) {
      Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.errorContainer,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Text(
          text = validationError ?: "",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onErrorContainer,
          modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
        )
      }
    }

    // Section 1: Medication Info & Form (Material You Surface Container)
    MaterialYouSectionCard(
      title = "Medication",
      subtitle = "Name, strength, and form",
    ) {
      val fieldShape = RoundedCornerShape(16.dp)
      val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = MaterialTheme.colorScheme.surface,
        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
      )

      OutlinedTextField(
        value = name,
        onValueChange = { if (it.length <= 80) name = it },
        label = { Text("Medication Name") },
        placeholder = { Text("e.g., Lisinopril, Vitamin D3") },
        leadingIcon = { Icon(Icons.Rounded.Medication, contentDescription = null) },
        singleLine = true,
        shape = fieldShape,
        colors = fieldColors,
        modifier = Modifier
          .fillMaxWidth()
          .testTag("med_name_input"),
      )

      Spacer(modifier = Modifier.height(10.dp))

      OutlinedTextField(
        value = dosage,
        onValueChange = { if (it.length <= 40) dosage = it },
        label = { Text("Strength / Dosage (optional)") },
        placeholder = { Text("e.g., 10 mg, 500 IU") },
        leadingIcon = { Icon(Icons.Rounded.Science, contentDescription = null) },
        singleLine = true,
        shape = fieldShape,
        colors = fieldColors,
        modifier = Modifier
          .fillMaxWidth()
          .testTag("med_dosage_input"),
      )

      Spacer(modifier = Modifier.height(14.dp))

      Text(
        text = "Form",
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Spacer(modifier = Modifier.height(8.dp))
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        MedicationForm.entries.forEach { form ->
          val selected = selectedForm == form
          FilterChip(
            selected = selected,
            onClick = { selectedForm = form },
            label = { Text(form.label) },
            leadingIcon = if (selected) {
              {
                Icon(
                  imageVector = Icons.Rounded.Check,
                  contentDescription = null,
                  modifier = Modifier.size(FilterChipDefaults.IconSize),
                )
              }
            } else {
              null
            },
            shape = RoundedCornerShape(50),
          )
        }
      }
    }

    // Section 2: Total Quantity & Refill Alert
    MaterialYouSectionCard(
      title = "Total Quantity",
      subtitle = "Track how much you have & when to reorder",
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        FilledTonalIconButton(
          onClick = {
            val cur = stockText.toLongOrNull() ?: 0L
            stockText = (cur - 1L).coerceAtLeast(0L).toString()
          },
          modifier = Modifier.size(52.dp),
        ) {
          Icon(Icons.Rounded.Remove, contentDescription = "Decrease quantity")
        }

        OutlinedTextField(
          value = stockText,
          onValueChange = { input ->
            if (input.all { it.isDigit() } && input.length <= 5) {
              stockText = input
            }
          },
          label = { Text("Total Quantity (${selectedForm.unitPlural})") },
          leadingIcon = { Icon(Icons.Rounded.Inventory2, contentDescription = null) },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          singleLine = true,
          shape = RoundedCornerShape(16.dp),
          colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = MaterialTheme.colorScheme.surface,
            unfocusedContainerColor = MaterialTheme.colorScheme.surface,
          ),
          modifier = Modifier
            .weight(1f)
            .testTag("med_stock_input"),
        )

        FilledTonalIconButton(
          onClick = {
            val cur = stockText.toLongOrNull() ?: 0L
            stockText = (cur + 1L).coerceAtMost(10000L).toString()
          },
          modifier = Modifier.size(52.dp),
        ) {
          Icon(Icons.Rounded.Add, contentDescription = "Increase quantity")
        }
      }

      Spacer(modifier = Modifier.height(10.dp))

      // Quick quantity chips
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        listOf(14L, 30L, 60L, 90L).forEach { preset ->
          FilterChip(
            selected = stockNum == preset,
            onClick = { stockText = preset.toString() },
            label = { Text("$preset") },
            shape = RoundedCornerShape(50),
            modifier = Modifier.weight(1f),
          )
        }
      }

      Spacer(modifier = Modifier.height(12.dp))

      OutlinedTextField(
        value = thresholdText,
        onValueChange = { input ->
          if (input.all { it.isDigit() } && input.length <= 4) {
            thresholdText = input
          }
        },
        label = { Text("Reorder Alert Threshold") },
        supportingText = { Text("Notify me to order more when ≤ $thresholdNum ${selectedForm.unitLabel(thresholdNum)} remain") },
        leadingIcon = { Icon(Icons.Rounded.NotificationsActive, contentDescription = null) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        singleLine = true,
        shape = RoundedCornerShape(16.dp),
        colors = OutlinedTextFieldDefaults.colors(
          focusedContainerColor = MaterialTheme.colorScheme.surface,
          unfocusedContainerColor = MaterialTheme.colorScheme.surface,
        ),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("med_threshold_input"),
      )
    }

    // Section 3: Daily Dosage Schedule
    MaterialYouSectionCard(
      title = "Daily Dosage Schedule",
      subtitle = "Choose daily frequency and reminder times",
    ) {
      SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        DailyFrequencyPreset.entries.forEachIndexed { index, preset ->
          SegmentedButton(
            selected = selectedPreset == preset,
            onClick = {
              selectedPreset = preset
              if (preset != DailyFrequencyPreset.CUSTOM) {
                reminderTimes = preset.defaultTimes
                doseAmountText = "1"
              } else if (reminderTimes.isEmpty()) {
                reminderTimes = listOf("08:00")
              }
            },
            shape = SegmentedButtonDefaults.itemShape(
              index = index,
              count = DailyFrequencyPreset.entries.size,
            ),
            label = {
              Text(
                text = preset.label,
                maxLines = 1,
                style = MaterialTheme.typography.labelMedium,
              )
            },
          )
        }
      }

      AnimatedVisibility(visible = selectedPreset == DailyFrequencyPreset.CUSTOM) {
        Column {
          Spacer(modifier = Modifier.height(14.dp))

          // Dose Amount Per Intake (shown only when Custom is selected)
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            FilledTonalIconButton(
              onClick = {
                val cur = doseAmountText.toLongOrNull() ?: 1L
                doseAmountText = (cur - 1L).coerceAtLeast(1L).toString()
              },
              modifier = Modifier.size(48.dp),
            ) {
              Icon(Icons.Rounded.Remove, contentDescription = "Decrease dose")
            }

            OutlinedTextField(
              value = doseAmountText,
              onValueChange = { input ->
                if (input.all { it.isDigit() } && input.length <= 3) {
                  doseAmountText = input
                }
              },
              label = { Text("Dose Per Intake (${selectedForm.unitPlural})") },
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
              singleLine = true,
              shape = RoundedCornerShape(16.dp),
              colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surface,
                unfocusedContainerColor = MaterialTheme.colorScheme.surface,
              ),
              modifier = Modifier
                .weight(1f)
                .testTag("med_dose_amount_input"),
            )

            FilledTonalIconButton(
              onClick = {
                val cur = doseAmountText.toLongOrNull() ?: 1L
                doseAmountText = (cur + 1L).coerceAtMost(100L).toString()
              },
              modifier = Modifier.size(48.dp),
            ) {
              Icon(Icons.Rounded.Add, contentDescription = "Increase dose")
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(14.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "Reminder Times",
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (reminderTimes.size < 6) {
          TextButton(
            onClick = { showAddTimePicker = true },
            modifier = Modifier.testTag("add_reminder_time_button"),
          ) {
            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("Add Time")
          }
        }
      }

      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        reminderTimes.sorted().forEach { time ->
          InputChip(
            selected = true,
            onClick = { editingTimeSlot = time },
            label = {
              Text(
                text = NotificationHelper.formatTime12Hour(time),
                style = MaterialTheme.typography.labelLarge,
              )
            },
            leadingIcon = {
              Icon(
                imageVector = Icons.Rounded.Schedule,
                contentDescription = null,
                modifier = Modifier.size(InputChipDefaults.IconSize),
              )
            },
            trailingIcon = if (reminderTimes.size > 1) {
              {
                IconButton(
                  onClick = { reminderTimes = reminderTimes.filterNot { it == time } },
                  modifier = Modifier.size(24.dp),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Remove $time",
                    modifier = Modifier.size(16.dp),
                  )
                }
              }
            } else {
              null
            },
            shape = RoundedCornerShape(50),
          )
        }
      }
    }

    // Section 4: Color Tag, Notes & Active Schedule
    MaterialYouSectionCard(
      title = "Label & Notes",
      subtitle = "Customize badge color and intake instructions",
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        MedColorKey.entries.forEach { colorOption ->
          val selected = selectedColor == colorOption
          Box(
            modifier = Modifier
              .size(40.dp)
              .clip(CircleShape)
              .background(colorOption.color)
              .then(
                if (selected) {
                  Modifier.border(3.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                } else {
                  Modifier
                }
              )
              .clickable { selectedColor = colorOption },
            contentAlignment = Alignment.Center,
          ) {
            if (selected) {
              Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = "${colorOption.label} selected",
                tint = Color.White,
                modifier = Modifier.size(20.dp),
              )
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(14.dp))

      OutlinedTextField(
        value = notes,
        onValueChange = { if (it.length <= 250) notes = it },
        label = { Text("Instructions / Notes (optional)") },
        placeholder = { Text("e.g., Take with food and water") },
        maxLines = 3,
        shape = RoundedCornerShape(16.dp),
        colors = OutlinedTextFieldDefaults.colors(
          focusedContainerColor = MaterialTheme.colorScheme.surface,
          unfocusedContainerColor = MaterialTheme.colorScheme.surface,
        ),
        modifier = Modifier.fillMaxWidth(),
      )

      Spacer(modifier = Modifier.height(12.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(text = "Active Schedule", style = MaterialTheme.typography.titleSmall)
          Text(
            text = "Include in daily reminders and summary tracking",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Switch(
          checked = isActiveSchedule,
          onCheckedChange = { isActiveSchedule = it },
          thumbContent = if (isActiveSchedule) {
            {
              Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
              )
            }
          } else {
            null
          },
        )
      }
    }

    // Expressive Material You Primary Action Button
    Button(
      onClick = ::validateAndSubmit,
      enabled = !isSaving,
      shape = RoundedCornerShape(28.dp),
      modifier = Modifier
        .fillMaxWidth()
        .height(56.dp)
        .testTag("save_medication_button"),
    ) {
      Icon(
        imageVector = Icons.Rounded.Check,
        contentDescription = null,
      )
      Spacer(modifier = Modifier.width(8.dp))
      Text(
        text = if (existing == null) "Add Medication" else "Save Changes",
        style = MaterialTheme.typography.titleMedium,
      )
    }

    if (existing != null && onDelete != null) {
      OutlinedButton(
        onClick = { showDeleteConfirm = true },
        shape = RoundedCornerShape(28.dp),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
        modifier = Modifier
          .fillMaxWidth()
          .height(50.dp)
          .testTag("delete_medication_button"),
      ) {
        Icon(Icons.Rounded.DeleteOutline, contentDescription = null)
        Spacer(modifier = Modifier.width(8.dp))
        Text("Delete Medication")
      }
    }
  }

  if (showAddTimePicker) {
    val timeState = rememberTimePickerState(initialHour = 8, initialMinute = 0, is24Hour = false)
    AlertDialog(
      onDismissRequest = { showAddTimePicker = false },
      title = { Text("Add Reminder Time") },
      text = { TimePicker(state = timeState) },
      confirmButton = {
        TextButton(
          onClick = {
            val formatted = String.format(Locale.US, "%02d:%02d", timeState.hour, timeState.minute)
            if (formatted !in reminderTimes) {
              reminderTimes = (reminderTimes + formatted).sorted()
            }
            showAddTimePicker = false
          },
        ) {
          Text("Add")
        }
      },
      dismissButton = {
        TextButton(onClick = { showAddTimePicker = false }) {
          Text("Cancel")
        }
      },
    )
  }

  editingTimeSlot?.let { oldSlot ->
    val parts = oldSlot.split(":")
    val initHour = parts.getOrNull(0)?.toIntOrNull() ?: 8
    val initMin = parts.getOrNull(1)?.toIntOrNull() ?: 0
    val timeState = rememberTimePickerState(
      initialHour = initHour,
      initialMinute = initMin,
      is24Hour = false,
    )
    AlertDialog(
      onDismissRequest = { editingTimeSlot = null },
      title = { Text("Edit Dose Time") },
      text = { TimePicker(state = timeState) },
      confirmButton = {
        TextButton(
          onClick = {
            val formatted = String.format(Locale.US, "%02d:%02d", timeState.hour, timeState.minute)
            reminderTimes = (reminderTimes.filterNot { it == oldSlot } + formatted)
              .distinct()
              .sorted()
            editingTimeSlot = null
          },
        ) {
          Text("Update")
        }
      },
      dismissButton = {
        TextButton(onClick = { editingTimeSlot = null }) {
          Text("Cancel")
        }
      },
    )
  }

  if (showDeleteConfirm && existing != null && onDelete != null) {
    AlertDialog(
      onDismissRequest = { showDeleteConfirm = false },
      title = { Text("Remove ${existing.name}?") },
      text = { Text("This stops daily reminders and removes this medication from your inventory.") },
      confirmButton = {
        TextButton(
          onClick = {
            showDeleteConfirm = false
            onDelete(existing)
          },
          colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
        ) {
          Text("Delete")
        }
      },
      dismissButton = {
        TextButton(onClick = { showDeleteConfirm = false }) {
          Text("Cancel")
        }
      },
    )
  }
}

@Composable
private fun MaterialYouSectionCard(
  title: String,
  subtitle: String,
  content: @Composable () -> Unit,
) {
  Surface(
    shape = RoundedCornerShape(24.dp),
    color = MaterialTheme.colorScheme.surfaceContainerLow,
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(modifier = Modifier.padding(18.dp)) {
      Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Spacer(modifier = Modifier.height(14.dp))
      content()
    }
  }
}
