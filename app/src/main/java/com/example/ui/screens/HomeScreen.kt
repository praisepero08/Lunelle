package com.example.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Mood
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.DailyLogEntity
import com.example.domain.CyclePhase
import com.example.domain.CycleSnapshot
import com.example.domain.FlowLevel
import com.example.domain.LunelleDate
import com.example.ui.components.LunelleCard
import com.example.ui.theme.LocalLunelleColors
import java.util.Calendar
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
  today: LunelleDate,
  snapshot: CycleSnapshot,
  todayLog: DailyLogEntity?,
  dailyRhythmTip: String,
  appLockEnabled: Boolean,
  onTogglePeriodToday: () -> Unit,
  onOpenDailyLog: () -> Unit,
  onLockOrOpenSettings: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val haptics = LocalHapticFeedback.current
  val greeting = greetingForCurrentHour()
  val extendedColors = LocalLunelleColors.current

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
        // Header row
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column {
            Text(
              text = greeting,
              style = MaterialTheme.typography.headlineLarge,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
              text = today.formatShortDayDate(),
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          Surface(
            onClick = onLockOrOpenSettings,
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier.size(48.dp).testTag("home_lock_button"),
          ) {
            Box(contentAlignment = Alignment.Center) {
              Icon(
                imageVector = if (appLockEnabled) Icons.Filled.Lock else Icons.Filled.LockOpen,
                contentDescription = stringResource(R.string.content_desc_app_lock),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
              )
            }
          }
        }

        // Hero Cycle Ring Card
        LunelleCard(modifier = Modifier.fillMaxWidth()) {
          Box(
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
            contentAlignment = Alignment.Center,
          ) {
            CycleRingGraphic(
              snapshot = snapshot,
              lutealColor = extendedColors.lutealAmber,
            )
          }
          Spacer(modifier = Modifier.height(14.dp))
          Button(
            onClick = {
              haptics.performHapticFeedback(HapticFeedbackType.LongPress)
              onTogglePeriodToday()
            },
            shape = RoundedCornerShape(999.dp),
            colors =
              ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
              ),
            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("period_toggle_button"),
          ) {
            Icon(
              imageVector = Icons.Filled.WaterDrop,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = if (snapshot.isOnPeriodToday) "End period today" else "Period started",
              style = MaterialTheme.typography.labelLarge,
            )
          }
        }

        // Cycle Outlook Card
        LunelleCard(modifier = Modifier.fillMaxWidth()) {
          Text(
            text = "Cycle outlook",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Spacer(modifier = Modifier.height(10.dp))

          val nextPeriodHeadline =
            when {
              snapshot.isOnPeriodToday -> "Period active today"
              snapshot.daysUntilNextPeriod > 1 -> "Next period in ${snapshot.daysUntilNextPeriod} days"
              snapshot.daysUntilNextPeriod == 1 -> "Next period expected tomorrow"
              snapshot.daysUntilNextPeriod == 0 -> "Next period expected today"
              else -> "Period expected ${-snapshot.daysUntilNextPeriod} days ago"
            }

          Text(
            text = nextPeriodHeadline,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = "Expected ${snapshot.nextPeriodDate.formatMonthDayYear()}",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Spacer(modifier = Modifier.height(6.dp))
          val ovulationLine =
            when {
              snapshot.daysUntilOvulation > 1 -> "Ovulation in ${snapshot.daysUntilOvulation} days"
              snapshot.daysUntilOvulation == 1 -> "Ovulation estimated tomorrow"
              snapshot.daysUntilOvulation == 0 -> "Ovulation estimated today"
              else -> "Ovulation estimated ${-snapshot.daysUntilOvulation} days ago"
            }
          Text(
            text =
              if (snapshot.ovulationRefinedByBioCues) "$ovulationLine (refined by BBT/mucus)"
              else ovulationLine,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )

          Spacer(modifier = Modifier.height(12.dp))
          PhaseStatusBadge(snapshot = snapshot)
        }

        // Quick Log For Today
        Column(modifier = Modifier.fillMaxWidth()) {
          Text(
            text = "Quick log for today",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Spacer(modifier = Modifier.height(10.dp))
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            QuickLogChip(
              label = "Flow",
              icon = Icons.Filled.WaterDrop,
              hasData = todayLog != null && todayLog.flow != FlowLevel.NONE,
              testTag = "quick_chip_flow",
              onClick = onOpenDailyLog,
            )
            QuickLogChip(
              label = "Mood",
              icon = Icons.Filled.Mood,
              hasData = !todayLog?.moods.isNullOrEmpty(),
              testTag = "quick_chip_mood",
              onClick = onOpenDailyLog,
            )
            QuickLogChip(
              label = "Symptoms",
              icon = Icons.Filled.Spa,
              hasData = !todayLog?.symptoms.isNullOrEmpty(),
              testTag = "quick_chip_symptoms",
              onClick = onOpenDailyLog,
            )
            QuickLogChip(
              label = "Notes",
              icon = Icons.Filled.EditNote,
              hasData =
                todayLog != null &&
                  (todayLog.notes.isNotBlank() ||
                    todayLog.bbtCelsius != null ||
                    todayLog.sleepHours != null),
              testTag = "quick_chip_notes",
              onClick = onOpenDailyLog,
            )
          }
        }

        // Daily Rhythm Tip Card
        LunelleCard(
          modifier = Modifier.fillMaxWidth(),
          containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f),
          borderColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.25f),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = Icons.Filled.Lightbulb,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onSecondaryContainer,
              modifier = Modifier.size(18.dp),
            )
            Text(
              text = "Daily rhythm tip",
              style = MaterialTheme.typography.titleSmall,
              color = MaterialTheme.colorScheme.onSecondaryContainer,
            )
          }
          Spacer(modifier = Modifier.height(6.dp))
          Text(
            text = dailyRhythmTip,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
          )
        }

        Spacer(modifier = Modifier.height(12.dp))
      }
    }
  }
}

