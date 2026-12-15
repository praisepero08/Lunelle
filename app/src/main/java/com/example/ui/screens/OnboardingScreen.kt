package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.domain.LunelleDate
import com.example.domain.TrackingGoal
import com.example.ui.components.LunelleBrandMark
import com.example.ui.components.LunelleCard

@Composable
fun OnboardingScreen(
  today: LunelleDate,
  onComplete: (cycleLength: Int, periodLength: Int, lastPeriodStart: LunelleDate?, goal: TrackingGoal) -> Unit,
) {
  var step by remember { mutableIntStateOf(1) }
  var cycleLength by remember { mutableIntStateOf(28) }
  var periodLength by remember { mutableIntStateOf(5) }
  var lastPeriodDaysAgo by remember { mutableIntStateOf(11) }
  var skipLastPeriod by remember { mutableStateOf(false) }
  var selectedGoal by remember { mutableStateOf(TrackingGoal.TRACK_CYCLE) }

  if (step > 1) {
    BackHandler { step -= 1 }
  }

  Column(
    modifier =
      Modifier.fillMaxSize()
        .background(MaterialTheme.colorScheme.background)
        .windowInsetsPadding(WindowInsets.safeDrawing)
        .padding(horizontal = 20.dp, vertical = 16.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Column(
      modifier = Modifier.fillMaxSize().widthIn(max = 560.dp),
      verticalArrangement = Arrangement.SpaceBetween,
    ) {
      // Progress bar & step label
      Column(modifier = Modifier.fillMaxWidth()) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          if (step > 1) {
            IconButton(
              onClick = { step -= 1 },
              modifier = Modifier.size(48.dp).testTag("onboarding_back"),
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Back",
                tint = MaterialTheme.colorScheme.onSurface,
              )
            }
          } else {
            Spacer(modifier = Modifier.size(48.dp))
          }
          Text(
            text = "Step $step of 4",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Spacer(modifier = Modifier.size(48.dp))
        }
        Spacer(modifier = Modifier.height(6.dp))
        LinearProgressIndicator(
          progress = { step / 4f },
          modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(999.dp)),
          color = MaterialTheme.colorScheme.primary,
          trackColor = MaterialTheme.colorScheme.surfaceVariant,
        )
      }

      // Animated step content
      AnimatedContent(
        targetState = step,
        modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
        label = "onboarding_step",
      ) { currentStep ->
        when (currentStep) {
          1 -> OnboardingStepWelcome()
          2 ->
            OnboardingStepLengths(
              cycleLength = cycleLength,
              onCycleLengthChange = { cycleLength = it },
              periodLength = periodLength,
              onPeriodLengthChange = { periodLength = it },
            )
          3 ->
            OnboardingStepLastPeriod(
              today = today,
              daysAgo = lastPeriodDaysAgo,
              skipLastPeriod = skipLastPeriod,
              onDaysAgoChange = {
                lastPeriodDaysAgo = it
                skipLastPeriod = false
              },
              onToggleSkip = { skipLastPeriod = !skipLastPeriod },
            )
          else ->
            OnboardingStepGoal(
              selectedGoal = selectedGoal,
              onSelectGoal = { selectedGoal = it },
            )
        }
      }

      // Footer CTA
      Column(
        modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Button(
          onClick = {
            if (step < 4) {
              step += 1
            } else {
              val lastStart =
                if (skipLastPeriod) null else today.minusDays(lastPeriodDaysAgo.toLong())
              onComplete(cycleLength, periodLength, lastStart, selectedGoal)
            }
          },
          shape = RoundedCornerShape(999.dp),
          colors =
            ButtonDefaults.buttonColors(
              containerColor = MaterialTheme.colorScheme.primary,
              contentColor = MaterialTheme.colorScheme.onPrimary,
            ),
          modifier = Modifier.fillMaxWidth().height(52.dp).testTag("onboarding_next_button"),
        ) {
          Text(
            text = if (step < 4) "Next" else "Start tracking",
            style = MaterialTheme.typography.labelLarge,
          )
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
          text = "Know your cycle. Love your rhythm.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          textAlign = TextAlign.Center,
        )
      }
    }
  }
}

