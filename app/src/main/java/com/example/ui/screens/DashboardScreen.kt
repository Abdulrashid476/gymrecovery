package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AttachMoney
import androidx.compose.material.icons.outlined.EventRepeat
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.HowToReg
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.PersonOff
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.DateRangePreset
import com.example.domain.MemberFilter
import com.example.ui.components.AttendanceSparkChart
import com.example.ui.components.DateRangeSelectorBar
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.KpiMetricCard
import com.example.ui.components.StatusPill
import com.example.ui.viewmodel.GymWorkspaceUiState
import com.example.util.DateUtils

@Composable
fun DashboardScreen(
  state: GymWorkspaceUiState,
  onSelectDatePreset: (DateRangePreset) -> Unit,
  onApplyCustomRange: (String, String) -> String?,
  onNavigateMembersWithFilter: (MemberFilter) -> Unit,
  onOpenMemberDetail: (Long) -> Unit,
  onNavigateAttendance: () -> Unit,
  onNavigateRenewals: () -> Unit,
  onNavigatePayments: () -> Unit,
  onNavigateAi: () -> Unit,
) {
  val metrics = state.dashboardMetrics
  val owner = state.owner

  LazyColumn(
    modifier = Modifier.fillMaxSize().testTag("dashboard_screen"),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = owner?.gymName ?: "Gym Overview",
            style = MaterialTheme.typography.headlineMedium,
          )
          Text(
            text = "Owner: ${owner?.fullName ?: ""} • Inactivity threshold: ${owner?.inactivityThresholdDays ?: 14}d",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        if (owner?.isDemoAccount == true || state.allMembers.any { it.member.isSampleData }) {
          StatusPill(
            text = "SAMPLE DATA",
            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
            contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
          )
        }
      }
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
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
          val twoColWidth = (maxWidth - 12.dp) / 2
          val fourColWidth = (maxWidth - 36.dp) / 4
          val isWide = maxWidth >= 700.dp
          val cardWidth = if (isWide) fourColWidth else twoColWidth

          Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              KpiMetricCard(
                title = "Active Members",
                value = metrics.activeMembers.toString(),
                subtitle = "${metrics.totalMembers} total non-archived",
                icon = Icons.Outlined.Group,
                accentColor = MaterialTheme.colorScheme.primary,
                onClick = { onNavigateMembersWithFilter(MemberFilter.ACTIVE) },
                modifier = Modifier.width(cardWidth),
                testTag = "kpi_active_members",
              )
              KpiMetricCard(
                title = "Inactive Flagged",
                value = metrics.inactiveFlaggedCount.toString(),
                subtitle = "No visit >= ${owner?.inactivityThresholdDays ?: 14}d",
                icon = Icons.Outlined.PersonOff,
                accentColor = MaterialTheme.colorScheme.error,
                onClick = { onNavigateMembersWithFilter(MemberFilter.INACTIVE) },
                modifier = Modifier.width(cardWidth),
                testTag = "kpi_inactive_members",
              )
              if (isWide) {
                KpiMetricCard(
                  title = "Renewals Due",
                  value = (metrics.expiringSoonCount + metrics.expiredCount).toString(),
                  subtitle = "${metrics.expiringSoonCount} soon • ${metrics.expiredCount} expired",
                  icon = Icons.Outlined.EventRepeat,
                  accentColor = MaterialTheme.colorScheme.tertiary,
                  onClick = onNavigateRenewals,
                  modifier = Modifier.width(cardWidth),
                  testTag = "kpi_renewals_due",
                )
                KpiMetricCard(
                  title = "Paid Revenue",
                  value = DateUtils.formatCurrencyCents(metrics.paidRevenueInRangeCents),
                  subtitle = "${DateUtils.formatCurrencyCents(metrics.pendingPaymentsCents)} pending",
                  icon = Icons.Outlined.AttachMoney,
                  accentColor = MaterialTheme.colorScheme.secondary,
                  onClick = onNavigatePayments,
                  modifier = Modifier.width(cardWidth),
                  testTag = "kpi_revenue",
                )
              }
            }

            if (!isWide) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                KpiMetricCard(
                  title = "Renewals Due",
                  value = (metrics.expiringSoonCount + metrics.expiredCount).toString(),
                  subtitle = "${metrics.expiringSoonCount} soon • ${metrics.expiredCount} expired",
                  icon = Icons.Outlined.EventRepeat,
                  accentColor = MaterialTheme.colorScheme.tertiary,
                  onClick = onNavigateRenewals,
                  modifier = Modifier.width(cardWidth),
                  testTag = "kpi_renewals_due",
                )
                KpiMetricCard(
                  title = "Paid Revenue",
                  value = DateUtils.formatCurrencyCents(metrics.paidRevenueInRangeCents),
                  subtitle = "${DateUtils.formatCurrencyCents(metrics.pendingPaymentsCents)} pending",
                  icon = Icons.Outlined.AttachMoney,
                  accentColor = MaterialTheme.colorScheme.secondary,
                  onClick = onNavigatePayments,
                  modifier = Modifier.width(cardWidth),
                  testTag = "kpi_revenue",
                )
              }
            }
          }
        }
      }

      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Button(
            onClick = onNavigateAttendance,
            modifier = Modifier.weight(1f).testTag("quick_checkin_button"),
          ) {
            Icon(Icons.Outlined.HowToReg, contentDescription = null)
            Text(" Check-In", modifier = Modifier.padding(start = 6.dp))
          }
          OutlinedButton(
            onClick = onNavigateAi,
            modifier = Modifier.weight(1f).testTag("quick_ai_insights_button"),
          ) {
            Text("AI Retention Brief")
          }
        }
      }

      item { AttendanceSparkChart(series = metrics.dailyAttendanceSeries) }
    }

    item {
      SectionHeaderRow(
        title = "Inactive Member Watchlist",
        actionLabel = "View All (${state.inactiveWatchlist.size})",
        onAction = onNavigateRenewals,
      )
    }

    if (state.inactiveWatchlist.isEmpty()) {
      item {
        EmptyStateCard(
          icon = Icons.Outlined.HowToReg,
          title = "No Inactive Flags",
          subtitle = "Every active member has visited within your threshold, or add members to start tracking.",
          actionLabel = "Manage Members",
          onAction = { onNavigateMembersWithFilter(MemberFilter.ALL) },
        )
      }
    } else {
      items(count = state.inactiveWatchlist.take(3).size) { idx ->
        val m = state.inactiveWatchlist[idx]
        Card(
          modifier = Modifier.fillMaxWidth().clickable { onOpenMemberDetail(m.member.id) },
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
              Text(m.member.fullName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
              Text(
                text = m.inactivityReason ?: "Inactive",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
              )
              Text(
                text =
                  "Last visit: " +
                    (m.lastCheckInEpochMs?.let { DateUtils.formatDateTime(it) } ?: "Never"),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            StatusPill(
              text = "${m.effectiveDaysInactive}d away",
              containerColor = MaterialTheme.colorScheme.errorContainer,
              contentColor = MaterialTheme.colorScheme.onErrorContainer,
            )
          }
        }
      }
    }

    item {
      SectionHeaderRow(
        title = "Upcoming & Expired Renewals",
        actionLabel = "Open Queue (${state.renewalWatchlist.size})",
        onAction = onNavigateRenewals,
      )
    }

    if (state.renewalWatchlist.isEmpty()) {
      item {
        EmptyStateCard(
          icon = Icons.Outlined.NotificationsActive,
          title = "No Renewals Due Soon",
          subtitle = "Memberships expiring within ${owner?.expiringSoonWindowDays ?: 7} days will appear here automatically.",
        )
      }
    } else {
      items(count = state.renewalWatchlist.take(3).size) { idx ->
        val m = state.renewalWatchlist[idx]
        Card(
          modifier = Modifier.fillMaxWidth().clickable { onOpenMemberDetail(m.member.id) },
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
              Text(m.member.fullName, style = MaterialTheme.typography.titleSmall)
              Text(
                text = "${m.member.planName} • Ends ${DateUtils.epochDayToDisplay(m.member.endDateEpochDay)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            StatusPill(
              text = if (m.isExpired) "EXPIRED" else "IN ${m.daysUntilExpiry}D",
              containerColor =
                if (m.isExpired) MaterialTheme.colorScheme.errorContainer
                else MaterialTheme.colorScheme.tertiaryContainer,
              contentColor =
                if (m.isExpired) MaterialTheme.colorScheme.onErrorContainer
                else MaterialTheme.colorScheme.onTertiaryContainer,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun SectionHeaderRow(
  title: String,
  actionLabel: String,
  onAction: () -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(title, style = MaterialTheme.typography.titleMedium)
    Text(
      text = actionLabel,
      style = MaterialTheme.typography.labelLarge,
      color = MaterialTheme.colorScheme.primary,
      modifier = Modifier.clickable(onClick = onAction).padding(4.dp),
    )
  }
}
