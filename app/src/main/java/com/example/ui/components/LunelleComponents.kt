package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.MainTab
import com.example.ui.theme.LocalLunelleColors

@Composable
fun LunelleBrandMark(
  modifier: Modifier = Modifier,
  size: Dp = 44.dp,
) {
  val rose = MaterialTheme.colorScheme.primary
  val lavender = MaterialTheme.colorScheme.secondary
  val bg = MaterialTheme.colorScheme.background

  Canvas(modifier = modifier.size(size)) {
    val w = this.size.width
    val h = this.size.height

    // Outer rose crescent
    drawCircle(
      color = rose,
      radius = w * 0.44f,
      center = Offset(w * 0.48f, h * 0.50f),
    )
    drawCircle(
      color = bg,
      radius = w * 0.34f,
      center = Offset(w * 0.59f, h * 0.48f),
    )

    // Inner lavender crescent accent
    drawCircle(
      color = lavender,
      radius = w * 0.22f,
      center = Offset(w * 0.62f, h * 0.52f),
    )
    drawCircle(
      color = bg,
      radius = w * 0.16f,
      center = Offset(w * 0.70f, h * 0.50f),
    )
  }
}

@Composable
fun LunelleCard(
  modifier: Modifier = Modifier,
  containerColor: Color = MaterialTheme.colorScheme.surface,
  borderColor: Color? = MaterialTheme.colorScheme.outline.copy(alpha = 0.55f),
  onClick: (() -> Unit)? = null,
  content: @Composable ColumnScope.() -> Unit,
) {
  val isDark = LocalLunelleColors.current.isDark
  val border = borderColor?.let { BorderStroke(1.dp, it) }
  val elevation = if (isDark) 0.dp else 2.dp

  if (onClick != null) {
    Surface(
      onClick = onClick,
      modifier = modifier,
      shape = RoundedCornerShape(20.dp),
      color = containerColor,
      tonalElevation = if (isDark) 2.dp else 0.dp,
      shadowElevation = elevation,
      border = border,
    ) {
      Column(modifier = Modifier.padding(18.dp), content = content)
    }
  } else {
    Surface(
      modifier = modifier,
      shape = RoundedCornerShape(20.dp),
      color = containerColor,
      tonalElevation = if (isDark) 2.dp else 0.dp,
      shadowElevation = elevation,
      border = border,
    ) {
      Column(modifier = Modifier.padding(18.dp), content = content)
    }
  }
}

@Composable
fun LunelleBottomBar(
  activeTab: MainTab,
  onSelectTab: (MainTab) -> Unit,
  onQuickLogClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier.fillMaxWidth(),
    color = MaterialTheme.colorScheme.surface,
    tonalElevation = 3.dp,
    shadowElevation = 8.dp,
  ) {
    Column(modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)) {
      HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
      Row(
        modifier =
          Modifier.fillMaxWidth()
            .widthIn(max = 600.dp)
            .align(Alignment.CenterHorizontally)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceAround,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        BottomNavItem(
          label = stringResource(R.string.nav_home),
          selected = activeTab == MainTab.HOME,
          selectedIcon = Icons.Filled.Home,
          unselectedIcon = Icons.Outlined.Home,
          testTag = "nav_home",
          onClick = { onSelectTab(MainTab.HOME) },
          modifier = Modifier.weight(1f),
        )
        BottomNavItem(
          label = stringResource(R.string.nav_calendar),
          selected = activeTab == MainTab.CALENDAR,
          selectedIcon = Icons.Filled.CalendarMonth,
          unselectedIcon = Icons.Outlined.CalendarMonth,
          testTag = "nav_calendar",
          onClick = { onSelectTab(MainTab.CALENDAR) },
          modifier = Modifier.weight(1f),
        )

        Box(
          modifier = Modifier.padding(horizontal = 6.dp),
          contentAlignment = Alignment.Center,
        ) {
          FloatingActionButton(
            onClick = onQuickLogClick,
            shape = CircleShape,
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 3.dp),
            modifier = Modifier.size(52.dp).testTag("quick_log_fab"),
          ) {
            Icon(
              imageVector = Icons.Filled.Add,
              contentDescription = stringResource(R.string.content_desc_quick_log),
              modifier = Modifier.size(26.dp),
            )
          }
        }

        BottomNavItem(
          label = stringResource(R.string.nav_insights),
          selected = activeTab == MainTab.INSIGHTS,
          selectedIcon = Icons.Filled.Insights,
          unselectedIcon = Icons.Outlined.Insights,
          testTag = "nav_insights",
          onClick = { onSelectTab(MainTab.INSIGHTS) },
          modifier = Modifier.weight(1f),
        )
        BottomNavItem(
          label = stringResource(R.string.nav_settings),
          selected = activeTab == MainTab.SETTINGS,
          selectedIcon = Icons.Filled.Settings,
          unselectedIcon = Icons.Outlined.Settings,
          testTag = "nav_settings",
          onClick = { onSelectTab(MainTab.SETTINGS) },
          modifier = Modifier.weight(1f),
        )
      }
    }
  }
}

@Composable
private fun BottomNavItem(
  label: String,
  selected: Boolean,
  selectedIcon: ImageVector,
  unselectedIcon: ImageVector,
  testTag: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val contentColor =
    if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant

  Column(
    modifier =
      modifier
        .minimumInteractiveComponentSize()
        .clip(RoundedCornerShape(14.dp))
        .clickable(onClick = onClick)
        .padding(vertical = 4.dp)
        .testTag(testTag),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.Center,
  ) {
    Box(
      modifier =
        Modifier.clip(RoundedCornerShape(999.dp))
          .background(
            if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
            else Color.Transparent
          )
          .padding(horizontal = 14.dp, vertical = 4.dp),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = if (selected) selectedIcon else unselectedIcon,
        contentDescription = label,
        tint = contentColor,
        modifier = Modifier.size(22.dp),
      )
    }
    Spacer(modifier = Modifier.height(2.dp))
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = contentColor,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}