@Composable
private fun OnboardingStepWelcome() {
  Column(
    modifier = Modifier.fillMaxWidth().padding(top = 32.dp),
    verticalArrangement = Arrangement.spacedBy(20.dp),
  ) {
    LunelleBrandMark(size = 56.dp)
    Text(
      text = "Your cycle, your data, your phone.",
      style = MaterialTheme.typography.displayLarge,
      color = MaterialTheme.colorScheme.onSurface,
    )
    Text(
      text =
        "Lunelle helps you understand your rhythm with gentle predictions, personalized patterns, and private daily tracking.",
      style = MaterialTheme.typography.bodyLarge,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Surface(
      shape = RoundedCornerShape(20.dp),
      color = MaterialTheme.colorScheme.surfaceVariant,
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Row(
        modifier = Modifier.padding(18.dp),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        Box(
          modifier =
            Modifier.size(36.dp)
              .clip(CircleShape)
              .background(MaterialTheme.colorScheme.primaryContainer),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Filled.Lock,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.size(18.dp),
          )
        }
        Text(
          text =
            "100% offline. No account, no cloud servers, no ads, and nothing ever leaves your device.",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurface,
        )
      }
    }
  }
}

@Composable
private fun OnboardingStepLengths(
  cycleLength: Int,
  onCycleLengthChange: (Int) -> Unit,
  periodLength: Int,
  onPeriodLengthChange: (Int) -> Unit,
) {
  Column(
    modifier = Modifier.fillMaxWidth().padding(top = 24.dp),
    verticalArrangement = Arrangement.spacedBy(18.dp),
  ) {
    Text(
      text = "What's your usual rhythm?",
      style = MaterialTheme.typography.headlineLarge,
      color = MaterialTheme.colorScheme.onSurface,
    )
    Text(
      text =
        "These starting averages help Lunelle estimate your first cycle. Predictions automatically adapt as you log.",
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )

    StepperCard(
      title = "Typical cycle length",
      subtitle = "From day 1 of one period to day 1 of the next",
      valueText = "$cycleLength days",
      onDecrement = { if (cycleLength > 21) onCycleLengthChange(cycleLength - 1) },
      onIncrement = { if (cycleLength < 45) onCycleLengthChange(cycleLength + 1) },
      testTagPrefix = "cycle_len",
    )

    StepperCard(
      title = "Typical period duration",
      subtitle = "How many days your bleeding usually lasts",
      valueText = "$periodLength days",
      onDecrement = { if (periodLength > 2) onPeriodLengthChange(periodLength - 1) },
      onIncrement = { if (periodLength < 10) onPeriodLengthChange(periodLength + 1) },
      testTagPrefix = "period_len",
    )
  }
}

@Composable
private fun StepperCard(
  title: String,
  subtitle: String,
  valueText: String,
  onDecrement: () -> Unit,
  onIncrement: () -> Unit,
  testTagPrefix: String,
) {
  LunelleCard(modifier = Modifier.fillMaxWidth()) {
    Text(
      text = title,
      style = MaterialTheme.typography.titleMedium,
      color = MaterialTheme.colorScheme.onSurface,
    )
    Spacer(modifier = Modifier.height(4.dp))
    Text(
      text = subtitle,
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Spacer(modifier = Modifier.height(14.dp))
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Surface(
        onClick = onDecrement,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier.size(48.dp).testTag("${testTagPrefix}_minus"),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector = Icons.Filled.Remove,
            contentDescription = "Decrease $title",
            tint = MaterialTheme.colorScheme.onSurface,
          )
        }
      }
      Text(
        text = valueText,
        style = MaterialTheme.typography.headlineLarge,
        color = MaterialTheme.colorScheme.primary,
      )
      Surface(
        onClick = onIncrement,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.primaryContainer,
        modifier = Modifier.size(48.dp).testTag("${testTagPrefix}_plus"),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector = Icons.Filled.Add,
            contentDescription = "Increase $title",
            tint = MaterialTheme.colorScheme.onPrimaryContainer,
          )
        }
      }
    }
  }
}

