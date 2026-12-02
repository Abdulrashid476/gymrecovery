package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.HowToReg
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.DateRangePreset
import com.example.ui.components.DateRangeSelectorBar
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusPill
import com.example.ui.viewmodel.GymWorkspaceUiState
import com.example.util.DateUtils

@Composable
fun AttendanceScreen(
  state: GymWorkspaceUiState,
  onSelectDatePreset: (DateRangePreset) -> Unit,
  onApplyCustomRange: (String, String) -> String?,
  onRecordCheckIn: (memberId: Long, memberName: String, source: String) -> Unit,
  onForceDuplicateCheckIn: () -> Unit,
  onDismissDuplicatePrompt: () -> Unit,
) {
  var checkInSearch by remember { mutableStateOf("") }
  var selectedSource by remember { mutableStateOf("FRONT_DESK") }

  val checkInCandidates =
    remember(state.allMembers, checkInSearch) {
      val q = checkInSearch.trim().lowercase()
      state.allMembers
        .filter { it.member.status != "ARCHIVED" }
        .filter {
          q.isEmpty() ||
            it.member.fullName.lowercase().contains(q) ||
            it.member.planName.lowercase().contains(q)
        }
        .take(5)
    }

  LazyColumn(
    modifier = Modifier.fillMaxSize().testTag("attendance_screen"),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    item {
      Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
      ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text("Quick Member Check-In", style = MaterialTheme.typography.titleMedium)
          Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            listOf("FRONT_DESK", "KIOSK", "MANUAL").forEach { src ->
              FilterChip(
                selected = selectedSource == src,
                onClick = { selectedSource = src },
                label = { Text(src.replace('_', ' ')) },
              )
            }
          }
          OutlinedTextField(
            value = checkInSearch,
            onValueChange = { checkInSearch = it },
            placeholder = { Text("Type member name to check in...") },
            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("attendance_search_input"),
          )

          if (checkInCandidates.isEmpty()) {
            Text(
              "No active members match your search.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          } else {
            checkInCandidates.forEach { m ->
              Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(m.member.fullName, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                  Text(
                    m.member.planName + if (m.isExpired) " (Expired)" else "",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (m.isExpired) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                Button(
                  onClick = { onRecordCheckIn(m.member.id, m.member.fullName, selectedSource) },
                  modifier = Modifier.testTag("checkin_btn_${m.member.id}"),
                ) {
                  Text("Check In")
                }
              }
            }
          }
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

    item {
      val metrics = state.dashboardMetrics
      Text(
        text =
          "Attendance Log (${state.attendanceItems.size} check-ins • ${metrics?.uniqueAttendeesInRange ?: 0} unique members)",
        style = MaterialTheme.typography.titleMedium,
      )
    }

    if (state.attendanceItems.isEmpty()) {
      item {
        EmptyStateCard(
          icon = Icons.Outlined.HowToReg,
          title = "No Check-Ins Yet",
          subtitle = "Record a member check-in above to populate your attendance history.",
        )
      }
    } else {
      items(state.attendanceItems, key = { it.attendance.id }) { item ->
        Card(
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(item.memberName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
              Text(
                "${item.memberPlan} • ${DateUtils.formatDateTime(item.attendance.checkInEpochMs)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            StatusPill(
              text = item.attendance.source.replace('_', ' '),
              containerColor = MaterialTheme.colorScheme.secondaryContainer,
              contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            )
          }
        }
      }
    }
  }

  val dup = state.duplicatePrompt
  if (dup != null) {
    AlertDialog(
      onDismissRequest = onDismissDuplicatePrompt,
      modifier = Modifier.testTag("duplicate_checkin_dialog"),
      title = { Text("Duplicate Check-In Detected") },
      text = {
        Text(
          "${dup.memberName} already checked in today at ${dup.existingTimeFormatted}. Do you want to record a second visit anyway?"
        )
      },
      confirmButton = {
        Button(
          onClick = onForceDuplicateCheckIn,
          modifier = Modifier.testTag("force_duplicate_checkin_button"),
        ) {
          Text("Record 2nd Visit")
        }
      },
      dismissButton = {
        TextButton(onClick = onDismissDuplicatePrompt) { Text("Cancel") }
      },
    )
  }
}
