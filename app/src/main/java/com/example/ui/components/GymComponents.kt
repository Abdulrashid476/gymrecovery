package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.DailyAttendancePoint
import com.example.domain.DateRangePreset
import com.example.ui.theme.ThemeMode
import com.example.util.DateUtils

@Composable
fun ThemeToggleButton(
  themeMode: ThemeMode,
  onToggle: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val isDark = themeMode == ThemeMode.DARK
  IconButton(
    onClick = onToggle,
    modifier = modifier.minimumInteractiveComponentSize().testTag("theme_toggle_button"),
  ) {
    Icon(
      imageVector = if (isDark) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
      contentDescription = if (isDark) "Switch to light theme" else "Switch to dark theme",
    )
  }
}

@Composable
fun KpiMetricCard(
  title: String,
  value: String,
  subtitle: String,
  icon: ImageVector,
  accentColor: Color,
  onClick: (() -> Unit)? = null,
  modifier: Modifier = Modifier,
  testTag: String = "",
) {
  val cardModifier =
    modifier
      .then(if (testTag.isNotEmpty()) Modifier.testTag(testTag) else Modifier)
      .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)

  Card(
    modifier = cardModifier,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    shape = MaterialTheme.shapes.medium,
  ) {
    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = title,
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Box(
          modifier =
            Modifier.size(32.dp)
              .clip(CircleShape)
              .background(accentColor.copy(alpha = 0.14f)),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = icon,
            contentDescription = null,
            tint = accentColor,
            modifier = Modifier.size(18.dp),
          )
        }
      }
      Text(
        text = value,
        style = MaterialTheme.typography.headlineMedium,
        color = MaterialTheme.colorScheme.onSurface,
        fontWeight = FontWeight.Bold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
fun StatusPill(
  text: String,
  containerColor: Color,
  contentColor: Color,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier,
    color = containerColor,
    contentColor = contentColor,
    shape = RoundedCornerShape(999.dp),
  ) {
    Text(
      text = text,
      style = MaterialTheme.typography.labelSmall,
      fontWeight = FontWeight.SemiBold,
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
      maxLines = 1,
    )
  }
}

