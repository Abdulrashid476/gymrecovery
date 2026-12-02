package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.PaymentEntity
import com.example.domain.DateRangePreset
import com.example.domain.MemberWithMetrics
import com.example.ui.components.DateRangeSelectorBar
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.InfoNoticeBanner
import com.example.ui.components.KpiMetricCard
import com.example.ui.components.StatusPill
import com.example.ui.viewmodel.GymWorkspaceUiState
import com.example.util.DateUtils

@Composable
fun PaymentsScreen(
  state: GymWorkspaceUiState,
  onSearchChange: (String) -> Unit,
  onSelectDatePreset: (DateRangePreset) -> Unit,
  onApplyCustomRange: (String, String) -> String?,
  onSavePayment: (
    paymentId: Long?,
    memberId: Long,
    amountDollarsText: String,
    dateIso: String,
    method: String,
    status: String,
    membershipPlan: String,
    description: String,
    onResult: (String?) -> Unit,
  ) -> Unit,
) {
  var showAddDialog by remember { mutableStateOf(false) }
  var editingPayment by remember { mutableStateOf<PaymentEntity?>(null) }

  val metrics = state.dashboardMetrics

  Box(modifier = Modifier.fillMaxSize().testTag("payments_screen")) {
    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 88.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      item { InfoNoticeBanner(text = stringResource(R.string.payment_ledger_notice)) }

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
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            KpiMetricCard(
              title = "Paid Revenue",
              value = DateUtils.formatCurrencyCents(metrics.paidRevenueInRangeCents),
              subtitle = "${state.paymentItems.count { it.payment.status == "PAID" }} paid records",
              icon = Icons.Outlined.Payments,
              accentColor = MaterialTheme.colorScheme.primary,
              modifier = Modifier.weight(1f),
            )
            KpiMetricCard(
              title = "Pending",
              value = DateUtils.formatCurrencyCents(metrics.pendingPaymentsCents),
              subtitle = "${DateUtils.formatCurrencyCents(metrics.refundedInRangeCents)} refunded",
              icon = Icons.Outlined.Payments,
              accentColor = MaterialTheme.colorScheme.tertiary,
              modifier = Modifier.weight(1f),
            )
          }
        }
      }

      item {
        OutlinedTextField(
          value = state.paymentSearchQuery,
          onValueChange = onSearchChange,
          placeholder = { Text("Search member, plan, method, or status...") },
          leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("payments_search_input"),
        )
      }

      if (state.paymentItems.isEmpty()) {
        item {
          EmptyStateCard(
            icon = Icons.Outlined.Payments,
            title = "No Payment Records",
            subtitle =
              if (state.allMembers.isEmpty()) "Add a member first, then record membership payments here."
              else "Tap + to record a cash, bank transfer, or external POS payment.",
            actionLabel = if (state.allMembers.isNotEmpty()) "Record Payment" else null,
            onAction = if (state.allMembers.isNotEmpty()) ({ showAddDialog = true }) else null,
          )
        }
      } else {
        items(state.paymentItems, key = { it.payment.id }) { item ->
          Card(
            modifier =
              Modifier.fillMaxWidth().clickable { editingPayment = item.payment },
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(14.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(item.memberName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text(
                  "${item.payment.membershipPlan} • ${DateUtils.epochDayToDisplay(item.payment.paymentDateEpochDay)} • ${item.payment.method}",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (item.payment.description.isNotBlank()) {
                  Text(
                    item.payment.description,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
              Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                  DateUtils.formatCurrencyCents(item.payment.amountCents),
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                )
                StatusPill(
                  text = item.payment.status,
                  containerColor =
                    when (item.payment.status) {
                      "PAID" -> MaterialTheme.colorScheme.primaryContainer
                      "REFUNDED" -> MaterialTheme.colorScheme.errorContainer
                      else -> MaterialTheme.colorScheme.tertiaryContainer
                    },
                  contentColor =
                    when (item.payment.status) {
                      "PAID" -> MaterialTheme.colorScheme.onPrimaryContainer
                      "REFUNDED" -> MaterialTheme.colorScheme.onErrorContainer
                      else -> MaterialTheme.colorScheme.onTertiaryContainer
                    },
                )
              }
            }
          }
        }
      }
    }

    if (state.allMembers.isNotEmpty()) {
      FloatingActionButton(
        onClick = { showAddDialog = true },
        modifier =
          Modifier.align(Alignment.BottomEnd)
            .padding(16.dp)
            .testTag("payment_add_fab"),
      ) {
        Icon(Icons.Outlined.Add, contentDescription = "Record payment")
      }
    }
  }

  if (showAddDialog || editingPayment != null) {
    PaymentEditorDialog(
      existing = editingPayment,
      members = state.allMembers,
      preselectedMemberId = editingPayment?.memberId,
      onDismiss = {
        showAddDialog = false
        editingPayment = null
      },
      onSave = { pId, memberId, amount, dateIso, method, status, plan, desc, cb ->
        onSavePayment(pId, memberId, amount, dateIso, method, status, plan, desc) { err ->
          if (err == null) {
            showAddDialog = false
            editingPayment = null
          }
          cb(err)
        }
      },
    )
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PaymentEditorDialog(
  existing: PaymentEntity?,
  members: List<MemberWithMetrics>,
  preselectedMemberId: Long?,
  onDismiss: () -> Unit,
  onSave: (
    paymentId: Long?,
    memberId: Long,
    amountDollarsText: String,
    dateIso: String,
    method: String,
    status: String,
    membershipPlan: String,
    description: String,
    onResult: (String?) -> Unit,
  ) -> Unit,
) {
  val initialMember =
    members.firstOrNull { it.member.id == (preselectedMemberId ?: existing?.memberId) }
      ?: members.firstOrNull()
  var selectedMemberId by remember { mutableStateOf(initialMember?.member?.id ?: 0L) }
  var memberDropdownExpanded by remember { mutableStateOf(false) }
  var amountText by remember {
    mutableStateOf(
      if (existing != null) String.format(java.util.Locale.US, "%.2f", existing.amountCents / 100.0)
      else if (initialMember != null)
        String.format(java.util.Locale.US, "%.2f", initialMember.member.monthlyRateCents / 100.0)
      else "89.00"
    )
  }
  var dateIso by remember {
    mutableStateOf(DateUtils.epochDayToIso(existing?.paymentDateEpochDay ?: DateUtils.todayEpochDay()))
  }
  var method by remember { mutableStateOf(existing?.method ?: "EXTERNAL_POS") }
  var status by remember { mutableStateOf(existing?.status ?: "PAID") }
  var plan by remember { mutableStateOf(existing?.membershipPlan ?: initialMember?.member?.planName ?: "") }
  var description by remember { mutableStateOf(existing?.description ?: "") }
  var errorText by remember { mutableStateOf<String?>(null) }

  val selectedMemberName =
    members.firstOrNull { it.member.id == selectedMemberId }?.member?.fullName ?: "Select Member"

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(if (existing == null) "Record Payment" else "Edit Payment") },
    text = {
      Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        ExposedDropdownMenuBox(
          expanded = memberDropdownExpanded,
          onExpandedChange = { memberDropdownExpanded = it },
        ) {
          OutlinedTextField(
            value = selectedMemberName,
            onValueChange = {},
            readOnly = true,
            label = { Text("Member *") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = memberDropdownExpanded) },
            modifier =
              Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable)
                .fillMaxWidth(),
          )
          ExposedDropdownMenu(
            expanded = memberDropdownExpanded,
            onDismissRequest = { memberDropdownExpanded = false },
          ) {
            members.forEach { m ->
              DropdownMenuItem(
                text = { Text("${m.member.fullName} (${m.member.planName})") },
                onClick = {
                  selectedMemberId = m.member.id
                  if (existing == null) {
                    plan = m.member.planName
                    amountText =
                      String.format(java.util.Locale.US, "%.2f", m.member.monthlyRateCents / 100.0)
                  }
                  memberDropdownExpanded = false
                },
              )
            }
          }
        }

        OutlinedTextField(
          value = amountText,
          onValueChange = { amountText = it },
          label = { Text("Amount (USD) *") },
          singleLine = true,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          modifier = Modifier.fillMaxWidth().testTag("payment_form_amount"),
        )
        OutlinedTextField(
          value = dateIso,
          onValueChange = { dateIso = it },
          label = { Text("Date (YYYY-MM-DD)") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        Text("Method", style = MaterialTheme.typography.labelMedium)
        Row(
          modifier = Modifier.horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          listOf("EXTERNAL_POS", "CASH", "BANK_TRANSFER", "CHECK", "OTHER").forEach { m ->
            FilterChip(
              selected = method == m,
              onClick = { method = m },
              label = { Text(m.replace('_', ' ')) },
            )
          }
        }
        Text("Status", style = MaterialTheme.typography.labelMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          listOf("PAID", "PENDING", "REFUNDED").forEach { s ->
            FilterChip(
              selected = status == s,
              onClick = { status = s },
              label = { Text(s) },
            )
          }
        }
        OutlinedTextField(
          value = plan,
          onValueChange = { plan = it },
          label = { Text("Membership Plan") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = description,
          onValueChange = { description = it },
          label = { Text("Description / Receipt Note") },
          singleLine = true,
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
          onSave(existing?.id, selectedMemberId, amountText, dateIso, method, status, plan, description) { err ->
            errorText = err
          }
        },
        modifier = Modifier.testTag("payment_save_button"),
      ) {
        Text("Save Payment")
      }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
  )
}
