package com.example

import android.Manifest
import android.graphics.Color as AndroidColor
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.Medication
import androidx.compose.material.icons.outlined.Today
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.Medication
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.MedicationRepository
import com.example.data.ThemePreferences
import com.example.model.Medication
import com.example.notifications.NotificationHelper
import com.example.notifications.ReminderScheduler
import com.example.ui.components.IosGroupedCard
import com.example.ui.components.PillPilotBrandHeader
import com.example.ui.components.PrivacyInfoDialog
import com.example.ui.screens.MedicationEditorSheet
import com.example.ui.screens.MedicationsScreen
import com.example.ui.screens.RefillSheet
import com.example.ui.screens.SummariesScreen
import com.example.ui.screens.TodayScreen
import com.example.ui.theme.DoseTrackTheme
import com.example.viewmodel.DoseTrackViewModel
import com.example.viewmodel.LowStockEvent
import com.example.viewmodel.MainTab
import com.example.viewmodel.UiState
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    NotificationHelper.ensureChannels(this)

    val themePreferences = ThemePreferences(applicationContext)

    setContent {
      val scope = rememberCoroutineScope()
      val isLightModeOverride by themePreferences.isLightModeOverride
        .collectAsStateWithLifecycle(initialValue = null)
      val systemInDark = isSystemInDarkTheme()
      val isLightMode = isLightModeOverride ?: !systemInDark
      val darkTheme = !isLightMode

      LaunchedEffect(darkTheme) {
        enableEdgeToEdge(
          statusBarStyle = if (darkTheme) {
            SystemBarStyle.dark(AndroidColor.TRANSPARENT)
          } else {
            SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
          },
          navigationBarStyle = if (darkTheme) {
            SystemBarStyle.dark(AndroidColor.TRANSPARENT)
          } else {
            SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
          },
        )
      }

      DoseTrackTheme(darkTheme = darkTheme) {
        DoseTrackHome(
          isLightMode = isLightMode,
          onToggleLightMode = {
            scope.launch {
              themePreferences.setLightMode(!isLightMode)
            }
          },
        )
      }
    }
  }
}

