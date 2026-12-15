package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.CyclePeriodEntity
import com.example.data.local.DailyLogEntity
import com.example.data.local.LunelleDatabase
import com.example.data.local.LunellePreferences
import com.example.data.local.LunelleRepository
import com.example.data.local.UserSettings
import com.example.domain.CalendarDayInfo
import com.example.domain.CyclePredictionEngine
import com.example.domain.CycleSnapshot
import com.example.domain.InsightsSummary
import com.example.domain.LunelleDate
import com.example.domain.PersonalizedInsightsEngine
import com.example.domain.ThemeMode
import com.example.domain.TrackingGoal
import com.example.notifications.ReminderScheduler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class MainTab {
  HOME,
  CALENDAR,
  INSIGHTS,
  SETTINGS,
}

data class LunelleUiState(
  val isLoading: Boolean = true,
  val settings: UserSettings = UserSettings(),
  val isUnlocked: Boolean = true,
  val today: LunelleDate = LunelleDate.today(),
  val periods: List<CyclePeriodEntity> = emptyList(),
  val dailyLogsByDay: Map<Long, DailyLogEntity> = emptyMap(),
  val cycleSnapshot: CycleSnapshot? = null,
  val insightsSummary: InsightsSummary? = null,
  val activeTab: MainTab = MainTab.HOME,
  val selectedCalendarDate: LunelleDate = LunelleDate.today(),
  val visibleMonthDate: LunelleDate = LunelleDate.today().withDayOfMonth(1),
  val editingLogDate: LunelleDate? = null,
  val statusBannerMessage: String? = null,
)

class LunelleViewModel(application: Application) : AndroidViewModel(application) {

  private val repository: LunelleRepository
  private val today: LunelleDate = LunelleDate.today()

  private val _isUnlocked = MutableStateFlow(false)
  private val _hasInitializedLock = MutableStateFlow(false)
  private val _activeTab = MutableStateFlow(MainTab.HOME)
  private val _selectedCalendarDate = MutableStateFlow(today)
  private val _visibleMonthDate = MutableStateFlow(today.withDayOfMonth(1))
  private val _editingLogDate = MutableStateFlow<LunelleDate?>(null)
  private val _statusBannerMessage = MutableStateFlow<String?>(null)

  init {
    val db = LunelleDatabase.getInstance(application)
    val prefs = LunellePreferences(application)
    repository = LunelleRepository(db.lunelleDao(), prefs)
  }

  private data class CoreDataBundle(
    val settings: UserSettings,
    val periods: List<CyclePeriodEntity>,
    val logs: List<DailyLogEntity>,
  )

  private data class UiNavBundle(
    val activeTab: MainTab,
    val selectedDate: LunelleDate,
    val visibleMonth: LunelleDate,
    val editingDate: LunelleDate?,
    val banner: String?,
  )

  val uiState: StateFlow<LunelleUiState> =
    combine(
        combine(
          repository.userSettings,
          repository.allPeriods,
          repository.allDailyLogs,
          ::CoreDataBundle,
        ),
        combine(
          _activeTab,
          _selectedCalendarDate,
          _visibleMonthDate,
          _editingLogDate,
          _statusBannerMessage,
          ::UiNavBundle,
        ),
        _isUnlocked,
        _hasInitializedLock,
      ) { core, nav, unlocked, lockInitialized ->
        val settings = core.settings
        val effectiveUnlocked =
          if (!lockInitialized) {
            !settings.appLockEnabled
          } else {
            unlocked || !settings.appLockEnabled
          }

        val snapshot =
          CyclePredictionEngine.buildSnapshot(
            today = today,
            periods = core.periods,
            logs = core.logs,
            settings = settings,
          )
        val insights =
          PersonalizedInsightsEngine.generate(
            today = today,
            periods = core.periods,
            logs = core.logs,
            snapshot = snapshot,
            settings = settings,
          )

        LunelleUiState(
          isLoading = false,
          settings = settings,
          isUnlocked = effectiveUnlocked,
          today = today,
          periods = core.periods,
          dailyLogsByDay = core.logs.associateBy { it.dateEpochDay },
          cycleSnapshot = snapshot,
          insightsSummary = insights,
          activeTab = nav.activeTab,
          selectedCalendarDate = nav.selectedDate,
          visibleMonthDate = nav.visibleMonth,
          editingLogDate = nav.editingDate,
          statusBannerMessage = nav.banner,
        )
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = LunelleUiState(),
      )

  fun classifyCalendarDate(date: LunelleDate): CalendarDayInfo {
    val state = uiState.value
    val snapshot =
      state.cycleSnapshot
        ?: CyclePredictionEngine.buildSnapshot(today, state.periods, emptyList(), state.settings)
    return CyclePredictionEngine.classifyDate(
      date = date,
      periods = state.periods,
      logsByDay = state.dailyLogsByDay,
      snapshot = snapshot,
      settings = state.settings,
    )
  }

  fun selectTab(tab: MainTab) {
    _activeTab.value = tab
  }

  fun selectCalendarDate(date: LunelleDate) {
    _selectedCalendarDate.value = date
  }

  fun shiftMonth(deltaMonths: Int) {
    _visibleMonthDate.update { it.plusMonths(deltaMonths).withDayOfMonth(1) }
  }

