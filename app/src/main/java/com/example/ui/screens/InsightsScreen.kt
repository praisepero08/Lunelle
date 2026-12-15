package com.example.ui.screens

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.domain.CycleHistoryBar
import com.example.domain.HealthInsight
import com.example.domain.InsightAccent
import com.example.domain.InsightsSummary
import com.example.domain.SymptomStat
import com.example.ui.components.LunelleCard
import com.example.ui.theme.LocalLunelleColors

@Composable
fun InsightsScreen(
  summary: InsightsSummary,
  modifier: Modifier = Modifier,
) {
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
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "Insights",
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Surface(
            shape = RoundedCornerShape(999.dp),
            color = MaterialTheme.colorScheme.tertiaryContainer,
          ) {
            Text(
              text = "On-device analytics",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onTertiaryContainer,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            )
          }
        }

        // 2x2 Summary Metrics Grid
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          MetricTile(
            label = "Avg cycle",
            value = "${summary.averageCycleDays} days",
            modifier = Modifier.weight(1f),
          )
          MetricTile(
            label = "Avg period",
            value = "${summary.averagePeriodDays} days",
            modifier = Modifier.weight(1f),
          )
        }
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          MetricTile(
            label = "Regularity",
            value = summary.regularityLabel,
            modifier = Modifier.weight(1f),
          )
          MetricTile(
            label = "Cycle range",
            value = summary.cycleRangeLabel,
            modifier = Modifier.weight(1f),
          )
        }

        // Personalized Health Insights Cards
        summary.personalizedInsights.forEach { insight ->
          PersonalizedInsightCard(insight = insight)
        }

        // Cycle Length History Bar Chart
        LunelleCard(modifier = Modifier.fillMaxWidth()) {
          Text(
            text = "Cycle length history (days)",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Spacer(modifier = Modifier.height(12.dp))
          if (summary.cycleHistory.isEmpty()) {
            Text(
              text =
                "Log 2 or more period start dates to see your cycle-to-cycle bar chart and variability trends.",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          } else {
            CycleHistoryBarChart(
              bars = summary.cycleHistory,
              averageDays = summary.averageCycleDays,
            )
          }
        }

        // Top Symptoms Logged
        LunelleCard(modifier = Modifier.fillMaxWidth()) {
          Text(
            text = "Top symptoms logged",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Spacer(modifier = Modifier.height(12.dp))
          if (summary.topSymptoms.isEmpty()) {
            Text(
              text = "No symptoms logged yet. Tap + below to track cramps, bloating, fatigue, and more.",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          } else {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
              summary.topSymptoms.forEachIndexed { index, stat ->
                SymptomProgressRow(stat = stat, useSecondaryColor = index % 2 == 1)
              }
            }
          }
        }

        Spacer(modifier = Modifier.height(12.dp))
      }
    }
  }
}

@Composable
private fun MetricTile(
  label: String,
  value: String,
  modifier: Modifier = Modifier,
) {
  LunelleCard(modifier = modifier) {
    Text(
      text = label,
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Spacer(modifier = Modifier.height(4.dp))
    Text(
      text = value,
      style = MaterialTheme.typography.titleMedium,
      color = MaterialTheme.colorScheme.onSurface,
    )
  }
}

@Composable
private fun PersonalizedInsightCard(insight: HealthInsight) {
  val extendedColors = LocalLunelleColors.current
  val (container, content, icon) =
    when (insight.accent) {
      InsightAccent.ROSE ->
        Triple(
          MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
          MaterialTheme.colorScheme.onPrimaryContainer,
          Icons.Filled.Favorite,
        )
      InsightAccent.LAVENDER ->
        Triple(
          MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f),
          MaterialTheme.colorScheme.onSecondaryContainer,
          Icons.Filled.AutoAwesome,
        )
      InsightAccent.TEAL ->
        Triple(
          MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.72f),
          MaterialTheme.colorScheme.onTertiaryContainer,
          Icons.Filled.Bedtime,
        )
      InsightAccent.AMBER ->
        Triple(
          extendedColors.lutealContainer,
          extendedColors.onLutealContainer,
          Icons.Filled.Spa,
        )
    }

  LunelleCard(
    modifier = Modifier.fillMaxWidth(),
    containerColor = container,
    borderColor = content.copy(alpha = 0.16f),
  ) {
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
          imageVector = icon,
          contentDescription = null,
          tint = content,
          modifier = Modifier.size(17.dp),
        )
        Text(
          text = insight.title,
          style = MaterialTheme.typography.titleSmall,
          color = content,
        )
      }
      Surface(
        shape = RoundedCornerShape(999.dp),
        color = content.copy(alpha = 0.12f),
      ) {
        Text(
          text = insight.badge,
          style = MaterialTheme.typography.labelSmall,
          color = content,
          modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
        )
      }
    }
    Spacer(modifier = Modifier.height(6.dp))
    Text(
      text = insight.message,
      style = MaterialTheme.typography.bodyMedium,
      color = content,
    )
  }
}

@Composable
private fun CycleHistoryBarChart(
  bars: List<CycleHistoryBar>,
  averageDays: Int,
) {
  val rose = MaterialTheme.colorScheme.primary
  val guideColor = MaterialTheme.colorScheme.outline
  val maxDays = (bars.maxOfOrNull { it.days } ?: 32).coerceAtLeast(35)

  Column(modifier = Modifier.fillMaxWidth()) {
    Canvas(modifier = Modifier.fillMaxWidth().height(130.dp)) {
      val avgY = size.height * (1f - (averageDays.toFloat() / maxDays.toFloat()).coerceIn(0.1f, 0.95f))
      drawLine(
        color = guideColor,
        start = Offset(0f, avgY),
        end = Offset(size.width, avgY),
        strokeWidth = 1.5.dp.toPx(),
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f)),
      )

      val slotWidth = size.width / bars.size.coerceAtLeast(1)
      val barWidth = (slotWidth * 0.44f).coerceAtMost(36.dp.toPx())
      bars.forEachIndexed { index, bar ->
        val ratio = (bar.days.toFloat() / maxDays.toFloat()).coerceIn(0.15f, 1f)
        val barHeight = size.height * ratio
        val x = index * slotWidth + (slotWidth - barWidth) / 2f
        val y = size.height - barHeight
        drawRoundRect(
          color = rose,
          topLeft = Offset(x, y),
          size = Size(barWidth, barHeight),
          cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx()),
        )
      }
    }
    Spacer(modifier = Modifier.height(8.dp))
    Row(modifier = Modifier.fillMaxWidth()) {
      bars.forEach { bar ->
        Text(
          text = bar.label,
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          textAlign = TextAlign.Center,
          modifier = Modifier.weight(1f),
        )
      }
    }
  }
}

@Composable
private fun SymptomProgressRow(stat: SymptomStat, useSecondaryColor: Boolean) {
  val barColor =
    if (useSecondaryColor) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary
  Column(modifier = Modifier.fillMaxWidth()) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Text(
        text = stat.symptom.label,
        style = MaterialTheme.typography.bodyMedium,
        fontWeight = FontWeight.Medium,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Text(
        text = "${stat.count}x",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
    Spacer(modifier = Modifier.height(5.dp))
    Box(
      modifier =
        Modifier.fillMaxWidth()
          .height(10.dp)
          .clip(RoundedCornerShape(999.dp))
          .background(MaterialTheme.colorScheme.surfaceVariant)
    ) {
      Box(
        modifier =
          Modifier.fillMaxWidth(stat.fractionOfTop.coerceIn(0.1f, 1f))
            .height(10.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(barColor)
      )
    }
  }
}
