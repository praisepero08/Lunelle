package com.example

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.LunelleUiState
import com.example.ui.LunelleViewModel
import com.example.ui.MainTab
import com.example.ui.components.LunelleBottomBar
import com.example.ui.screens.CalendarScreen
import com.example.ui.screens.DailyLogSheet
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.InsightsScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.PinLockScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.LunelleTheme

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      val viewModel: LunelleViewModel = viewModel()
      val state by viewModel.uiState.collectAsStateWithLifecycle()

      LaunchedEffect(state.settings.blockScreenshots) {
        if (state.settings.blockScreenshots) {
          window.setFlags(
            WindowManager.LayoutParams.FLAG_SECURE,
            WindowManager.LayoutParams.FLAG_SECURE,
          )
        } else {
          window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
      }

      LunelleTheme(themeMode = state.settings.themeMode) {
        LunelleAppRoot(state = state, viewModel = viewModel)
      }
    }
  }
}

@Composable
private fun LunelleAppRoot(
  state: LunelleUiState,
  viewModel: LunelleViewModel,
) {
  val snackbarHostState = remember { SnackbarHostState() }

  LaunchedEffect(state.statusBannerMessage) {
    val msg = state.statusBannerMessage
    if (msg != null) {
      snackbarHostState.showSnackbar(msg)
      viewModel.clearBanner()
    }
  }

  when {
    state.isLoading -> {
      Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
      }
    }

    !state.settings.onboardingCompleted -> {
      OnboardingScreen(
        today = state.today,
        onComplete = viewModel::completeOnboarding,
      )
    }

    state.settings.appLockEnabled && !state.isUnlocked -> {
      PinLockScreen(onVerifyPin = viewModel::verifyAndUnlock)
    }

    else -> {
      if (state.activeTab != MainTab.HOME) {
        BackHandler { viewModel.selectTab(MainTab.HOME) }
      }

      Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
          LunelleBottomBar(
            activeTab = state.activeTab,
            onSelectTab = viewModel::selectTab,
            onQuickLogClick = {
              val targetDate =
                if (state.activeTab == MainTab.CALENDAR) state.selectedCalendarDate
                else state.today
              viewModel.openDailyLogEditor(targetDate)
            },
          )
        },
      ) { innerPadding ->
        Crossfade(
          targetState = state.activeTab,
          modifier = Modifier.padding(innerPadding),
          label = "main_tab_crossfade",
        ) { tab ->
          when (tab) {
            MainTab.HOME -> {
              val snapshot = state.cycleSnapshot ?: return@Crossfade
              val summary = state.insightsSummary ?: return@Crossfade
              HomeScreen(
                today = state.today,
                snapshot = snapshot,
                todayLog = state.dailyLogsByDay[state.today.epochDay],
                dailyRhythmTip = summary.dailyRhythmTip,
                appLockEnabled = state.settings.appLockEnabled,
                onTogglePeriodToday = viewModel::togglePeriodToday,
                onOpenDailyLog = { viewModel.openDailyLogEditor(state.today) },
                onLockOrOpenSettings = {
                  if (state.settings.appLockEnabled) {
                    viewModel.lockAppNow()
                  } else {
                    viewModel.selectTab(MainTab.SETTINGS)
                  }
                },
              )
            }

            MainTab.CALENDAR -> {
              CalendarScreen(
                today = state.today,
                visibleMonthStart = state.visibleMonthDate,
                selectedDate = state.selectedCalendarDate,
                classifyDate = viewModel::classifyCalendarDate,
                onSelectDate = viewModel::selectCalendarDate,
                onShiftMonth = viewModel::shiftMonth,
                onJumpToday = viewModel::jumpCalendarToToday,
                onOpenLogForSelected = { viewModel.openDailyLogEditor(state.selectedCalendarDate) },
              )
            }

            MainTab.INSIGHTS -> {
              val summary = state.insightsSummary ?: return@Crossfade
              InsightsScreen(summary = summary)
            }

            MainTab.SETTINGS -> {
              SettingsScreen(
                settings = state.settings,
                onSetThemeMode = viewModel::setThemeMode,
                onUpdateCycleDefaults = viewModel::updateCycleDefaults,
                onEnablePinLock = viewModel::enablePinLock,
                onDisablePinLock = viewModel::disablePinLock,
                onSetHideNotificationContent = viewModel::setHideNotificationContent,
                onSetBlockScreenshots = viewModel::setBlockScreenshots,
                onSetRemindersEnabled = viewModel::setRemindersEnabled,
                onGenerateJsonExport = viewModel::buildJsonExport,
                onGenerateCsvExport = viewModel::buildCsvExport,
                onImportContent = viewModel::importData,
                onDeleteAllData = viewModel::deleteAllData,
                onShowMessage = viewModel::showMessage,
              )
            }
          }
        }

        val editingDate = state.editingLogDate
        if (editingDate != null) {
          DailyLogSheet(
            date = editingDate,
            existingLog = state.dailyLogsByDay[editingDate.epochDay],
            onDismiss = viewModel::closeDailyLogEditor,
            onSave = viewModel::saveDailyLog,
            onClear = viewModel::clearDailyLog,
          )
        }
      }
    }
  }
}
