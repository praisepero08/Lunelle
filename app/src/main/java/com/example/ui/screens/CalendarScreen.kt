package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Today
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.CalendarDayInfo
import com.example.domain.CalendarDayState
import com.example.domain.FlowLevel
import com.example.domain.LunelleDate
import com.example.ui.components.LunelleCard
import com.example.ui.theme.LocalLunelleColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CalendarScreen(
  today: LunelleDate,
  visibleMonthStart: LunelleDate,
  selectedDate: LunelleDate,
  classifyDate: (LunelleDate) -> CalendarDayInfo,
  onSelectDate: (LunelleDate) -> Unit,
  onShiftMonth: (Int) -> Unit,
  onJumpToday: () -> Unit,
  onOpenLogForSelected: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val extendedColors = LocalLunelleColors.current
  val selectedInfo = classifyDate(selectedDate)

  val daysInMonth = visibleMonthStart.lengthOfMonth()
  // 1 = Mon .. 7 = Sun -> leading blanks 0..6
  val leadingBlanks = visibleMonthStart.dayOfWeek - 1
  val totalCells = ((leadingBlanks + daysInMonth + 6) / 7) * 7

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
        // Month navigation header
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = Icons.Filled.CalendarMonth,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(22.dp),
            )
            Text(
              text = visibleMonthStart.formatMonthYear(),
              style = MaterialTheme.typography.headlineLarge,
              color = MaterialTheme.colorScheme.onSurface,
            )
          }

          Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
              onClick = { onShiftMonth(-1) },
              modifier = Modifier.size(48.dp).testTag("calendar_prev_month"),
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                contentDescription = stringResource(R.string.content_desc_prev_month),
                tint = MaterialTheme.colorScheme.onSurface,
              )
            }
            IconButton(
              onClick = { onShiftMonth(1) },
              modifier = Modifier.size(48.dp).testTag("calendar_next_month"),
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = stringResource(R.string.content_desc_next_month),
                tint = MaterialTheme.colorScheme.onSurface,
              )
            }
            IconButton(
              onClick = onJumpToday,
              modifier = Modifier.size(48.dp).testTag("calendar_today_button"),
            ) {
              Icon(
                imageVector = Icons.Filled.Today,
                contentDescription = stringResource(R.string.content_desc_today),
                tint = MaterialTheme.colorScheme.primary,
              )
            }
          }
        }

        // Calendar grid card
        LunelleCard(modifier = Modifier.fillMaxWidth()) {
          val weekdays = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
          Row(modifier = Modifier.fillMaxWidth()) {
            weekdays.forEach { day ->
              Text(
                text = day,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f),
              )
            }
          }
          Spacer(modifier = Modifier.height(10.dp))

          val weeks = totalCells / 7
          for (week in 0 until weeks) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              for (col in 0 until 7) {
                val cellIndex = week * 7 + col
                val dayNum = cellIndex - leadingBlanks + 1
                if (dayNum in 1..daysInMonth) {
                  val cellDate = visibleMonthStart.withDayOfMonth(dayNum)
                  val info = classifyDate(cellDate)
                  CalendarDayCell(
                    dayNum = dayNum,
                    info = info,
                    isToday = cellDate == today,
                    isSelected = cellDate == selectedDate,
                    lutealContainer = extendedColors.lutealContainer,
                    onLutealContainer = extendedColors.onLutealContainer,
                    onClick = { onSelectDate(cellDate) },
                    modifier = Modifier.weight(1f),
                  )
                } else {
                  Spacer(modifier = Modifier.weight(1f).aspectRatio(1f))
                }
              }
            }
          }

          Spacer(modifier = Modifier.height(14.dp))

          // Legend with color + shape/icon
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            LegendItem("Period", MaterialTheme.colorScheme.primary, isDashed = false)
            LegendItem("Predicted", MaterialTheme.colorScheme.primaryContainer, isDashed = true)
            LegendItem("Fertile", MaterialTheme.colorScheme.tertiary, isDashed = false)
            LegendItem("Ovulation", MaterialTheme.colorScheme.secondary, isDashed = false)
            LegendItem("Luteal", extendedColors.lutealAmber, isDashed = false)
          }
        }

        // Selected Day Summary Card
        LunelleCard(modifier = Modifier.fillMaxWidth()) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = selectedDate.formatMonthDayYear(),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
              )
              val phaseDesc =
                buildString {
                  selectedInfo.cycleDay?.let { append("Cycle Day $it • ") }
                  append(
                    when (selectedInfo.state) {
                      CalendarDayState.LOGGED_PERIOD -> "Period logged"
                      CalendarDayState.PREDICTED_PERIOD -> "Predicted period"
                      CalendarDayState.OVULATION -> "Estimated ovulation"
                      CalendarDayState.FERTILE -> "Fertile window"
                      CalendarDayState.LUTEAL -> "Luteal phase"
                      CalendarDayState.FOLLICULAR -> "Follicular phase"
                    }
                  )
                }
              Text(
                text = phaseDesc,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }

            Button(
              onClick = onOpenLogForSelected,
              shape = RoundedCornerShape(999.dp),
              colors =
                ButtonDefaults.buttonColors(
                  containerColor = MaterialTheme.colorScheme.primary,
                  contentColor = MaterialTheme.colorScheme.onPrimary,
                ),
              modifier = Modifier.height(48.dp).testTag("calendar_edit_log_button"),
            ) {
              Icon(
                imageVector = if (selectedInfo.hasDailyLog) Icons.Filled.Edit else Icons.Filled.Add,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = if (selectedInfo.hasDailyLog) "Edit log" else "Add log",
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
              )
            }
          }

          val log = selectedInfo.log
          if (log != null && log.hasAnyContent()) {
            Spacer(modifier = Modifier.height(12.dp))
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              if (log.flow != FlowLevel.NONE) {
                SmallSummaryPill("Flow: ${log.flow.label}", MaterialTheme.colorScheme.primaryContainer)
              }
              log.moods.forEach { mood ->
                SmallSummaryPill(mood.label, MaterialTheme.colorScheme.secondaryContainer)
              }
              log.symptoms.forEach { sym ->
                SmallSummaryPill(sym.label, MaterialTheme.colorScheme.surfaceVariant)
              }
              log.bbtCelsius?.let { bbt ->
                SmallSummaryPill("BBT ${bbt}°C", MaterialTheme.colorScheme.tertiaryContainer)
              }
              log.sleepHours?.let { sleep ->
                SmallSummaryPill("Sleep ${sleep}h", MaterialTheme.colorScheme.tertiaryContainer)
              }
            }
            if (log.notes.isNotBlank()) {
              Spacer(modifier = Modifier.height(8.dp))
              Text(
                text = log.notes,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }

        Spacer(modifier = Modifier.height(12.dp))
      }
    }
  }
}