@Composable
private fun OnboardingStepLastPeriod(
  today: LunelleDate,
  daysAgo: Int,
  skipLastPeriod: Boolean,
  onDaysAgoChange: (Int) -> Unit,
  onToggleSkip: () -> Unit,
) {
  val selectedDate = today.minusDays(daysAgo.toLong())

  Column(
    modifier = Modifier.fillMaxWidth().padding(top = 24.dp),
    verticalArrangement = Arrangement.spacedBy(18.dp),
  ) {
    Text(
      text = "When did your last period start?",
      style = MaterialTheme.typography.headlineLarge,
      color = MaterialTheme.colorScheme.onSurface,
    )
    Text(
      text = "Choose the closest start date so we can show where you are in your cycle today.",
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )

    LunelleCard(modifier = Modifier.fillMaxWidth()) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Icon(
          imageVector = Icons.Filled.CalendarToday,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
        )
        Column {
          Text(
            text = if (skipLastPeriod) "Not set yet" else selectedDate.formatMonthDayYear(),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text =
              when {
                skipLastPeriod -> "You can log your next period anytime on Home"
                daysAgo == 0 -> "Today (Day 1)"
                daysAgo == 1 -> "Yesterday (Day 2)"
                else -> "$daysAgo days ago (Cycle Day ${daysAgo + 1})"
              },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      Spacer(modifier = Modifier.height(16.dp))
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        QuickDaysButton("Today", daysAgo == 0 && !skipLastPeriod, Modifier.weight(1f)) {
          onDaysAgoChange(0)
        }
        QuickDaysButton("7d ago", daysAgo == 7 && !skipLastPeriod, Modifier.weight(1f)) {
          onDaysAgoChange(7)
        }
        QuickDaysButton("14d ago", daysAgo == 14 && !skipLastPeriod, Modifier.weight(1f)) {
          onDaysAgoChange(14)
        }
      }
      Spacer(modifier = Modifier.height(12.dp))
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        OutlinedButton(
          onClick = { onDaysAgoChange((daysAgo + 1).coerceAtMost(45)) },
          shape = RoundedCornerShape(999.dp),
          modifier = Modifier.height(48.dp),
        ) {
          Text("Earlier day")
        }
        OutlinedButton(
          onClick = { onDaysAgoChange((daysAgo - 1).coerceAtLeast(0)) },
          shape = RoundedCornerShape(999.dp),
          modifier = Modifier.height(48.dp),
        ) {
          Text("Later day")
        }
      }
    }

    TextButton(
      onClick = onToggleSkip,
      modifier = Modifier.align(Alignment.CenterHorizontally).height(48.dp),
    ) {
      Text(
        text = if (skipLastPeriod) "Use a start date instead" else "I'm not sure — skip for now",
        color = MaterialTheme.colorScheme.secondary,
      )
    }
  }
}

@Composable
private fun QuickDaysButton(
  label: String,
  selected: Boolean,
  modifier: Modifier = Modifier,
  onClick: () -> Unit,
) {
  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(999.dp),
    color =
      if (selected) MaterialTheme.colorScheme.primaryContainer
      else MaterialTheme.colorScheme.surfaceVariant,
    border =
      if (selected) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
      else BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    modifier = modifier.height(48.dp),
  ) {
    Box(contentAlignment = Alignment.Center) {
      Text(
        text = label,
        style = MaterialTheme.typography.bodySmall,
        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
        color =
          if (selected) MaterialTheme.colorScheme.onPrimaryContainer
          else MaterialTheme.colorScheme.onSurface,
      )
    }
  }
}

@Composable
private fun OnboardingStepGoal(
  selectedGoal: TrackingGoal,
  onSelectGoal: (TrackingGoal) -> Unit,
) {
  Column(
    modifier = Modifier.fillMaxWidth().padding(top = 24.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    Text(
      text = "What matters most to you?",
      style = MaterialTheme.typography.headlineLarge,
      color = MaterialTheme.colorScheme.onSurface,
    )
    Text(
      text = "Lunelle includes all features offline—choose your main focus.",
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Spacer(modifier = Modifier.height(4.dp))

    TrackingGoal.entries.forEach { goal ->
      val selected = goal == selectedGoal
      Surface(
        onClick = { onSelectGoal(goal) },
        shape = RoundedCornerShape(20.dp),
        color =
          if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
          else MaterialTheme.colorScheme.surface,
        border =
          BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color =
              if (selected) MaterialTheme.colorScheme.primary
              else MaterialTheme.colorScheme.outline,
          ),
        modifier = Modifier.fillMaxWidth().clickable { onSelectGoal(goal) },
      ) {
        Row(
          modifier = Modifier.padding(18.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = goal.label,
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              text = goal.description,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          Spacer(modifier = Modifier.width(12.dp))
          Box(
            modifier =
              Modifier.size(28.dp)
                .clip(CircleShape)
                .background(
                  if (selected) MaterialTheme.colorScheme.primary
                  else MaterialTheme.colorScheme.surfaceVariant
                ),
            contentAlignment = Alignment.Center,
          ) {
            if (selected) {
              Icon(
                imageVector = Icons.Filled.Check,
                contentDescription = "Selected",
                tint = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.size(16.dp),
              )
            }
          }
        }
      }
    }
  }
}
