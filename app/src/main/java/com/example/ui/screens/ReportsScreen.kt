package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.DateRangePreset
import com.example.ui.components.AiSampleNoticeBanner
import com.example.ui.components.DateRangeSelectorBar
import com.example.ui.viewmodel.GymWorkspaceUiState
import com.example.util.DateUtils

@Composable
fun ReportsScreen(
  state: GymWorkspaceUiState,
  onSelectDatePreset: (DateRangePreset) -> Unit,
  onApplyCustomRange: (String, String) -> String?,
  onSummarizeReport: () -> Unit,
  buildMembersCsv: () -> String,
  buildPaymentsCsv: () -> String,
  buildAttendanceCsv: () -> String,
  onShowMessage: (String) -> Unit,
) {
  val context = LocalContext.current
  var pendingCsvContent by remember { mutableStateOf("") }

  val createDocumentLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
      if (uri != null) {
        try {
          context.contentResolver.openOutputStream(uri)?.use { out ->
            out.write(pendingCsvContent.toByteArray(Charsets.UTF_8))
          }
          onShowMessage("CSV report exported successfully.")
        } catch (e: Exception) {
          onShowMessage("Export failed: ${e.localizedMessage ?: "I/O error"}")
        }
      }
    }

  val metrics = state.dashboardMetrics

  LazyColumn(
    modifier = Modifier.fillMaxSize().testTag("reports_screen"),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    item {
      Text("Management Reports & CSV Export", style = MaterialTheme.typography.headlineSmall)
    }

    item {
      DateRangeSelectorBar(
        selectedPreset = state.dateRangePreset,
        customStartEpochDay = state.customStartEpochDay,
        customEndEpochDay = state.customEndEpochDay,
        onSelectPreset = onSelectDatePreset,
        onApplyCustomRange = onApplyCustomRange,
      )
    }

    if (metrics != null) {
      item {
        Card(
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        ) {
          Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Retention & Activity Summary", style = MaterialTheme.typography.titleMedium)
            ReportRow("Retention Health Rate", "${metrics.retentionRatePercent}%")
            ReportRow("Active Members", metrics.activeMembers.toString())
            ReportRow("Inactive Flagged", metrics.inactiveFlaggedCount.toString())
            ReportRow("Expiring Soon / Expired", "${metrics.expiringSoonCount} / ${metrics.expiredCount}")
            ReportRow("Archived Members", metrics.archivedCount.toString())
            HorizontalDivider()
            ReportRow("Check-Ins in Range", metrics.attendanceInRangeCount.toString())
            ReportRow("Unique Attendees", metrics.uniqueAttendeesInRange.toString())
            ReportRow("Paid Revenue in Range", DateUtils.formatCurrencyCents(metrics.paidRevenueInRangeCents))
            ReportRow("Pending Payments", DateUtils.formatCurrencyCents(metrics.pendingPaymentsCents))
          }
        }
      }

      item {
        Card(
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        ) {
          Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Revenue by Membership Plan", style = MaterialTheme.typography.titleMedium)
            if (metrics.planRevenueBreakdown.isEmpty()) {
              Text(
                "No plans recorded yet.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            } else {
              metrics.planRevenueBreakdown.forEach { plan ->
                ReportRow(
                  "${plan.planName} (${plan.memberCount} members)",
                  DateUtils.formatCurrencyCents(plan.revenueCents),
                )
              }
            }
          }
        }
      }
    }

    item {
      Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
      ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text("Export Reports (CSV)", style = MaterialTheme.typography.titleMedium)
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
              onClick = {
                pendingCsvContent = buildMembersCsv()
                createDocumentLauncher.launch("gymrecovery_members.csv")
              },
              modifier = Modifier.weight(1f).testTag("export_members_csv"),
            ) {
              Icon(Icons.Outlined.Download, contentDescription = null)
              Text(" Members", modifier = Modifier.padding(start = 4.dp))
            }
            OutlinedButton(
              onClick = {
                pendingCsvContent = buildPaymentsCsv()
                createDocumentLauncher.launch("gymrecovery_payments.csv")
              },
              modifier = Modifier.weight(1f).testTag("export_payments_csv"),
            ) {
              Icon(Icons.Outlined.Download, contentDescription = null)
              Text(" Payments", modifier = Modifier.padding(start = 4.dp))
            }
          }
          OutlinedButton(
            onClick = {
              pendingCsvContent = buildAttendanceCsv()
              createDocumentLauncher.launch("gymrecovery_attendance.csv")
            },
            modifier = Modifier.fillMaxWidth().testTag("export_attendance_csv"),
          ) {
            Icon(Icons.Outlined.Download, contentDescription = null)
            Text(" Export Attendance CSV", modifier = Modifier.padding(start = 6.dp))
          }
        }
      }
    }

    item { AiSampleNoticeBanner() }

    item {
      Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
      ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text("AI Plain-Language Brief", style = MaterialTheme.typography.titleMedium)
            Button(
              onClick = onSummarizeReport,
              enabled = !state.aiState.isGenerating,
              modifier = Modifier.testTag("summarize_report_button"),
            ) {
              if (state.aiState.isGenerating) {
                CircularProgressIndicator(strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
              } else {
                Icon(Icons.Outlined.AutoAwesome, contentDescription = null)
                Text(" Summarize", modifier = Modifier.padding(start = 6.dp))
              }
            }
          }

          val summary = state.aiState.reportSummary
          if (summary != null) {
            Text(summary.title, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            Text(summary.body, style = MaterialTheme.typography.bodyMedium)
          } else {
            Text(
              "Tap Summarize to turn the active date-range metrics into a concise summary.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun ReportRow(label: String, value: String) {
  Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
    Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
  }
}
