package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.MedicationRepository
import com.example.model.DailySummary
import com.example.model.DoseLog
import com.example.model.DoseStatus
import com.example.model.MedColorKey
import com.example.model.Medication
import com.example.model.MedicationForm
import com.example.model.ScheduledDoseItem
import com.example.model.TimeOfDayPeriod
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

enum class MainTab {
  TODAY,
  MEDICATIONS,
  SUMMARIES,
}

sealed interface UiState<out T> {
  data object Loading : UiState<Nothing>
  data class Success<T>(val data: T) : UiState<T>
  data class Error(val message: String) : UiState<Nothing>
}

data class DoseTrackDashboardData(
  val medications: List<Medication>,
  val doseLogs: List<DoseLog>,
)

sealed interface LowStockEvent {
  data class TriggerNotification(
    val medication: Medication,
    val newStockCount: Long,
  ) : LowStockEvent
}

class DoseTrackViewModel(
  private val repository: MedicationRepository,
) : ViewModel() {

  private val _selectedTab = MutableStateFlow(MainTab.TODAY)
  val selectedTab: StateFlow<MainTab> = _selectedTab.asStateFlow()

  private val _selectedDateKey = MutableStateFlow(todayDateKey())
  val selectedDateKey: StateFlow<String> = _selectedDateKey.asStateFlow()

  private val _searchQuery = MutableStateFlow("")
  val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

  private val _isMutating = MutableStateFlow(false)
  val isMutating: StateFlow<Boolean> = _isMutating.asStateFlow()

  private val _feedbackMessage = MutableSharedFlow<String>(extraBufferCapacity = 4)
  val feedbackMessage: SharedFlow<String> = _feedbackMessage.asSharedFlow()

  private val _lowStockEvent = MutableSharedFlow<LowStockEvent>(extraBufferCapacity = 4)
  val lowStockEvent: SharedFlow<LowStockEvent> = _lowStockEvent.asSharedFlow()

  val dashboardState: StateFlow<UiState<DoseTrackDashboardData>> =
    combine(
      repository.observeMedications(),
      repository.observeDoseLogs(),
    ) { medications, doseLogs ->
      DoseTrackDashboardData(medications = medications, doseLogs = doseLogs)
    }
      .map<DoseTrackDashboardData, UiState<DoseTrackDashboardData>> { UiState.Success(it) }
      .catch { error ->
        if (error is CancellationException) throw error
        Log.w(TAG, "Error observing DoseTrack data", error)
        emit(UiState.Error(error.localizedMessage ?: "Failed to load medications"))
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = UiState.Loading,
      )

  fun selectTab(tab: MainTab) {
    _selectedTab.value = tab
  }

  fun selectDateKey(dateKey: String) {
    _selectedDateKey.value = dateKey
  }

  fun updateSearchQuery(query: String) {
    _searchQuery.value = query
  }

  fun saveMedication(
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
    onSuccess: () -> Unit,
  ) {
    viewModelScope.launch {
      _isMutating.value = true
      val result = repository.saveMedication(
        existingId = existingId,
        name = name,
        dosage = dosage,
        form = form,
        stockCount = stockCount,
        refillThreshold = refillThreshold,
        doseAmount = doseAmount,
        reminderTimes = reminderTimes,
        colorKey = colorKey,
        notes = notes,
        active = active,
      )
      _isMutating.value = false
      result.fold(
        onSuccess = {
          _feedbackMessage.tryEmit(
            if (existingId.isNullOrBlank()) "$name added" else "$name updated"
          )
          if (active && stockCount <= refillThreshold) {
            _lowStockEvent.tryEmit(
              LowStockEvent.TriggerNotification(
                medication = Medication(
                  id = existingId ?: name,
                  name = name,
                  dosage = dosage,
                  form = form.name,
                  stockCount = stockCount,
                  refillThreshold = refillThreshold,
                  doseAmount = doseAmount,
                  reminderTimes = reminderTimes,
                  colorKey = colorKey.name,
                  notes = notes,
                  active = active,
                ),
                newStockCount = stockCount,
              )
            )
          }
          onSuccess()
        },
        onFailure = { err ->
          _feedbackMessage.tryEmit(err.localizedMessage ?: "Could not save medication")
        },
      )
    }
  }

  fun refillMedication(
    medication: Medication,
    addAmount: Long,
    onSuccess: () -> Unit = {},
  ) {
    viewModelScope.launch {
      _isMutating.value = true
      val result = repository.refillStock(medication, addAmount)
      _isMutating.value = false
      result.fold(
        onSuccess = { newStock ->
          _feedbackMessage.tryEmit(
            "Added $addAmount ${medication.parsedForm.unitLabel(addAmount)} • $newStock in stock"
          )
          onSuccess()
        },
        onFailure = { err ->
          _feedbackMessage.tryEmit(err.localizedMessage ?: "Failed to update stock")
        },
      )
    }
  }

  fun deleteMedication(medication: Medication, onSuccess: () -> Unit = {}) {
    viewModelScope.launch {
      _isMutating.value = true
      val result = repository.deleteMedication(medication.id)
      _isMutating.value = false
      result.fold(
        onSuccess = {
          _feedbackMessage.tryEmit("${medication.name} removed")
          onSuccess()
        },
        onFailure = { err ->
          _feedbackMessage.tryEmit(err.localizedMessage ?: "Failed to delete medication")
        },
      )
    }
  }

  fun clearAllLocalData(onSuccess: () -> Unit = {}) {
    viewModelScope.launch {
      _isMutating.value = true
      val result = repository.clearAllLocalData()
      _isMutating.value = false
      result.fold(
        onSuccess = {
          _feedbackMessage.tryEmit("All on-device data erased")
          onSuccess()
        },
        onFailure = { err ->
          _feedbackMessage.tryEmit(err.localizedMessage ?: "Failed to erase local data")
        },
      )
    }
  }

  fun setDoseOutcome(
    item: ScheduledDoseItem,
    dateKey: String,
    targetStatus: DoseStatus?,
  ) {
    viewModelScope.launch {
      val result = repository.setDoseOutcome(
        medication = item.medication,
        dateKey = dateKey,
        slotTime = item.slotTime,
        existingLog = item.log,
        targetStatus = targetStatus,
      )
      result.fold(
        onSuccess = { newStock ->
          if (targetStatus == DoseStatus.TAKEN && newStock <= item.medication.refillThreshold) {
            _lowStockEvent.tryEmit(
              LowStockEvent.TriggerNotification(
                medication = item.medication.copy(stockCount = newStock),
                newStockCount = newStock,
              )
            )
            _feedbackMessage.tryEmit(
              "Low stock alert: ${item.medication.name} has $newStock ${item.medication.parsedForm.unitLabel(newStock)} left"
            )
          }
        },
        onFailure = { err ->
          _feedbackMessage.tryEmit(err.localizedMessage ?: "Could not update dose log")
        },
      )
    }
  }

  companion object {
    private const val TAG = "DoseTrackVM"
    private const val STOP_TIMEOUT_MILLIS = 5000L

    fun todayDateKey(): String {
      val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
      return sdf.format(Calendar.getInstance().time)
    }

    fun recentDateKeys(daysBack: Int = 14): List<String> {
      val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
      return (0 until daysBack).map { offset ->
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, -offset)
        sdf.format(cal.time)
      }.reversed()
    }

    fun buildScheduleForDate(
      medications: List<Medication>,
      doseLogs: List<DoseLog>,
      dateKey: String,
    ): List<ScheduledDoseItem> {
      val logsForDay = doseLogs
        .filter { it.dateKey == dateKey }
        .associateBy { "${it.medicationId}_${it.slotTime}" }

      return medications
        .filter { it.active }
        .flatMap { med ->
          med.reminderTimes.map { slot ->
            val key = "${med.id}_$slot"
            ScheduledDoseItem(
              medication = med,
              slotTime = slot,
              period = TimeOfDayPeriod.fromSlotTime(slot),
              log = logsForDay[key],
            )
          }
        }
        .sortedWith(compareBy({ it.slotTime }, { it.medication.name.lowercase() }))
    }

    fun buildDailySummary(
      medications: List<Medication>,
      doseLogs: List<DoseLog>,
      dateKey: String,
    ): DailySummary {
      val schedule = buildScheduleForDate(medications, doseLogs, dateKey)
      val taken = schedule.count { it.isTaken }
      val skipped = schedule.count { it.isSkipped }
      val pending = (schedule.size - taken - skipped).coerceAtLeast(0)

      val periodStats = TimeOfDayPeriod.entries.associateWith { period ->
        val periodItems = schedule.filter { it.period == period }
        val periodTaken = periodItems.count { it.isTaken }
        periodTaken to periodItems.size
      }

      return DailySummary(
        dateKey = dateKey,
        totalScheduled = schedule.size,
        takenCount = taken,
        skippedCount = skipped,
        pendingCount = pending,
        periodStats = periodStats,
      )
    }

    fun formatDateChip(dateKey: String): Pair<String, String> {
      return try {
        val parser = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val date = parser.parse(dateKey) ?: return "" to dateKey
        val dayName = SimpleDateFormat("EEE", Locale.getDefault()).format(date)
        val dayNum = SimpleDateFormat("d", Locale.getDefault()).format(date)
        dayName to dayNum
      } catch (_: Exception) {
        "" to dateKey
      }
    }

    fun formatFullDate(dateKey: String): String {
      return try {
        val parser = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val date = parser.parse(dateKey) ?: return dateKey
        val today = todayDateKey()
        val formatted = SimpleDateFormat("EEEE, MMM d", Locale.getDefault()).format(date)
        if (dateKey == today) "Today • $formatted" else formatted
      } catch (_: Exception) {
        dateKey
      }
    }
  }
}
