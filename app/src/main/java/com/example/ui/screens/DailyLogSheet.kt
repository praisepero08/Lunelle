package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.DailyLogEntity
import com.example.domain.CervicalMucusType
import com.example.domain.FlowLevel
import com.example.domain.LunelleDate
import com.example.domain.MoodType
import com.example.domain.SymptomType

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DailyLogSheet(
  date: LunelleDate,
  existingLog: DailyLogEntity?,
  onDismiss: () -> Unit,
  onSave: (DailyLogEntity) -> Unit,
  onClear: (Long) -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  val haptics = LocalHapticFeedback.current

  var flow by remember(date, existingLog) { mutableStateOf(existingLog?.flow ?: FlowLevel.NONE) }
  var moods by remember(date, existingLog) {
    mutableStateOf(existingLog?.moods?.toSet() ?: emptySet())
  }
  var symptoms by remember(date, existingLog) {
    mutableStateOf(existingLog?.symptoms?.toSet() ?: emptySet())
  }
  var mucus by remember(date, existingLog) {
    mutableStateOf(existingLog?.cervicalMucus ?: CervicalMucusType.NONE)
  }
  var bbtText by remember(date, existingLog) {
    mutableStateOf(existingLog?.bbtCelsius?.toString() ?: "")
  }
  var sleepText by remember(date, existingLog) {
    mutableStateOf(existingLog?.sleepHours?.toString() ?: "")
  }
  var notes by remember(date, existingLog) { mutableStateOf(existingLog?.notes ?: "") }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    containerColor = MaterialTheme.colorScheme.surface,
  ) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .navigationBarsPadding()
          .padding(horizontal = 20.dp)
          .padding(bottom = 20.dp)
          .verticalScroll(rememberScrollState()),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      // Header
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column {
          Text(
            text = "Daily Log",
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = date.formatShortDayDate(),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        IconButton(
          onClick = { onClear(date.epochDay) },
          modifier = Modifier.size(48.dp).testTag("daily_log_clear_button"),
        ) {
          Icon(
            imageVector = Icons.Filled.DeleteOutline,
            contentDescription = stringResource(R.string.content_desc_clear_log),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      // Period Flow
      SectionLabel("Period flow")
      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        FlowLevel.entries.forEach { level ->
          SelectableChip(
            label = level.label,
            selected = flow == level,
            selectedBg = MaterialTheme.colorScheme.primaryContainer,
            selectedBorder = MaterialTheme.colorScheme.primary,
            selectedText = MaterialTheme.colorScheme.onPrimaryContainer,
            testTag = "flow_chip_${level.name.lowercase()}",
            onClick = { flow = level },
          )
        }
      }

      // Mood
      SectionLabel("Mood")
      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        MoodType.entries.forEach { mood ->
          val selected = mood in moods
          SelectableChip(
            label = mood.label,
            selected = selected,
            selectedBg = MaterialTheme.colorScheme.secondaryContainer,
            selectedBorder = MaterialTheme.colorScheme.secondary,
            selectedText = MaterialTheme.colorScheme.onSecondaryContainer,
            testTag = "mood_chip_${mood.name.lowercase()}",
            onClick = {
              moods = if (selected) moods - mood else moods + mood
            },
          )
        }
      }

      // Symptoms
      SectionLabel("Symptoms")
      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        SymptomType.entries.forEach { sym ->
          val selected = sym in symptoms
          SelectableChip(
            label = sym.label,
            selected = selected,
            selectedBg = MaterialTheme.colorScheme.primaryContainer,
            selectedBorder = MaterialTheme.colorScheme.primary,
            selectedText = MaterialTheme.colorScheme.onPrimaryContainer,
            testTag = "symptom_chip_${sym.name.lowercase()}",
            onClick = {
              symptoms = if (selected) symptoms - sym else symptoms + sym
            },
          )
        }
      }

      // Cervical Mucus (optional fertility cue)
      SectionLabel("Cervical mucus")
      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        CervicalMucusType.entries.filter { it != CervicalMucusType.NONE }.forEach { type ->
          val selected = mucus == type
          SelectableChip(
            label = type.label,
            selected = selected,
            selectedBg = MaterialTheme.colorScheme.tertiaryContainer,
            selectedBorder = MaterialTheme.colorScheme.tertiary,
            selectedText = MaterialTheme.colorScheme.onTertiaryContainer,
            testTag = "mucus_chip_${type.name.lowercase()}",
            onClick = {
              mucus = if (selected) CervicalMucusType.NONE else type
            },
          )
        }
      }

      // BBT and Sleep inputs
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        OutlinedTextField(
          value = bbtText,
          onValueChange = { input ->
            if (input.length <= 5 && input.all { it.isDigit() || it == '.' }) {
              bbtText = input
            }
          },
          label = { Text("BBT (°C)") },
          placeholder = { Text("36.5") },
          singleLine = true,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.weight(1f).testTag("daily_log_bbt_input"),
        )
        OutlinedTextField(
          value = sleepText,
          onValueChange = { input ->
            if (input.length <= 4 && input.all { it.isDigit() || it == '.' }) {
              sleepText = input
            }
          },
          label = { Text("Sleep (hrs)") },
          placeholder = { Text("7.5") },
          singleLine = true,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.weight(1f).testTag("daily_log_sleep_input"),
        )
      }

      // Notes
      OutlinedTextField(
        value = notes,
        onValueChange = { notes = it },
        label = { Text("Notes") },
        placeholder = { Text("Anything else you noticed today...") },
        minLines = 2,
        maxLines = 4,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth().testTag("daily_log_notes_input"),
      )

      Spacer(modifier = Modifier.height(4.dp))

      // Sticky Cancel / Save buttons
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        OutlinedButton(
          onClick = onDismiss,
          shape = RoundedCornerShape(999.dp),
          modifier = Modifier.weight(1f).height(50.dp).testTag("daily_log_cancel_button"),
        ) {
          Text("Cancel", style = MaterialTheme.typography.labelLarge)
        }
        Button(
          onClick = {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            val parsedBbt = bbtText.toDoubleOrNull()?.takeIf { it in 34.0..42.0 }
            val parsedSleep = sleepText.toDoubleOrNull()?.takeIf { it in 0.0..24.0 }
            onSave(
              DailyLogEntity(
                dateEpochDay = date.epochDay,
                flow = flow,
                moods = moods.toList(),
                symptoms = symptoms.toList(),
                cervicalMucus = mucus,
                bbtCelsius = parsedBbt,
                sleepHours = parsedSleep,
                notes = notes.trim(),
              )
            )
          },
          shape = RoundedCornerShape(999.dp),
          colors =
            ButtonDefaults.buttonColors(
              containerColor = MaterialTheme.colorScheme.primary,
              contentColor = MaterialTheme.colorScheme.onPrimary,
            ),
          modifier = Modifier.weight(1f).height(50.dp).testTag("daily_log_save_button"),
        ) {
          Text("Save", style = MaterialTheme.typography.labelLarge)
        }
      }
    }
  }
}

@Composable
private fun SectionLabel(text: String) {
  Text(
    text = text,
    style = MaterialTheme.typography.titleSmall,
    color = MaterialTheme.colorScheme.onSurface,
  )
}

@Composable
private fun SelectableChip(
  label: String,
  selected: Boolean,
  selectedBg: Color,
  selectedBorder: Color,
  selectedText: Color,
  testTag: String,
  onClick: () -> Unit,
) {
  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(999.dp),
    color = if (selected) selectedBg else MaterialTheme.colorScheme.surface,
    border =
      BorderStroke(
        width = if (selected) 1.5.dp else 1.dp,
        color = if (selected) selectedBorder else MaterialTheme.colorScheme.outline,
      ),
    modifier = Modifier.height(42.dp).testTag(testTag),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 14.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
      if (selected) {
        Icon(
          imageVector = Icons.Filled.Check,
          contentDescription = null,
          tint = selectedText,
          modifier = Modifier.size(14.dp),
        )
      }
      Text(
        text = label,
        style = MaterialTheme.typography.bodySmall,
        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
        color = if (selected) selectedText else MaterialTheme.colorScheme.onSurface,
      )
    }
  }
}