@Composable
private fun CycleRingGraphic(
  snapshot: CycleSnapshot,
  lutealColor: Color,
) {
  val rose = MaterialTheme.colorScheme.primary
  val teal = MaterialTheme.colorScheme.tertiary
  val lavender = MaterialTheme.colorScheme.secondary
  val follicularTrack = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
  val dotInner = MaterialTheme.colorScheme.surface
  val dotBorder = MaterialTheme.colorScheme.onSurface

  val cycleLen = snapshot.expectedCycleLength.coerceAtLeast(21)
  val periodLen = snapshot.expectedPeriodLength.coerceIn(2, 10)
  val wrappedDay = ((snapshot.currentCycleDay - 1) % cycleLen) + 1
  val targetProgress = wrappedDay.toFloat() / cycleLen.toFloat()

  val animatedProgress by
    animateFloatAsState(
      targetValue = targetProgress,
      animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing),
      label = "cycle_ring_progress",
    )

  val ovDay = (cycleLen - 14).coerceIn(periodLen + 4, cycleLen - 5)
  val fertileStartDay = (ovDay - 5).coerceAtLeast(periodLen + 1)
  val fertileEndDay = (ovDay + 1).coerceAtMost(cycleLen - 2)

  Box(modifier = Modifier.size(210.dp), contentAlignment = Alignment.Center) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      val strokeWidth = 22.dp.toPx()
      val inset = strokeWidth / 2f + 6.dp.toPx()
      val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)
      val topLeft = Offset(inset, inset)

      fun dayToDeg(dayZeroBased: Float): Float = -90f + (dayZeroBased / cycleLen.toFloat()) * 360f
      fun spanToDeg(days: Int): Float = (days.toFloat() / cycleLen.toFloat()) * 360f

      // Base follicular track
      drawArc(
        color = follicularTrack,
        startAngle = -90f,
        sweepAngle = 360f,
        useCenter = false,
        topLeft = topLeft,
        size = arcSize,
        style = Stroke(width = strokeWidth, cap = StrokeCap.Butt),
      )

      // Luteal arc (after fertileEndDay to end of cycle)
      val lutealDays = (cycleLen - fertileEndDay).coerceAtLeast(1)
      drawArc(
        color = lutealColor,
        startAngle = dayToDeg(fertileEndDay.toFloat()),
        sweepAngle = spanToDeg(lutealDays),
        useCenter = false,
        topLeft = topLeft,
        size = arcSize,
        style = Stroke(width = strokeWidth, cap = StrokeCap.Butt),
      )

      // Fertile window arc (Teal)
      val fertileDays = (fertileEndDay - fertileStartDay + 1).coerceAtLeast(1)
      drawArc(
        color = teal,
        startAngle = dayToDeg((fertileStartDay - 1).toFloat()),
        sweepAngle = spanToDeg(fertileDays),
        useCenter = false,
        topLeft = topLeft,
        size = arcSize,
        style = Stroke(width = strokeWidth, cap = StrokeCap.Butt),
      )

      // Ovulation peak arc (Lavender)
      drawArc(
        color = lavender,
        startAngle = dayToDeg((ovDay - 1).toFloat()),
        sweepAngle = spanToDeg(1).coerceAtLeast(12f),
        useCenter = false,
        topLeft = topLeft,
        size = arcSize,
        style = Stroke(width = strokeWidth, cap = StrokeCap.Butt),
      )

      // Menstrual arc (Rose)
      drawArc(
        color = rose,
        startAngle = -90f,
        sweepAngle = spanToDeg(periodLen),
        useCenter = false,
        topLeft = topLeft,
        size = arcSize,
        style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
      )

      // Current day indicator dot
      val angleRad = (-90.0 + animatedProgress * 360.0) * (PI / 180.0)
      val radius = arcSize.width / 2f
      val cx = center.x + (radius * cos(angleRad)).toFloat()
      val cy = center.y + (radius * sin(angleRad)).toFloat()
      drawCircle(color = dotBorder, radius = 9.dp.toPx(), center = Offset(cx, cy))
      drawCircle(color = dotInner, radius = 5.5.dp.toPx(), center = Offset(cx, cy))
    }

    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      modifier = Modifier.padding(horizontal = 28.dp),
    ) {
      Text(
        text = if (snapshot.hasAnyPeriodData) "Day ${snapshot.currentCycleDay}" else "Day 1",
        style = MaterialTheme.typography.displayLarge,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Text(
        text = snapshot.currentPhase.label,
        style = MaterialTheme.typography.titleSmall,
        color =
          when (snapshot.currentPhase) {
            CyclePhase.MENSTRUAL, CyclePhase.PREDICTED_PERIOD -> MaterialTheme.colorScheme.primary
            CyclePhase.FERTILE -> MaterialTheme.colorScheme.tertiary
            CyclePhase.OVULATION -> MaterialTheme.colorScheme.secondary
            CyclePhase.LUTEAL -> lutealColor
            CyclePhase.FOLLICULAR -> MaterialTheme.colorScheme.onSurfaceVariant
          },
        textAlign = TextAlign.Center,
      )
      Spacer(modifier = Modifier.height(2.dp))
      Text(
        text = snapshot.currentPhase.subtitle,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
      )
    }
  }
}

