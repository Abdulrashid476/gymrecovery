package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.MemberEntity
import com.example.domain.MemberFilter
import com.example.domain.MemberWithMetrics
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusPill
import com.example.ui.viewmodel.GymWorkspaceUiState
import com.example.util.DateUtils

@Composable
fun MembersScreen(
  state: GymWorkspaceUiState,
  onSearchChange: (String) -> Unit,
  onFilterChange: (MemberFilter) -> Unit,
  onSaveMember: (
    memberId: Long?,
    fullName: String,
    email: String,
    phone: String,
    planName: String,
    monthlyRateDollarsText: String,
    startDateIso: String,
    endDateIso: String,
    status: String,
    emergencyContactName: String,
    emergencyContactPhone: String,
    notes: String,
    onResult: (String?) -> Unit,
  ) -> Unit,
  onOpenMemberDetail: (Long) -> Unit,
) {
  var showAddDialog by remember { mutableStateOf(false) }

  Box(modifier = Modifier.fillMaxSize().testTag("members_screen")) {
    Column(modifier = Modifier.fillMaxSize()) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        OutlinedTextField(
          value = state.memberSearchQuery,
          onValueChange = onSearchChange,
          placeholder = { Text("Search name, email, phone, or plan...") },
          leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("members_search_input"),
        )

        Row(
          modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          MemberFilter.entries.forEach { filter ->
            FilterChip(
              selected = state.memberFilter == filter,
              onClick = { onFilterChange(filter) },
              label = { Text(filter.label) },
              modifier = Modifier.testTag("member_filter_${filter.name.lowercase()}"),
            )
          }
        }
      }

      if (state.filteredMembers.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize().padding(16.dp)) {
          EmptyStateCard(
            icon = Icons.Outlined.Group,
            title = "No matching members",
            subtitle =
              if (state.allMembers.isEmpty()) {
                "Add your first gym member to track visits, renewals, and payments."
              } else {
                "Try clearing your search or switching the membership filter."
              },
            actionLabel = "Add Member",
            onAction = { showAddDialog = true },
          )
        }
      } else {
        LazyColumn(
          modifier = Modifier.fillMaxSize(),
          contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 88.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          items(state.filteredMembers, key = { it.member.id }) { item ->
            MemberRowCard(item = item, onClick = { onOpenMemberDetail(item.member.id) })
          }
        }
      }
    }

    FloatingActionButton(
      onClick = { showAddDialog = true },
      modifier =
        Modifier.align(Alignment.BottomEnd)
          .padding(16.dp)
          .testTag("member_add_fab"),
    ) {
      Icon(Icons.Outlined.Add, contentDescription = "Add member")
    }
  }

  if (showAddDialog) {
    MemberEditorDialog(
      existing = null,
      onDismiss = { showAddDialog = false },
      onSave = { name, email, phone, plan, rate, start, end, status, eName, ePhone, notes, cb ->
        onSaveMember(null, name, email, phone, plan, rate, start, end, status, eName, ePhone, notes) { err ->
          if (err == null) showAddDialog = false
          cb(err)
        }
      },
    )
  }
}