@Composable
private fun CalendarDayCell(
  dayNum: Int,
  info: CalendarDayInfo,
  isToday: Boolean,
  isSelected: Boolean,
  lutealContainer: Color,
  onLutealContainer: Color,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val bgColor =
    when (info.state) {
      CalendarDayState.LOGGED_PERIOD -> MaterialTheme.colorScheme.primary
      CalendarDayState.PREDICTED_PERIOD -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
      CalendarDayState.OVULATION -> MaterialTheme.colorScheme.secondary
      CalendarDayState.FERTILE -> MaterialTheme.colorScheme.tertiaryContainer
      CalendarDayState.LUTEAL -> lutealContainer.copy(alpha = 0.85f)
      CalendarDayState.FOLLICULAR -> Color.Transparent
    }

  val textColor =
    when (info.state) {
      CalendarDayState.LOGGED_PERIOD -> MaterialTheme.colorScheme.onPrimary
      CalendarDayState.PREDICTED_PERIOD -> MaterialTheme.colorScheme.onPrimaryContainer
      CalendarDayState.OVULATION -> MaterialTheme.colorScheme.onSecondary
      CalendarDayState.FERTILE -> MaterialTheme.colorScheme.onTertiaryContainer
      CalendarDayState.LUTEAL -> onLutealContainer
      CalendarDayState.FOLLICULAR -> MaterialTheme.colorScheme.onSurface
    }

  val primaryColor = MaterialTheme.colorScheme.primary
  val selectedBorderColor = MaterialTheme.colorScheme.onSurface

  Box(
    modifier =
      modifier
        .aspectRatio(1f)
        .clip(CircleShape)
        .clickable(onClick = onClick)
        .testTag("calendar_day_$dayNum"),
    contentAlignment = Alignment.Center,
  ) {
    // Circle background
    Box(
      modifier =
        Modifier.fillMaxSize(0.86f)
          .clip(CircleShape)
          .background(bgColor)
          .then(
            if (isSelected) {
              Modifier.border(2.dp, selectedBorderColor, CircleShape)
            } else if (isToday) {
              Modifier.border(1.5.dp, MaterialTheme.colorScheme.primary, CircleShape)
            } else {
              Modifier
            }
          ),
      contentAlignment = Alignment.Center,
    ) {
      if (info.state == CalendarDayState.PREDICTED_PERIOD && !isSelected) {
        Canvas(modifier = Modifier.fillMaxSize()) {
          drawCircle(
            color = primaryColor,
            style =
              Stroke(
                width = 1.5.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f)),
              ),
          )
        }
      }

      Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
          text = dayNum.toString(),
          style = MaterialTheme.typography.bodySmall,
          fontWeight = if (isToday || isSelected) FontWeight.SemiBold else FontWeight.Medium,
          color = textColor,
        )
        if (info.state == CalendarDayState.OVULATION) {
          Icon(
            imageVector = Icons.Filled.AutoAwesome,
            contentDescription = "Ovulation",
            tint = textColor,
            modifier = Modifier.size(8.dp),
          )
        } else if (info.state == CalendarDayState.LOGGED_PERIOD) {
          Icon(
            imageVector = Icons.Filled.WaterDrop,
            contentDescription = "Period",
            tint = textColor.copy(alpha = 0.85f),
            modifier = Modifier.size(7.dp),
          )
        } else if (info.hasDailyLog) {
          Box(
            modifier =
              Modifier.size(4.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary)
          )
        }
      }
    }
  }
}

@Composable
private fun LegendItem(label: String, color: Color, isDashed: Boolean) {
  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(5.dp),
  ) {
    Box(
      modifier =
        Modifier.size(10.dp)
          .clip(CircleShape)
          .background(color)
          .then(
            if (isDashed) Modifier.border(1.dp, MaterialTheme.colorScheme.primary, CircleShape)
            else Modifier
          )
    )
    Text(
      text = label,
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
  }
}

@Composable
private fun SmallSummaryPill(text: String, bg: Color) {
  Surface(shape = RoundedCornerShape(999.dp), color = bg) {
    Text(
      text = text,
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.colorScheme.onSurface,
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
    )
  }
}
