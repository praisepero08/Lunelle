package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.components.LunelleBrandMark
import kotlinx.coroutines.launch

@Composable
fun PinLockScreen(
  onVerifyPin: suspend (String) -> Boolean,
) {
  var enteredPin by remember { mutableStateOf("") }
  var errorText by remember { mutableStateOf<String?>(null) }
  val scope = rememberCoroutineScope()

  fun appendDigit(digit: String) {
    if (enteredPin.length >= 4) return
    errorText = null
    val next = enteredPin + digit
    enteredPin = next
    if (next.length == 4) {
      scope.launch {
        val ok = onVerifyPin(next)
        if (!ok) {
          enteredPin = ""
          errorText = "Incorrect PIN. Try again."
        }
      }
    }
  }

  Column(
    modifier =
      Modifier.fillMaxSize()
        .background(MaterialTheme.colorScheme.background)
        .windowInsetsPadding(WindowInsets.safeDrawing)
        .padding(24.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.Center,
  ) {
    Column(
      modifier = Modifier.widthIn(max = 360.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      LunelleBrandMark(size = 56.dp)
      Spacer(modifier = Modifier.height(16.dp))
      Text(
        text = "Unlock Lunelle",
        style = MaterialTheme.typography.headlineLarge,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Spacer(modifier = Modifier.height(6.dp))
      Text(
        text = "Enter your 4-digit privacy PIN",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )

      Spacer(modifier = Modifier.height(24.dp))
      Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        repeat(4) { idx ->
          val filled = idx < enteredPin.length
          Box(
            modifier =
              Modifier.size(16.dp)
                .clip(CircleShape)
                .background(
                  if (filled) MaterialTheme.colorScheme.primary
                  else MaterialTheme.colorScheme.outline
                )
          )
        }
      }

      Spacer(modifier = Modifier.height(12.dp))
      Text(
        text = errorText ?: "",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.error,
        modifier = Modifier.height(20.dp),
      )

      Spacer(modifier = Modifier.height(20.dp))
      val rows = listOf(listOf("1", "2", "3"), listOf("4", "5", "6"), listOf("7", "8", "9"))
      rows.forEach { row ->
        Row(
          modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
          horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
          row.forEach { digit ->
            PinKeyButton(label = digit, onClick = { appendDigit(digit) })
          }
        }
      }
      Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
      ) {
        Spacer(modifier = Modifier.size(68.dp))
        PinKeyButton(label = "0", onClick = { appendDigit("0") })
        Surface(
          onClick = {
            if (enteredPin.isNotEmpty()) {
              enteredPin = enteredPin.dropLast(1)
              errorText = null
            }
          },
          shape = CircleShape,
          color = MaterialTheme.colorScheme.surfaceVariant,
          modifier = Modifier.size(68.dp).testTag("pin_backspace"),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.Backspace,
              contentDescription = "Backspace",
              tint = MaterialTheme.colorScheme.onSurface,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun PinKeyButton(
  label: String,
  onClick: () -> Unit,
) {
  Surface(
    onClick = onClick,
    shape = CircleShape,
    color = MaterialTheme.colorScheme.surface,
    tonalElevation = 2.dp,
    shadowElevation = 2.dp,
    modifier = Modifier.size(68.dp).testTag("pin_key_$label"),
  ) {
    Box(contentAlignment = Alignment.Center) {
      Text(
        text = label,
        style = MaterialTheme.typography.headlineLarge,
        color = MaterialTheme.colorScheme.onSurface,
      )
    }
  }
}
