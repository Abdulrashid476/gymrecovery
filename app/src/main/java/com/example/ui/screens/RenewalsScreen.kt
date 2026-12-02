package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.EventRepeat
import androidx.compose.material.icons.outlined.PersonOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.MemberWithMetrics
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.InfoNoticeBanner
import com.example.ui.components.StatusPill
import com.example.ui.viewmodel.GymWorkspaceUiState
import com.example.util.DateUtils

@Composable
fun RenewalsScreen(
  state: GymWorkspaceUiState,
  onMarkFollowUpCompleted: (MemberWithMetrics, String) -> Unit,
  onUpdateReminderStatus: (MemberWithMetrics, String) -> Unit,
  onRenew30Days: (Long, String) -> Unit,
  onDraftMessage: (Long) -> Unit,
  onOpenMemberDetail: (Long) -> Unit,
) {
  var selectedTab by remember { mutableIntStateOf(0) }
  var followUpTarget by remember { mutableStateOf<MemberWithMetrics?>(null) }

  Column(modifier = Modifier.fillMaxSize().testTag("renewals_screen")) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        SegmentedButton(
          selected = selectedTab == 0,
          onClick = { selectedTab = 0 },
          shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
          modifier = Modifier.testTag("tab_inactive_watchlist"),
        ) {
          Text("Inactive (${state.inactiveWatchlist.size})")
        }
        SegmentedButton(
          selected = selectedTab == 1,
          onClick = { selectedTab = 1 },
          shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
          modifier = Modifier.testTag("tab_renewal_reminders"),
        ) {
          Text("Renewals (${state.renewalWatchlist.size})")
        }
      }
      InfoNoticeBanner(text = stringResource(R.string.reminder_manual_notice))
    }

    if (selectedTab == 0) {
      if (state.inactiveWatchlist.isEmpty()) {
        EmptyStateCard(
          icon = Icons.Outlined.PersonOff,
          title = "No Inactive Members",
          subtitle = "Members who exceed ${state.owner?.inactivityThresholdDays ?: 14} days without a check-in will appear here.",
          modifier = Modifier.padding(16.dp),
        )
      } else {
        LazyColumn(
          modifier = Modifier.fillMaxSize(),
          contentPadding = PaddingValues(16.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          items(state.inactiveWatchlist, key = { "in_${it.member.id}" }) { m ->
            Card(
              modifier = Modifier.fillMaxWidth().clickable { onOpenMemberDetail(m.member.id) },
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            ) {
              Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Column(modifier = Modifier.weight(1f)) {
                    Text(m.member.fullName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text(
                      "${m.member.planName} • ${m.member.phone.ifBlank { m.member.email.ifBlank { "No phone/email" } }}",
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                  StatusPill(
                    text = "${m.effectiveDaysInactive}D AWAY",
                    containerColor = MaterialTheme.colorScheme.errorContainer,
                    contentColor = MaterialTheme.colorScheme.onErrorContainer,
                  )
                }

                Text(
                  text = m.inactivityReason ?: "Inactive threshold exceeded",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.error,
                )
                Text(
                  text =
                    "Last visit: " +
                      (m.lastCheckInEpochMs?.let { DateUtils.formatDateTime(it) } ?: "No visits recorded"),
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                if (m.latestFollowUp != null) {
                  StatusPill(
                    text = "Last follow-up: ${m.latestFollowUp.note}",
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                  )
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                  Button(
                    onClick = { followUpTarget = m },
                    modifier = Modifier.weight(1f).testTag("followup_done_${m.member.id}"),
                  ) {
                    Icon(Icons.Outlined.CheckCircle, contentDescription = null)
                    Text(" Follow-Up", modifier = Modifier.padding(start = 4.dp))
                  }
                  OutlinedButton(
                    onClick = { onDraftMessage(m.member.id) },
                    modifier = Modifier.weight(1f).testTag("inactive_draft_${m.member.id}"),
                  ) {
                    Icon(Icons.Outlined.AutoAwesome, contentDescription = null)
                    Text(" Draft", modifier = Modifier.padding(start = 4.dp))
                  }
                }
              }
            }
          }
        }
      }
    } else {
      if (state.renewalWatchlist.isEmpty()) {
        EmptyStateCard(
          icon = Icons.Outlined.EventRepeat,
          title = "No Expiring or Expired Memberships",
          subtitle = "Memberships within ${state.owner?.expiringSoonWindowDays ?: 7} days of ending or expired appear here.",
          modifier = Modifier.padding(16.dp),
        )
      } else {
        LazyColumn(
          modifier = Modifier.fillMaxSize(),
          contentPadding = PaddingValues(16.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          items(state.renewalWatchlist, key = { "ren_${it.member.id}" }) { m ->
            val reminderStatus = m.latestReminder?.status ?: "PENDING"
            Card(
              modifier = Modifier.fillMaxWidth().clickable { onOpenMemberDetail(m.member.id) },
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            ) {
              Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Column(modifier = Modifier.weight(1f)) {
                    Text(m.member.fullName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text(
                      "${m.member.planName} • Ends ${DateUtils.epochDayToDisplay(m.member.endDateEpochDay)}",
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

                Text(
                  text = "Reminder Status: $reminderStatus",
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.primary,
                )

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                  Button(
                    onClick = { onRenew30Days(m.member.id, m.member.fullName) },
                    modifier = Modifier.weight(1f).testTag("renew_30d_${m.member.id}"),
                  ) {
                    Text("Renew +30d")
                  }
                  OutlinedButton(
                    onClick = { onUpdateReminderStatus(m, "REVIEWED_SENT") },
                    modifier = Modifier.weight(1f),
                  ) {
                    Text("Mark Sent")
                  }
                  OutlinedButton(
                    onClick = { onDraftMessage(m.member.id) },
                    modifier = Modifier.weight(1f),
                  ) {
                    Text("Draft")
                  }
                }
              }
            }
          }
        }
      }
    }
  }

  val target = followUpTarget
  if (target != null) {
    var note by remember { mutableStateOf("") }
    AlertDialog(
      onDismissRequest = { followUpTarget = null },
      title = { Text("Complete Follow-Up") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            "Record outreach note for ${target.member.fullName} (${target.inactivityReason ?: ""}).",
            style = MaterialTheme.typography.bodySmall,
          )
          OutlinedTextField(
            value = note,
            onValueChange = { note = it },
            label = { Text("Follow-up notes") },
            placeholder = { Text("e.g., Called and booked Saturday morning check-in") },
            minLines = 2,
            modifier = Modifier.fillMaxWidth().testTag("followup_note_input"),
          )
        }
      },
      confirmButton = {
        Button(
          onClick = {
            onMarkFollowUpCompleted(target, note)
            followUpTarget = null
          },
          modifier = Modifier.testTag("followup_save_button"),
        ) {
          Text("Mark Completed")
        }
      },
      dismissButton = {
        TextButton(onClick = { followUpTarget = null }) { Text("Cancel") }
      },
    )
  }
}