@Composable
private fun MemberRowCard(
  item: MemberWithMetrics,
  onClick: () -> Unit,
) {
  Card(
    modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).testTag("member_card_${item.member.id}"),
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
          Text(
            text = item.member.fullName,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
          )
          Text(
            text = "${item.member.planName} • ${DateUtils.formatCurrencyCents(item.member.monthlyRateCents)}/mo",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        MemberStatusBadge(item = item)
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text =
            "Ends ${DateUtils.epochDayToDisplay(item.member.endDateEpochDay)} • " +
              (item.lastCheckInEpochMs?.let { "Last visit ${DateUtils.formatShortDay(DateUtils.epochDayFromMillis(it))}" }
                ?: "No visits yet"),
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          if (item.isInactiveFlagged) {
            StatusPill(
              text = "INACTIVE ${item.effectiveDaysInactive}D",
              containerColor = MaterialTheme.colorScheme.errorContainer,
              contentColor = MaterialTheme.colorScheme.onErrorContainer,
            )
          }
          if (item.member.isSampleData) {
            StatusPill(
              text = "SAMPLE",
              containerColor = MaterialTheme.colorScheme.surfaceVariant,
              contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    }
  }
}

@Composable
fun MemberStatusBadge(item: MemberWithMetrics) {
  val (label, bg, fg) =
    when {
      item.member.status == "ARCHIVED" ->
        Triple(
          "ARCHIVED",
          MaterialTheme.colorScheme.surfaceVariant,
          MaterialTheme.colorScheme.onSurfaceVariant,
        )
      item.isExpired ->
        Triple(
          "EXPIRED",
          MaterialTheme.colorScheme.errorContainer,
          MaterialTheme.colorScheme.onErrorContainer,
        )
      item.isExpiringSoon ->
        Triple(
          "EXPIRES ${item.daysUntilExpiry}D",
          MaterialTheme.colorScheme.tertiaryContainer,
          MaterialTheme.colorScheme.onTertiaryContainer,
        )
      item.member.status == "PAUSED" ->
        Triple(
          "PAUSED",
          MaterialTheme.colorScheme.secondaryContainer,
          MaterialTheme.colorScheme.onSecondaryContainer,
        )
      else ->
        Triple(
          "ACTIVE",
          MaterialTheme.colorScheme.primaryContainer,
          MaterialTheme.colorScheme.onPrimaryContainer,
        )
    }
  StatusPill(text = label, containerColor = bg, contentColor = fg)
}

@Composable
fun MemberEditorDialog(
  existing: MemberEntity?,
  onDismiss: () -> Unit,
  onSave: (
    fullName: String,
    email: String,
    phone: String,
    planName: String,
    monthlyRateDollarsText: String,
    startDateIso: String,
    endDateIso: String,
    status: String,
    emergencyContactName: String,
    emergencyContactPhone: String,
    notes: String,
    onResult: (String?) -> Unit,
  ) -> Unit,
) {
  val today = DateUtils.todayEpochDay()
  var fullName by remember { mutableStateOf(existing?.fullName ?: "") }
  var email by remember { mutableStateOf(existing?.email ?: "") }
  var phone by remember { mutableStateOf(existing?.phone ?: "") }
  var planName by remember { mutableStateOf(existing?.planName ?: "Monthly Unlimited") }
  var rateText by remember {
    mutableStateOf(
      if (existing != null) String.format(java.util.Locale.US, "%.2f", existing.monthlyRateCents / 100.0)
      else "89.00"
    )
  }
  var startIso by remember {
    mutableStateOf(DateUtils.epochDayToIso(existing?.startDateEpochDay ?: today))
  }
  var endIso by remember {
    mutableStateOf(DateUtils.epochDayToIso(existing?.endDateEpochDay ?: (today + 30)))
  }
  var status by remember { mutableStateOf(existing?.status ?: "ACTIVE") }
  var emergencyName by remember { mutableStateOf(existing?.emergencyContactName ?: "") }
  var emergencyPhone by remember { mutableStateOf(existing?.emergencyContactPhone ?: "") }
  var notes by remember { mutableStateOf(existing?.notes ?: "") }
  var errorText by remember { mutableStateOf<String?>(null) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(if (existing == null) "New Gym Member" else "Edit Member") },
    text = {
      Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        OutlinedTextField(
          value = fullName,
          onValueChange = { fullName = it },
          label = { Text("Full Name *") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("member_form_name"),
        )
        OutlinedTextField(
          value = email,
          onValueChange = { email = it },
          label = { Text("Email") },
          singleLine = true,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
          modifier = Modifier.fillMaxWidth().testTag("member_form_email"),
        )
        OutlinedTextField(
          value = phone,
          onValueChange = { phone = it },
          label = { Text("Phone") },
          singleLine = true,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
          modifier = Modifier.fillMaxWidth().testTag("member_form_phone"),
        )
        OutlinedTextField(
          value = planName,
          onValueChange = { planName = it },
          label = { Text("Membership Plan *") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("member_form_plan"),
        )
        OutlinedTextField(
          value = rateText,
          onValueChange = { rateText = it },
          label = { Text("Monthly Rate (USD) *") },
          singleLine = true,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          modifier = Modifier.fillMaxWidth().testTag("member_form_rate"),
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(
            value = startIso,
            onValueChange = { startIso = it },
            label = { Text("Start (YYYY-MM-DD)") },
            singleLine = true,
            modifier = Modifier.weight(1f).testTag("member_form_start"),
          )
          OutlinedTextField(
            value = endIso,
            onValueChange = { endIso = it },
            label = { Text("End (YYYY-MM-DD)") },
            singleLine = true,
            modifier = Modifier.weight(1f).testTag("member_form_end"),
          )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          listOf("ACTIVE", "PAUSED", "ARCHIVED").forEach { option ->
            FilterChip(
              selected = status == option,
              onClick = { status = option },
              label = { Text(option) },
            )
          }
        }
        OutlinedTextField(
          value = emergencyName,
          onValueChange = { emergencyName = it },
          label = { Text("Emergency Contact Name") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = emergencyPhone,
          onValueChange = { emergencyPhone = it },
          label = { Text("Emergency Contact Phone") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = notes,
          onValueChange = { notes = it },
          label = { Text("Owner Notes (Private — never sent to AI)") },
          minLines = 2,
          modifier = Modifier.fillMaxWidth(),
        )
        if (errorText != null) {
          Text(
            text = errorText!!,
            color = MaterialTheme.colorScheme.error,
            style = MaterialTheme.typography.bodySmall,
          )
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          onSave(
            fullName,
            email,
            phone,
            planName,
            rateText,
            startIso,
            endIso,
            status,
            emergencyName,
            emergencyPhone,
            notes,
          ) { err -> errorText = err }
        },
        modifier = Modifier.testTag("member_save_button"),
      ) {
        Text("Save")
      }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
  )
}
