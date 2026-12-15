package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.ThemeMode
import com.example.domain.TrackingGoal
import java.security.MessageDigest
import java.security.SecureRandom
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.lunelleDataStore by preferencesDataStore(name = "lunelle_settings")

data class UserSettings(
  val onboardingCompleted: Boolean = false,
  val typicalCycleLength: Int = 28,
  val typicalPeriodLength: Int = 5,
  val typicalLutealLength: Int = 14,
  val trackingGoal: TrackingGoal = TrackingGoal.TRACK_CYCLE,
  val themeMode: ThemeMode = ThemeMode.SYSTEM,
  val appLockEnabled: Boolean = false,
  val hasPinSet: Boolean = false,
  val hideNotificationContent: Boolean = true,
  val blockScreenshots: Boolean = false,
  val remindersEnabled: Boolean = false,
)

class LunellePreferences(private val context: Context) {

  private object Keys {
    val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
    val TYPICAL_CYCLE_LENGTH = intPreferencesKey("typical_cycle_length")
    val TYPICAL_PERIOD_LENGTH = intPreferencesKey("typical_period_length")
    val TYPICAL_LUTEAL_LENGTH = intPreferencesKey("typical_luteal_length")
    val TRACKING_GOAL = stringPreferencesKey("tracking_goal")
    val THEME_MODE = stringPreferencesKey("theme_mode")
    val APP_LOCK_ENABLED = booleanPreferencesKey("app_lock_enabled")
    val PIN_HASH = stringPreferencesKey("pin_hash")
    val PIN_SALT = stringPreferencesKey("pin_salt")
    val HIDE_NOTIFICATION_CONTENT = booleanPreferencesKey("hide_notification_content")
    val BLOCK_SCREENSHOTS = booleanPreferencesKey("block_screenshots")
    val REMINDERS_ENABLED = booleanPreferencesKey("reminders_enabled")
  }

  val settingsFlow: Flow<UserSettings> =
    context.lunelleDataStore.data.map { prefs ->
      UserSettings(
        onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
        typicalCycleLength = (prefs[Keys.TYPICAL_CYCLE_LENGTH] ?: 28).coerceIn(21, 45),
        typicalPeriodLength = (prefs[Keys.TYPICAL_PERIOD_LENGTH] ?: 5).coerceIn(2, 10),
        typicalLutealLength = (prefs[Keys.TYPICAL_LUTEAL_LENGTH] ?: 14).coerceIn(10, 17),
        trackingGoal =
          prefs[Keys.TRACKING_GOAL]?.let { name ->
            TrackingGoal.entries.firstOrNull { it.name == name }
          } ?: TrackingGoal.TRACK_CYCLE,
        themeMode =
          prefs[Keys.THEME_MODE]?.let { name ->
            ThemeMode.entries.firstOrNull { it.name == name }
          } ?: ThemeMode.SYSTEM,
        appLockEnabled = prefs[Keys.APP_LOCK_ENABLED] ?: false,
        hasPinSet = !prefs[Keys.PIN_HASH].isNullOrBlank(),
        hideNotificationContent = prefs[Keys.HIDE_NOTIFICATION_CONTENT] ?: true,
        blockScreenshots = prefs[Keys.BLOCK_SCREENSHOTS] ?: false,
        remindersEnabled = prefs[Keys.REMINDERS_ENABLED] ?: false,
      )
    }

  suspend fun completeOnboarding(
    typicalCycleLength: Int,
    typicalPeriodLength: Int,
    trackingGoal: TrackingGoal,
  ) {
    context.lunelleDataStore.edit { prefs ->
      prefs[Keys.ONBOARDING_COMPLETED] = true
      prefs[Keys.TYPICAL_CYCLE_LENGTH] = typicalCycleLength.coerceIn(21, 45)
      prefs[Keys.TYPICAL_PERIOD_LENGTH] = typicalPeriodLength.coerceIn(2, 10)
      prefs[Keys.TRACKING_GOAL] = trackingGoal.name
    }
  }

  suspend fun setThemeMode(mode: ThemeMode) {
    context.lunelleDataStore.edit { it[Keys.THEME_MODE] = mode.name }
  }

  suspend fun setCycleDefaults(cycleLength: Int, periodLength: Int, lutealLength: Int) {
    context.lunelleDataStore.edit { prefs ->
      prefs[Keys.TYPICAL_CYCLE_LENGTH] = cycleLength.coerceIn(21, 45)
      prefs[Keys.TYPICAL_PERIOD_LENGTH] = periodLength.coerceIn(2, 10)
      prefs[Keys.TYPICAL_LUTEAL_LENGTH] = lutealLength.coerceIn(10, 17)
    }
  }

  suspend fun setHideNotificationContent(hide: Boolean) {
    context.lunelleDataStore.edit { it[Keys.HIDE_NOTIFICATION_CONTENT] = hide }
  }

  suspend fun setBlockScreenshots(block: Boolean) {
    context.lunelleDataStore.edit { it[Keys.BLOCK_SCREENSHOTS] = block }
  }

  suspend fun setRemindersEnabled(enabled: Boolean) {
    context.lunelleDataStore.edit { it[Keys.REMINDERS_ENABLED] = enabled }
  }

  suspend fun enablePinLock(pin: String) {
    val saltBytes = ByteArray(16)
    SecureRandom().nextBytes(saltBytes)
    val saltHex = saltBytes.joinToString("") { "%02x".format(it) }
    val hash = hashPin(pin, saltHex)
    context.lunelleDataStore.edit { prefs ->
      prefs[Keys.PIN_SALT] = saltHex
      prefs[Keys.PIN_HASH] = hash
      prefs[Keys.APP_LOCK_ENABLED] = true
    }
  }

  suspend fun disablePinLock() {
    context.lunelleDataStore.edit { prefs ->
      prefs[Keys.APP_LOCK_ENABLED] = false
      prefs.remove(Keys.PIN_HASH)
      prefs.remove(Keys.PIN_SALT)
    }
  }

  suspend fun verifyPin(pin: String): Boolean {
    var result = false
    context.lunelleDataStore.edit { prefs ->
      val salt = prefs[Keys.PIN_SALT]
      val expected = prefs[Keys.PIN_HASH]
      if (!salt.isNullOrBlank() && !expected.isNullOrBlank()) {
        result = hashPin(pin, salt) == expected
      }
    }
    return result
  }

  suspend fun clearAll() {
    context.lunelleDataStore.edit { it.clear() }
  }

  private fun hashPin(pin: String, saltHex: String): String {
    val digest = MessageDigest.getInstance("SHA-256")
    val bytes = digest.digest("$saltHex:$pin".toByteArray(Charsets.UTF_8))
    return bytes.joinToString("") { "%02x".format(it) }
  }
}