  fun jumpCalendarToToday() {
    _visibleMonthDate.value = today.withDayOfMonth(1)
    _selectedCalendarDate.value = today
  }

  fun openDailyLogEditor(date: LunelleDate = _selectedCalendarDate.value) {
    _editingLogDate.value = date
  }

  fun closeDailyLogEditor() {
    _editingLogDate.value = null
  }

  fun showMessage(message: String) {
    _statusBannerMessage.value = message
  }

  fun clearBanner() {
    _statusBannerMessage.value = null
  }

  fun completeOnboarding(
    cycleLength: Int,
    periodLength: Int,
    lastPeriodStart: LunelleDate?,
    trackingGoal: TrackingGoal,
  ) {
    viewModelScope.launch {
      repository.completeOnboarding(cycleLength, periodLength, lastPeriodStart, trackingGoal)
      _hasInitializedLock.value = true
      _isUnlocked.value = true
    }
  }

  fun togglePeriodToday() {
    val typicalPeriod = uiState.value.settings.typicalPeriodLength
    val wasOnPeriod = uiState.value.cycleSnapshot?.isOnPeriodToday == true
    viewModelScope.launch {
      repository.togglePeriodToday(today, typicalPeriod)
      _statusBannerMessage.value =
        if (wasOnPeriod) "Period end updated" else "Period logged for today"
    }
  }

  fun saveDailyLog(log: DailyLogEntity) {
    val typicalPeriod = uiState.value.settings.typicalPeriodLength
    viewModelScope.launch {
      repository.saveDailyLog(log, typicalPeriod)
      _editingLogDate.value = null
      _statusBannerMessage.value = "Daily log saved"
    }
  }

  fun clearDailyLog(epochDay: Long) {
    val typicalPeriod = uiState.value.settings.typicalPeriodLength
    viewModelScope.launch {
      repository.deleteDailyLog(epochDay, typicalPeriod)
      _editingLogDate.value = null
      _statusBannerMessage.value = "Daily log cleared"
    }
  }

  fun setThemeMode(mode: ThemeMode) {
    viewModelScope.launch { repository.setThemeMode(mode) }
  }

  fun updateCycleDefaults(cycleLength: Int, periodLength: Int, lutealLength: Int) {
    viewModelScope.launch {
      repository.setCycleDefaults(cycleLength, periodLength, lutealLength)
      _statusBannerMessage.value = "Cycle defaults updated"
    }
  }

  fun setHideNotificationContent(hide: Boolean) {
    viewModelScope.launch {
      repository.setHideNotificationContent(hide)
      if (uiState.value.settings.remindersEnabled) {
        ReminderScheduler.scheduleDailyReminder(getApplication(), hide)
      }
    }
  }

  fun setBlockScreenshots(block: Boolean) {
    viewModelScope.launch { repository.setBlockScreenshots(block) }
  }

  fun setRemindersEnabled(enabled: Boolean) {
    viewModelScope.launch {
      repository.setRemindersEnabled(enabled)
      val app = getApplication<Application>()
      if (enabled) {
        ReminderScheduler.scheduleDailyReminder(app, uiState.value.settings.hideNotificationContent)
        _statusBannerMessage.value = "Daily discreet reminder scheduled for 8:00 PM"
      } else {
        ReminderScheduler.cancelDailyReminder(app)
        _statusBannerMessage.value = "Daily reminders turned off"
      }
    }
  }

  fun enablePinLock(pin: String) {
    viewModelScope.launch {
      repository.enablePinLock(pin)
      _hasInitializedLock.value = true
      _isUnlocked.value = true
      _statusBannerMessage.value = "App PIN lock enabled"
    }
  }

  fun disablePinLock() {
    viewModelScope.launch {
      repository.disablePinLock()
      _hasInitializedLock.value = true
      _isUnlocked.value = true
      _statusBannerMessage.value = "App PIN lock disabled"
    }
  }

  fun lockAppNow() {
    if (uiState.value.settings.appLockEnabled) {
      _hasInitializedLock.value = true
      _isUnlocked.value = false
    }
  }

  suspend fun verifyAndUnlock(pin: String): Boolean {
    val ok = repository.verifyPin(pin)
    if (ok) {
      _hasInitializedLock.value = true
      _isUnlocked.value = true
    }
    return ok
  }

  suspend fun buildJsonExport(): String = repository.exportJson(uiState.value.settings)

  suspend fun buildCsvExport(): String = repository.exportCsv()

  fun importData(rawContent: String) {
    viewModelScope.launch {
      try {
        val (periodsCount, logsCount) = repository.importFromText(rawContent)
        _statusBannerMessage.value =
          "Imported $periodsCount cycle periods and $logsCount daily logs"
      } catch (_: Exception) {
        _statusBannerMessage.value = "Could not import file. Please choose a Lunelle JSON or CSV."
      }
    }
  }

  fun deleteAllData() {
    viewModelScope.launch {
      ReminderScheduler.cancelDailyReminder(getApplication())
      repository.deleteAllUserData()
      _activeTab.value = MainTab.HOME
      _editingLogDate.value = null
      _hasInitializedLock.value = true
      _isUnlocked.value = true
      _statusBannerMessage.value = "All local data deleted"
    }
  }
}
