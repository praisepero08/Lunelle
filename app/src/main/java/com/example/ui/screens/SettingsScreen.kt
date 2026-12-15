package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.local.UserSettings
import com.example.domain.LunelleDate
import com.example.domain.ThemeMode
import com.example.ui.components.LunelleCard
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
  settings: UserSettings,
  onSetThemeMode: (ThemeMode) -> Unit,
  onUpdateCycleDefaults: (Int, Int, Int) -> Unit,
  onEnablePinLock: (String) -> Unit,
  onDisablePinLock: () -> Unit,
  onSetHideNotificationContent: (Boolean) -> Unit,
  onSetBlockScreenshots: (Boolean) -> Unit,
  onSetRemindersEnabled: (Boolean) -> Unit,
  onGenerateJsonExport: suspend () -> String,
  onGenerateCsvExport: suspend () -> String,
  onImportContent: (String) -> Unit,
  onDeleteAllData: () -> Unit,
  onShowMessage: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()

  var showPinSetupDialog by remember { mutableStateOf(false) }
  var showCycleDefaultsDialog by remember { mutableStateOf(false) }
  var showDeleteConfirmDialog by remember { mutableStateOf(false) }

  // Zero-permission Storage Access Framework launchers
  val exportJsonLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
      if (uri != null) {
        scope.launch {
          runCatching {
            val content = onGenerateJsonExport()
            context.contentResolver.openOutputStream(uri)?.use { out ->
              out.write(content.toByteArray(Charsets.UTF_8))
            }
          }.onSuccess { onShowMessage("Exported JSON backup") }
            .onFailure { onShowMessage("Could not save JSON file") }
        }
      }
    }

  val exportCsvLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
      if (uri != null) {
        scope.launch {
          runCatching {
            val content = onGenerateCsvExport()
            context.contentResolver.openOutputStream(uri)?.use { out ->
              out.write(content.toByteArray(Charsets.UTF_8))
            }
          }.onSuccess { onShowMessage("Exported CSV spreadsheet") }
            .onFailure { onShowMessage("Could not save CSV file") }
        }
      }
    }

  val importLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
      if (uri != null) {
        scope.launch {
          runCatching {
            context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
          }.onSuccess { raw ->
            if (!raw.isNullOrBlank()) onImportContent(raw)
          }.onFailure { onShowMessage("Could not read selected file") }
        }
      }
    }

  val notificationPermissionLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
      if (granted) {
        onSetRemindersEnabled(true)
      } else {
        onSetRemindersEnabled(false)
        onShowMessage("Notification permission declined; reminders remain off")
      }
    }

  LazyColumn(
    modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    item {
      Column(
        modifier = Modifier.fillMaxWidth().widthIn(max = 600.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        Text(
          text = "Settings",
          style = MaterialTheme.typography.headlineLarge,
          color = MaterialTheme.colorScheme.onSurface,
        )

        // Appearance card
        LunelleCard(modifier = Modifier.fillMaxWidth()) {
          SectionTitle(Icons.Filled.Palette, "Appearance")
          Spacer(modifier = Modifier.height(12.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            ThemeMode.entries.forEach { mode ->
              val selected = settings.themeMode == mode
              Surface(
                onClick = { onSetThemeMode(mode) },
                shape = RoundedCornerShape(999.dp),
                color =
                  if (selected) MaterialTheme.colorScheme.primaryContainer
                  else MaterialTheme.colorScheme.surfaceVariant,
                border =
                  if (selected) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
                  else BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.weight(1f).height(44.dp).testTag("theme_${mode.name.lowercase()}"),
              ) {
                Box(contentAlignment = Alignment.Center) {
                  Text(
                    text = mode.label,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    color =
                      if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                      else MaterialTheme.colorScheme.onSurface,
                  )
                }
              }
            }
          }
        }

        // Cycle defaults & reminders
        LunelleCard(modifier = Modifier.fillMaxWidth()) {
          SectionTitle(Icons.Filled.Tune, "Cycle & reminders")
          Spacer(modifier = Modifier.height(10.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "Baseline cycle lengths",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
              )
              Text(
                text =
                  "${settings.typicalCycleLength}d cycle • ${settings.typicalPeriodLength}d period • ${settings.typicalLutealLength}d luteal",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            OutlinedButton(
              onClick = { showCycleDefaultsDialog = true },
              shape = RoundedCornerShape(999.dp),
              modifier = Modifier.height(44.dp).testTag("edit_cycle_defaults_button"),
            ) {
              Text("Edit")
            }
          }

          Spacer(modifier = Modifier.height(12.dp))
          SettingsSwitchRow(
            title = "Daily discreet reminder",
            subtitle = "Gentle 8:00 PM on-device check-in notification",
            checked = settings.remindersEnabled,
            testTag = "switch_reminders",
            onCheckedChange = { enable ->
              if (enable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val hasPerm =
                  ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS,
                  ) == PackageManager.PERMISSION_GRANTED
                if (hasPerm) {
                  onSetRemindersEnabled(true)
                } else {
                  notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
              } else {
                onSetRemindersEnabled(enable)
              }
            },
          )
        }

        // Privacy & security
        LunelleCard(modifier = Modifier.fillMaxWidth()) {
          SectionTitle(Icons.Filled.Lock, "Privacy & security")
          Spacer(modifier = Modifier.height(10.dp))

          SettingsSwitchRow(
            title = "App lock (PIN)",
            subtitle = "Require 4-digit PIN on launch & lock button",
            checked = settings.appLockEnabled,
            testTag = "switch_app_lock",
            onCheckedChange = { enable ->
              if (enable) {
                showPinSetupDialog = true
              } else {
                onDisablePinLock()
              }
            },
          )
          Spacer(modifier = Modifier.height(10.dp))
          SettingsSwitchRow(
            title = "Hide notification content",
            subtitle = "Show generic text on lock screen",
            checked = settings.hideNotificationContent,
            testTag = "switch_hide_notification",
            onCheckedChange = onSetHideNotificationContent,
          )
          Spacer(modifier = Modifier.height(10.dp))
          SettingsSwitchRow(
            title = "Block screenshots",
            subtitle = "Enable FLAG_SECURE window protection",
            checked = settings.blockScreenshots,
            testTag = "switch_block_screenshots",
            onCheckedChange = onSetBlockScreenshots,
          )
        }

        // Your data (Export / Import / Delete)
        LunelleCard(modifier = Modifier.fillMaxWidth()) {
          SectionTitle(Icons.Filled.Download, "Your data")
          Spacer(modifier = Modifier.height(12.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            OutlinedButton(
              onClick = {
                exportJsonLauncher.launch("lunelle_backup_${LunelleDate.today().toIsoString()}.json")
              },
              shape = RoundedCornerShape(999.dp),
              modifier = Modifier.weight(1f).height(48.dp).testTag("export_json_button"),
            ) {
              Text("Export JSON", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
            }
            OutlinedButton(
              onClick = {
                exportCsvLauncher.launch("lunelle_logs_${LunelleDate.today().toIsoString()}.csv")
              },
              shape = RoundedCornerShape(999.dp),
              modifier = Modifier.weight(1f).height(48.dp).testTag("export_csv_button"),
            ) {
              Text("Export CSV", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
            }
          }
          Spacer(modifier = Modifier.height(10.dp))
          OutlinedButton(
            onClick = {
              importLauncher.launch(arrayOf("application/json", "text/csv", "text/comma-separated-values", "text/plain"))
            },
            shape = RoundedCornerShape(999.dp),
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("import_data_button"),
          ) {
            Icon(
              imageVector = Icons.Filled.UploadFile,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text("Import JSON or CSV", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
          }
          Spacer(modifier = Modifier.height(10.dp))
          Button(
            onClick = { showDeleteConfirmDialog = true },
            shape = RoundedCornerShape(999.dp),
            colors =
              ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.error,
                contentColor = MaterialTheme.colorScheme.onError,
              ),
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("delete_all_data_button"),
          ) {
            Text("Delete all my data", style = MaterialTheme.typography.labelLarge)
          }
        }

        // Offline Verification & Medical Notice
        LunelleCard(
          modifier = Modifier.fillMaxWidth(),
          containerColor = MaterialTheme.colorScheme.surfaceVariant,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = Icons.Filled.Shield,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.tertiary,
              modifier = Modifier.size(18.dp),
            )
            Text(
              text = "100% offline • Zero internet permission",
              style = MaterialTheme.typography.titleSmall,
              color = MaterialTheme.colorScheme.onSurface,
            )
          }
          Spacer(modifier = Modifier.height(6.dp))
          Text(
            text = stringResource(R.string.medical_disclaimer),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }

        Spacer(modifier = Modifier.height(12.dp))
      }
    }
  }

  if (showPinSetupDialog) {
    PinSetupDialog(
      onDismiss = { showPinSetupDialog = false },
      onConfirmPin = { pin ->
        showPinSetupDialog = false
        onEnablePinLock(pin)
      },
    )
  }

  if (showCycleDefaultsDialog) {
    CycleDefaultsDialog(
      initialCycle = settings.typicalCycleLength,
      initialPeriod = settings.typicalPeriodLength,
      initialLuteal = settings.typicalLutealLength,
      onDismiss = { showCycleDefaultsDialog = false },
      onSave = { c, p, l ->
        showCycleDefaultsDialog = false
        onUpdateCycleDefaults(c, p, l)
      },
    )
  }

  if (showDeleteConfirmDialog) {
    AlertDialog(
      onDismissRequest = { showDeleteConfirmDialog = false },
      title = { Text("Delete all local data?") },
      text = {
        Text(
          "This permanently deletes all logged periods, symptoms, notes, and privacy settings stored on this phone."
        )
      },
      confirmButton = {
        Button(
          onClick = {
            showDeleteConfirmDialog = false
            onDeleteAllData()
          },
          colors =
            ButtonDefaults.buttonColors(
              containerColor = MaterialTheme.colorScheme.error,
              contentColor = MaterialTheme.colorScheme.onError,
            ),
        ) {
          Text("Delete all")
        }
      },
      dismissButton = {
        TextButton(onClick = { showDeleteConfirmDialog = false }) { Text("Cancel") }
      },
    )
  }
}

@Composable
private fun SectionTitle(icon: ImageVector, title: String) {
  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Icon(
      imageVector = icon,
      contentDescription = null,
      tint = MaterialTheme.colorScheme.primary,
      modifier = Modifier.size(20.dp),
    )
    Text(
      text = title,
      style = MaterialTheme.typography.titleMedium,
      color = MaterialTheme.colorScheme.onSurface,
    )
  }
}

@Composable
private fun SettingsSwitchRow(
  title: String,
  subtitle: String,
  checked: Boolean,
  testTag: String,
  onCheckedChange: (Boolean) -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
      Text(
        text = title,
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
    Switch(
      checked = checked,
      onCheckedChange = onCheckedChange,
      modifier = Modifier.testTag(testTag),
    )
  }
}

@Composable
private fun PinSetupDialog(
  onDismiss: () -> Unit,
  onConfirmPin: (String) -> Unit,
) {
  var pin by remember { mutableStateOf("") }
  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Set 4-digit PIN") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Your PIN is salted and hashed locally on your phone.")
        OutlinedTextField(
          value = pin,
          onValueChange = { if (it.length <= 4 && it.all(Char::isDigit)) pin = it },
          label = { Text("4-digit PIN") },
          singleLine = true,
          visualTransformation = PasswordVisualTransformation(),
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
        )
      }
    },
    confirmButton = {
      Button(
        onClick = { onConfirmPin(pin) },
        enabled = pin.length == 4,
      ) {
        Text("Enable lock")
      }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
  )
}

@Composable
private fun CycleDefaultsDialog(
  initialCycle: Int,
  initialPeriod: Int,
  initialLuteal: Int,
  onDismiss: () -> Unit,
  onSave: (Int, Int, Int) -> Unit,
) {
  var cycle by remember { mutableIntStateOf(initialCycle) }
  var period by remember { mutableIntStateOf(initialPeriod) }
  var luteal by remember { mutableIntStateOf(initialLuteal) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Cycle defaults") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SmallStepper("Cycle length", "$cycle days", { if (cycle > 21) cycle-- }, { if (cycle < 45) cycle++ })
        SmallStepper("Period duration", "$period days", { if (period > 2) period-- }, { if (period < 10) period++ })
        SmallStepper("Luteal phase", "$luteal days", { if (luteal > 10) luteal-- }, { if (luteal < 17) luteal++ })
      }
    },
    confirmButton = {
      Button(onClick = { onSave(cycle, period, luteal) }) { Text("Save") }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
  )
}

@Composable
private fun SmallStepper(
  label: String,
  valueText: String,
  onMinus: () -> Unit,
  onPlus: () -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Column {
      Text(label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
      Text(valueText, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      OutlinedButton(onClick = onMinus, modifier = Modifier.height(40.dp)) { Text("-") }
      OutlinedButton(onClick = onPlus, modifier = Modifier.height(40.dp)) { Text("+") }
    }
  }
}
