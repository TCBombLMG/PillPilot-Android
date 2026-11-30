package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.model.Medication
import com.example.ui.components.IosGroupedCard
import com.example.ui.components.MedicationAvatar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RefillSheet(
  medication: Medication,
  isSaving: Boolean,
  onDismiss: () -> Unit,
  onConfirmRefill: (Long) -> Unit,
) {
  BackHandler { onDismiss() }

  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var addAmountText by remember(medication) { mutableStateOf("30") }
  val presets = listOf(15L, 30L, 60L, 90L)
  val parsedAdd = addAmountText.toLongOrNull() ?: 0L
  val projectedTotal = (medication.stockCount + parsedAdd).coerceAtMost(10000L)

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = MaterialTheme.colorScheme.background,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 20.dp)
        .navigationBarsPadding()
        .padding(bottom = 24.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "Log Refill",
          style = MaterialTheme.typography.headlineSmall,
        )
        TextButton(onClick = onDismiss) {
          Text("Cancel")
        }
      }

      IosGroupedCard {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          MedicationAvatar(
            colorKey = medication.parsedColor,
            form = medication.parsedForm,
          )
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = medication.name,
              style = MaterialTheme.typography.titleMedium,
            )
            Text(
              text = "Current stock: ${medication.stockCount} ${medication.parsedForm.unitLabel(medication.stockCount)}",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }

      IosGroupedCard {
        Text(
          text = "Quick Add Quantity",
          style = MaterialTheme.typography.titleSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          presets.forEach { preset ->
            FilterChip(
              selected = parsedAdd == preset,
              onClick = { addAmountText = preset.toString() },
              label = { Text("+$preset") },
              modifier = Modifier.weight(1f),
            )
          }
        }

        Spacer(modifier = Modifier.height(12.dp))

        OutlinedTextField(
          value = addAmountText,
          onValueChange = { input ->
            if (input.all { it.isDigit() } && input.length <= 4) {
              addAmountText = input
            }
          },
          label = { Text("Quantity to Add (${medication.parsedForm.unitPlural})") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          singleLine = true,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("refill_amount_input"),
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
          text = "New stock after refill: $projectedTotal ${medication.parsedForm.unitLabel(projectedTotal)}",
          style = MaterialTheme.typography.bodyMedium,
          fontWeight = FontWeight.SemiBold,
          color = MaterialTheme.colorScheme.primary,
        )
      }

      Button(
        onClick = {
          if (parsedAdd in 1L..5000L) {
            onConfirmRefill(parsedAdd)
          }
        },
        enabled = !isSaving && parsedAdd in 1L..5000L,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
          .fillMaxWidth()
          .height(52.dp)
          .testTag("confirm_refill_button"),
      ) {
        Text(
          text = if (isSaving) "Updating Stock..." else "Add $parsedAdd to Inventory",
          style = MaterialTheme.typography.titleMedium,
        )
      }
    }
  }
}