@Composable
private fun PhaseStatusBadge(snapshot: CycleSnapshot) {
  val (bg, fg, icon, text) =
    when {
      snapshot.isOnPeriodToday ->
        Quad(
          MaterialTheme.colorScheme.primaryContainer,
          MaterialTheme.colorScheme.onPrimaryContainer,
          Icons.Filled.WaterDrop,
          "Menstrual phase active",
        )
      snapshot.currentPhase == CyclePhase.OVULATION ->
        Quad(
          MaterialTheme.colorScheme.secondaryContainer,
          MaterialTheme.colorScheme.onSecondaryContainer,
          Icons.Filled.AutoAwesome,
          "Estimated ovulation day",
        )
      snapshot.isFertileWindowActive ->
        Quad(
          MaterialTheme.colorScheme.tertiaryContainer,
          MaterialTheme.colorScheme.onTertiaryContainer,
          Icons.Filled.Spa,
          "Fertile window active",
        )
      else ->
        Quad(
          MaterialTheme.colorScheme.surfaceVariant,
          MaterialTheme.colorScheme.onSurfaceVariant,
          Icons.Filled.Spa,
          "${snapshot.currentPhase.label} • Day ${snapshot.currentCycleDay}",
        )
    }

  Surface(
    shape = RoundedCornerShape(999.dp),
    color = bg,
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = fg,
        modifier = Modifier.size(15.dp),
      )
      Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        fontWeight = FontWeight.SemiBold,
        color = fg,
      )
    }
  }
}

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

@Composable
private fun QuickLogChip(
  label: String,
  icon: ImageVector,
  hasData: Boolean,
  testTag: String,
  onClick: () -> Unit,
) {
  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(999.dp),
    color =
      if (hasData) MaterialTheme.colorScheme.primaryContainer
      else MaterialTheme.colorScheme.surface,
    border =
      androidx.compose.foundation.BorderStroke(
        1.dp,
        if (hasData) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
      ),
    modifier = Modifier.height(48.dp).testTag(testTag),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 14.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Icon(
        imageVector = if (hasData) Icons.Filled.Check else icon,
        contentDescription = null,
        tint =
          if (hasData) MaterialTheme.colorScheme.onPrimaryContainer
          else MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(16.dp),
      )
      Text(
        text = label,
        style = MaterialTheme.typography.bodySmall,
        fontWeight = FontWeight.SemiBold,
        color =
          if (hasData) MaterialTheme.colorScheme.onPrimaryContainer
          else MaterialTheme.colorScheme.onSurface,
      )
    }
  }
}

private fun greetingForCurrentHour(): String {
  val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
  return when (hour) {
    in 5..11 -> "Good morning"
    in 12..16 -> "Good afternoon"
    else -> "Good evening"
  }
}