@Composable
private fun DoseTrackHome(
  isLightMode: Boolean,
  onToggleLightMode: () -> Unit,
) {
  val context = LocalContext.current
  val snackbarHostState = remember { SnackbarHostState() }

  val viewModel: DoseTrackViewModel = viewModel(
    factory = viewModelFactory {
      initializer {
        val app = checkNotNull(this[APPLICATION_KEY]) {
          "APPLICATION_KEY missing from CreationExtras"
        }
        DoseTrackViewModel(MedicationRepository(app))
      }
    },
  )

  val dashboardState by viewModel.dashboardState.collectAsStateWithLifecycle()
  val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
  val selectedDateKey by viewModel.selectedDateKey.collectAsStateWithLifecycle()
  val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
  val isMutating by viewModel.isMutating.collectAsStateWithLifecycle()

  var hasNotificationPermission by remember {
    mutableStateOf(NotificationHelper.hasNotificationPermission(context))
  }
  val notificationPermissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission(),
  ) { granted ->
    hasNotificationPermission = granted
    if (granted) {
      val data = (dashboardState as? UiState.Success)?.data
      if (data != null) {
        ReminderScheduler.syncAllReminders(context, data.medications)
      }
    }
  }

  var showEditorFor by remember { mutableStateOf<Pair<Boolean, Medication?>>(false to null) }
  var refillTarget by remember { mutableStateOf<Medication?>(null) }
  var showPrivacyDialog by remember { mutableStateOf(false) }

  BackHandler(enabled = selectedTab != MainTab.TODAY) {
    viewModel.selectTab(MainTab.TODAY)
  }

  LaunchedEffect(viewModel) {
    viewModel.feedbackMessage.collect { msg ->
      snackbarHostState.showSnackbar(msg)
    }
  }

  LaunchedEffect(viewModel) {
    viewModel.lowStockEvent.collect { event ->
      when (event) {
        is LowStockEvent.TriggerNotification -> {
          val med = event.medication
          NotificationHelper.showLowStockRefillNotification(
            context = context,
            medicationId = med.id,
            medicationName = med.name,
            stockCount = event.newStockCount,
            daysLeft = med.estimatedDaysLeft,
            unitLabel = med.parsedForm.unitLabel(event.newStockCount),
          )
        }
      }
    }
  }

  LaunchedEffect(dashboardState) {
    val success = dashboardState as? UiState.Success
    if (success != null) {
      ReminderScheduler.syncAllReminders(context, success.data.medications)
    }
  }

  val requestPermissionAction = {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
    }
  }

  val sendTestNotification: (Medication?) -> Unit = { med ->
    if (!NotificationHelper.hasNotificationPermission(context) &&
      Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
    ) {
      notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
    } else {
      val sample = med ?: (dashboardState as? UiState.Success)?.data?.medications?.firstOrNull()
      if (sample != null) {
        NotificationHelper.showDoseReminderNotification(
          context = context,
          medicationId = sample.id,
          medicationName = sample.name,
          dosage = sample.dosage,
          doseAmount = sample.doseAmount,
          unitLabel = sample.parsedForm.unitLabel(sample.doseAmount),
          slotTime = sample.reminderTimes.firstOrNull() ?: "08:00",
          stockCount = sample.stockCount,
          refillThreshold = sample.refillThreshold,
        )
        if (sample.needsRefill) {
          NotificationHelper.showLowStockRefillNotification(
            context = context,
            medicationId = sample.id,
            medicationName = sample.name,
            stockCount = sample.stockCount,
            daysLeft = sample.estimatedDaysLeft,
            unitLabel = sample.parsedForm.unitLabel(sample.stockCount),
          )
        }
      } else {
        NotificationHelper.showDoseReminderNotification(
          context = context,
          medicationId = "sample",
          medicationName = "Daily Medication",
          dosage = "10 mg",
          doseAmount = 1,
          unitLabel = "tablet",
          slotTime = "08:00",
          stockCount = 5,
          refillThreshold = 7,
        )
      }
    }
  }

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val useNavigationRail = maxWidth >= 600.dp

    Scaffold(
      containerColor = MaterialTheme.colorScheme.background,
      contentWindowInsets = WindowInsets.safeDrawing,
      snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
      bottomBar = {
        if (!useNavigationRail) {
          NavigationBar(
            containerColor = MaterialTheme.colorScheme.surface,
            windowInsets = WindowInsets.navigationBars,
          ) {
            NavigationBarItem(
              selected = selectedTab == MainTab.TODAY,
              onClick = { viewModel.selectTab(MainTab.TODAY) },
              icon = {
                Icon(
                  if (selectedTab == MainTab.TODAY) Icons.Rounded.Today else Icons.Outlined.Today,
                  contentDescription = stringResource(R.string.nav_today),
                )
              },
              label = { Text(stringResource(R.string.nav_today)) },
              modifier = Modifier.testTag("nav_today"),
            )
            NavigationBarItem(
              selected = selectedTab == MainTab.MEDICATIONS,
              onClick = { viewModel.selectTab(MainTab.MEDICATIONS) },
              icon = {
                Icon(
                  if (selectedTab == MainTab.MEDICATIONS) Icons.Rounded.Medication else Icons.Outlined.Medication,
                  contentDescription = stringResource(R.string.nav_meds),
                )
              },
              label = { Text(stringResource(R.string.nav_meds)) },
              modifier = Modifier.testTag("nav_meds"),
            )
            NavigationBarItem(
              selected = selectedTab == MainTab.SUMMARIES,
              onClick = { viewModel.selectTab(MainTab.SUMMARIES) },
              icon = {
                Icon(
                  if (selectedTab == MainTab.SUMMARIES) Icons.Rounded.Assessment else Icons.Outlined.Assessment,
                  contentDescription = stringResource(R.string.nav_summary),
                )
              },
              label = { Text(stringResource(R.string.nav_summary)) },
              modifier = Modifier.testTag("nav_summary"),
            )
          }
        }
      },
    ) { innerPadding ->
      Row(
        modifier = Modifier
          .fillMaxSize()
          .padding(innerPadding),
      ) {
        if (useNavigationRail) {
          NavigationRail(
            modifier = Modifier.fillMaxHeight(),
            containerColor = MaterialTheme.colorScheme.surface,
            header = {
              FloatingActionButton(
                onClick = { showEditorFor = true to null },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
              ) {
                Icon(Icons.Rounded.Add, contentDescription = "Add medication")
              }
            },
          ) {
            Spacer(modifier = Modifier.height(12.dp))
            NavigationRailItem(
              selected = selectedTab == MainTab.TODAY,
              onClick = { viewModel.selectTab(MainTab.TODAY) },
              icon = {
                Icon(
                  if (selectedTab == MainTab.TODAY) Icons.Rounded.Today else Icons.Outlined.Today,
                  contentDescription = stringResource(R.string.nav_today),
                )
              },
              label = { Text(stringResource(R.string.nav_today)) },
            )
            NavigationRailItem(
              selected = selectedTab == MainTab.MEDICATIONS,
              onClick = { viewModel.selectTab(MainTab.MEDICATIONS) },
              icon = {
                Icon(
                  if (selectedTab == MainTab.MEDICATIONS) Icons.Rounded.Medication else Icons.Outlined.Medication,
                  contentDescription = stringResource(R.string.nav_meds),
                )
              },
              label = { Text(stringResource(R.string.nav_meds)) },
            )
            NavigationRailItem(
              selected = selectedTab == MainTab.SUMMARIES,
              onClick = { viewModel.selectTab(MainTab.SUMMARIES) },
              icon = {
                Icon(
                  if (selectedTab == MainTab.SUMMARIES) Icons.Rounded.Assessment else Icons.Outlined.Assessment,
                  contentDescription = stringResource(R.string.nav_summary),
                )
              },
              label = { Text(stringResource(R.string.nav_summary)) },
            )
          }
        }

        Column(modifier = Modifier.weight(1f).fillMaxSize()) {
          PillPilotBrandHeader(
            isLightMode = isLightMode,
            onToggleLightMode = onToggleLightMode,
            onPrivacyClick = { showPrivacyDialog = true },
          )

          Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when (val state = dashboardState) {
              is UiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                  CircularProgressIndicator()
                }
              }

              is UiState.Error -> {
                Box(
                  modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                  contentAlignment = Alignment.Center,
                ) {
                  IosGroupedCard {
                    Text(
                      text = "Unable to load medications",
                      style = MaterialTheme.typography.titleMedium,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                      text = state.message,
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }
              }

              is UiState.Success -> {
                val data = state.data
                val dateKeys = remember { DoseTrackViewModel.recentDateKeys(14) }
                val scheduledForDay = remember(data.medications, data.doseLogs, selectedDateKey) {
                  DoseTrackViewModel.buildScheduleForDate(data.medications, data.doseLogs, selectedDateKey)
                }
                val dailySummary = remember(data.medications, data.doseLogs, selectedDateKey) {
                  DoseTrackViewModel.buildDailySummary(data.medications, data.doseLogs, selectedDateKey)
                }
                val lowStockMeds = remember(data.medications) {
                  data.medications.filter { it.needsRefill }.sortedBy { it.stockCount }
                }

                when (selectedTab) {
                  MainTab.TODAY -> TodayScreen(
                    selectedDateKey = selectedDateKey,
                    dateKeys = dateKeys,
                    dailySummary = dailySummary,
                    scheduledDoses = scheduledForDay,
                    lowStockMedications = lowStockMeds,
                    hasMedications = data.medications.isNotEmpty(),
                    hasNotificationPermission = hasNotificationPermission,
                    onSelectDate = viewModel::selectDateKey,
                    onSetDoseOutcome = { item, status ->
                      viewModel.setDoseOutcome(item, selectedDateKey, status)
                    },
                    onAddMedicationClick = { showEditorFor = true to null },
                    onRefillClick = { med -> refillTarget = med },
                    onRequestNotificationPermission = requestPermissionAction,
                    onSendTestNotification = { sendTestNotification(null) },
                  )

                  MainTab.MEDICATIONS -> MedicationsScreen(
                    medications = data.medications,
                    searchQuery = searchQuery,
                    onSearchQueryChange = viewModel::updateSearchQuery,
                    onAddMedicationClick = { showEditorFor = true to null },
                    onEditMedicationClick = { med -> showEditorFor = true to med },
                    onRefillClick = { med -> refillTarget = med },
                    onTestReminderClick = { med -> sendTestNotification(med) },
                  )

                  MainTab.SUMMARIES -> SummariesScreen(
                    medications = data.medications,
                    doseLogs = data.doseLogs,
                    selectedDateKey = selectedDateKey,
                    onSelectDate = viewModel::selectDateKey,
                    onAddMedicationClick = { showEditorFor = true to null },
                  )
                }
              }
            }
          }
        }
      }
    }
  }

  if (showEditorFor.first) {
    val editingMed = showEditorFor.second
    MedicationEditorSheet(
      existing = editingMed,
      isSaving = isMutating,
      onDismiss = { showEditorFor = false to null },
      onSave = { existingId, name, dosage, form, stockCount, refillThreshold, doseAmount, reminderTimes, colorKey, notes, active ->
        viewModel.saveMedication(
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
          onSuccess = { showEditorFor = false to null },
        )
      },
      onDelete = if (editingMed != null) {
        { med ->
          viewModel.deleteMedication(med) {
            showEditorFor = false to null
          }
        }
      } else {
        null
      },
    )
  }

  refillTarget?.let { med ->
    RefillSheet(
      medication = med,
      isSaving = isMutating,
      onDismiss = { refillTarget = null },
      onConfirmRefill = { amount ->
        viewModel.refillMedication(med, amount) {
          refillTarget = null
        }
      },
    )
  }

  if (showPrivacyDialog) {
    val currentData = (dashboardState as? UiState.Success)?.data
    val hasAnyData = currentData != null && (currentData.medications.isNotEmpty() || currentData.doseLogs.isNotEmpty())
    PrivacyInfoDialog(
      hasData = hasAnyData,
      isMutating = isMutating,
      onDismiss = { showPrivacyDialog = false },
      onClearAllData = {
        viewModel.clearAllLocalData {
          ReminderScheduler.syncAllReminders(context, emptyList())
          showPrivacyDialog = false
        }
      },
    )
  }
}
