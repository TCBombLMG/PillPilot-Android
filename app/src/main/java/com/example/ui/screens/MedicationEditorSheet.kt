package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.model.MedColorKey
import com.example.model.Medication
import com.example.model.MedicationForm
import com.example.ui.components.MedicationEntryForm

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MedicationEditorSheet(
  existing: Medication?,
  isSaving: Boolean,
  onDismiss: () -> Unit,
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
) {
  BackHandler { onDismiss() }

  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    containerColor = MaterialTheme.colorScheme.surface,
  ) {
    MedicationEntryForm(
      existing = existing,
      isSaving = isSaving,
      onCancel = onDismiss,
      onSave = onSave,
      onDelete = onDelete,
      modifier = Modifier
        .fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp)
        .navigationBarsPadding()
        .padding(bottom = 24.dp),
    )
  }
}