@Composable
fun DateRangeSelectorBar(
  selectedPreset: DateRangePreset,
  customStartEpochDay: Long?,
  customEndEpochDay: Long?,
  onSelectPreset: (DateRangePreset) -> Unit,
  onApplyCustomRange: (String, String) -> String?,
  modifier: Modifier = Modifier,
) {
  var showCustomDialog by remember { mutableStateOf(false) }

  Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
    Row(
      modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      DateRangePreset.entries.forEach { preset ->
        val selected = customStartEpochDay == null && selectedPreset == preset
        FilterChip(
          selected = selected,
          onClick = { onSelectPreset(preset) },
          label = { Text(preset.label) },
          modifier = Modifier.testTag("range_chip_${preset.name.lowercase()}"),
        )
      }
      FilterChip(
        selected = customStartEpochDay != null,
        onClick = { showCustomDialog = true },
        leadingIcon = {
          Icon(
            imageVector = Icons.Outlined.DateRange,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
          )
        },
        label = {
          Text(
            if (customStartEpochDay != null && customEndEpochDay != null) {
              "${DateUtils.formatShortDay(customStartEpochDay)}–${DateUtils.formatShortDay(customEndEpochDay)}"
            } else {
              "Custom"
            }
          )
        },
        modifier = Modifier.testTag("range_chip_custom"),
      )
    }
  }

  if (showCustomDialog) {
    val today = DateUtils.todayEpochDay()
    var startText by remember {
      mutableStateOf(DateUtils.epochDayToIso(customStartEpochDay ?: (today - 29)))
    }
    var endText by remember { mutableStateOf(DateUtils.epochDayToIso(customEndEpochDay ?: today)) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
      onDismissRequest = { showCustomDialog = false },
      title = { Text("Custom Date Range") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          OutlinedTextField(
            value = startText,
            onValueChange = {
              startText = it
              error = null
            },
            label = { Text("Start Date (YYYY-MM-DD)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
          OutlinedTextField(
            value = endText,
            onValueChange = {
              endText = it
              error = null
            },
            label = { Text("End Date (YYYY-MM-DD)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
          if (error != null) {
            Text(
              text = error!!,
              color = MaterialTheme.colorScheme.error,
              style = MaterialTheme.typography.bodySmall,
            )
          }
        }
      },
      confirmButton = {
        Button(
          onClick = {
            val validationError = onApplyCustomRange(startText, endText)
            if (validationError == null) {
              showCustomDialog = false
            } else {
              error = validationError
            }
          }
        ) {
          Text("Apply")
        }
      },
      dismissButton = {
        TextButton(onClick = { showCustomDialog = false }) { Text("Cancel") }
      },
    )
  }
}

@Composable
fun AttendanceSparkChart(
  series: List<DailyAttendancePoint>,
  modifier: Modifier = Modifier,
) {
  val primary = MaterialTheme.colorScheme.primary
  val trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
  val labelColor = MaterialTheme.colorScheme.onSurfaceVariant

  Card(
    modifier = modifier.fillMaxWidth(),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
  ) {
    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "Daily Check-In Trend",
          style = MaterialTheme.typography.titleMedium,
        )
        Text(
          text = "${series.sumOf { it.count }} total",
          style = MaterialTheme.typography.labelMedium,
          color = primary,
        )
      }

      if (series.isEmpty() || series.all { it.count == 0 }) {
        Text(
          text = "No check-ins recorded in this window yet.",
          style = MaterialTheme.typography.bodyMedium,
          color = labelColor,
          modifier = Modifier.padding(vertical = 20.dp),
        )
      } else {
        val maxVal = (series.maxOfOrNull { it.count } ?: 1).coerceAtLeast(1)
        Box(modifier = Modifier.fillMaxWidth().height(120.dp)) {
          Canvas(modifier = Modifier.fillMaxSize()) {
            val count = series.size.coerceAtLeast(1)
            val gap = 10.dp.toPx()
            val totalGap = gap * (count - 1)
            val barWidth = ((size.width - totalGap) / count).coerceAtLeast(8f)
            val chartHeight = size.height - 6.dp.toPx()

            series.forEachIndexed { idx, point ->
              val x = idx * (barWidth + gap)
              drawRoundRect(
                color = trackColor,
                topLeft = Offset(x, 0f),
                size = Size(barWidth, chartHeight),
                cornerRadius = CornerRadius(8f, 8f),
              )
              if (point.count > 0) {
                val ratio = point.count.toFloat() / maxVal.toFloat()
                val barHeight = (chartHeight * ratio).coerceAtLeast(10f)
                drawRoundRect(
                  color = primary,
                  topLeft = Offset(x, chartHeight - barHeight),
                  size = Size(barWidth, barHeight),
                  cornerRadius = CornerRadius(8f, 8f),
                )
              }
            }
          }
        }
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          series.forEachIndexed { idx, point ->
            if (idx == 0 || idx == series.lastIndex || idx == series.size / 2) {
              Text(
                text = "${point.label} (${point.count})",
                style = MaterialTheme.typography.labelSmall,
                color = labelColor,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
fun AiSampleNoticeBanner(modifier: Modifier = Modifier) {
  Surface(
    modifier = modifier.fillMaxWidth().semantics(mergeDescendants = true) {},
    color = MaterialTheme.colorScheme.secondaryContainer,
    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
    shape = MaterialTheme.shapes.medium,
  ) {
    Row(
      modifier = Modifier.padding(12.dp),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Icon(
        imageVector = Icons.Outlined.AutoAwesome,
        contentDescription = null,
        modifier = Modifier.size(20.dp),
      )
      Text(
        text = stringResource(R.string.ai_firebase_notice),
        style = MaterialTheme.typography.bodySmall,
      )
    }
  }
}

@Composable
fun InfoNoticeBanner(
  text: String,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier.fillMaxWidth(),
    color = MaterialTheme.colorScheme.surfaceVariant,
    contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
    shape = MaterialTheme.shapes.small,
  ) {
    Row(
      modifier = Modifier.padding(10.dp),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Icon(
        imageVector = Icons.Outlined.Info,
        contentDescription = null,
        modifier = Modifier.size(18.dp),
      )
      Text(text = text, style = MaterialTheme.typography.bodySmall)
    }
  }
}

@Composable
fun EmptyStateCard(
  icon: ImageVector,
  title: String,
  subtitle: String,
  actionLabel: String? = null,
  onAction: (() -> Unit)? = null,
  modifier: Modifier = Modifier,
) {
  Card(
    modifier = modifier.fillMaxWidth(),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(24.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(36.dp),
      )
      Text(text = title, style = MaterialTheme.typography.titleMedium)
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      if (actionLabel != null && onAction != null) {
        Spacer(modifier = Modifier.height(4.dp))
        OutlinedButton(onClick = onAction) { Text(actionLabel) }
      }
    }
  }
}
