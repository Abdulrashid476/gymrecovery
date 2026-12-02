package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.HowToReg
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Unarchive
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusPill
import com.example.ui.viewmodel.GymWorkspaceUiState
import com.example.util.DateUtils

@Composable
fun MemberDetailScreen(
  memberId: Long,
  state: GymWorkspaceUiState,
  onBack: () -> Unit,
  onCheckIn: (Long, String) -> Unit,
  onToggleArchive: (Long, Boolean) -> Unit,
  onRenew30Days: (Long, String) -> Unit,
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
  onDraftMessage: (Long) -> Unit,
) {
  val memberMetrics = state.allMembers.firstOrNull { it.member.id == memberId }
  var showEditDialog by remember { mutableStateOf(false) }
  var showPaymentDialog by remember { mutableStateOf(false) }

  if (memberMetrics == null) {
    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
      IconButton(onClick = onBack) {
        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
      }
      EmptyStateCard(
        icon = Icons.Outlined.CheckCircle,
        title = "Member not found",
        subtitle = "This member does not belong to your gym or was removed.",
        actionLabel = "Go Back",
        onAction = onBack,
      )
    }
    return
  }

  val m = memberMetrics.member
  val memberAttendance =
    state.attendanceItems.filter { it.attendance.memberId == memberId }
  val memberPayments =
    state.paymentItems.filter { it.payment.memberId == memberId }
  val memberFollowUps =
    state.followUps.filter { it.memberId == memberId }

  LazyColumn(
    modifier = Modifier.fillMaxSize().testTag("member_detail_screen"),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back to members")
          }
          Column {
            Text(m.fullName, style = MaterialTheme.typography.headlineSmall)
            Text(m.planName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
          }
        }
        MemberStatusBadge(item = memberMetrics)
      }
    }

    item {
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(
          onClick = { onCheckIn(m.id, m.fullName) },
          enabled = m.status != "ARCHIVED",
          modifier = Modifier.weight(1f).testTag("detail_checkin_button"),
        ) {
          Icon(Icons.Outlined.HowToReg, contentDescription = null)
          Text(" Check In", modifier = Modifier.padding(start = 6.dp))
        }
        OutlinedButton(
          onClick = { showPaymentDialog = true },
          modifier = Modifier.weight(1f).testTag("detail_payment_button"),
        ) {
          Icon(Icons.Outlined.Payments, contentDescription = null)
          Text(" Payment", modifier = Modifier.padding(start = 6.dp))
        }
      }
    }

    item {
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(
          onClick = { showEditDialog = true },
          modifier = Modifier.weight(1f).testTag("detail_edit_button"),
        ) {
          Icon(Icons.Outlined.Edit, contentDescription = null)
          Text(" Edit", modifier = Modifier.padding(start = 4.dp))
        }
        OutlinedButton(
          onClick = { onToggleArchive(m.id, m.status != "ARCHIVED") },
          modifier = Modifier.weight(1f).testTag("detail_archive_button"),
        ) {
          Icon(
            if (m.status == "ARCHIVED") Icons.Outlined.Unarchive else Icons.Outlined.Archive,
            contentDescription = null,
          )
          Text(
            if (m.status == "ARCHIVED") " Restore" else " Archive",
            modifier = Modifier.padding(start = 4.dp),
          )
        }
        OutlinedButton(
          onClick = { onDraftMessage(m.id) },
          modifier = Modifier.weight(1f).testTag("detail_draft_button"),
        ) {
          Icon(Icons.Outlined.AutoAwesome, contentDescription = null)
          Text(" Draft", modifier = Modifier.padding(start = 4.dp))
        }
      }
    }

    if (memberMetrics.isExpired || memberMetrics.isExpiringSoon) {
      item {
        Button(
          onClick = { onRenew30Days(m.id, m.fullName) },
          modifier = Modifier.fillMaxWidth().testTag("detail_renew_button"),
        ) {
          Text("Renew Membership (+30 Days)")
        }
      }
    }

    item {
      Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
      ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text("Profile & Membership", style = MaterialTheme.typography.titleMedium)
          DetailLine("Email", m.email.ifBlank { "—" })
          DetailLine("Phone", m.phone.ifBlank { "—" })
          DetailLine("Monthly Rate", DateUtils.formatCurrencyCents(m.monthlyRateCents))
          DetailLine(
            "Term",
            "${DateUtils.epochDayToDisplay(m.startDateEpochDay)} → ${DateUtils.epochDayToDisplay(m.endDateEpochDay)}",
          )
          DetailLine(
            "Last Visit",
            memberMetrics.lastCheckInEpochMs?.let { DateUtils.formatDateTime(it) } ?: "No visits recorded",
          )
          DetailLine("Total Paid", DateUtils.formatCurrencyCents(memberMetrics.totalPaidCents))
          if (memberMetrics.inactivityReason != null) {
            StatusPill(
              text = memberMetrics.inactivityReason,
              containerColor = MaterialTheme.colorScheme.errorContainer,
              contentColor = MaterialTheme.colorScheme.onErrorContainer,
            )
          }
          HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
          DetailLine(
            "Emergency Contact",
            listOf(m.emergencyContactName, m.emergencyContactPhone).filter { it.isNotBlank() }.joinToString(" • ").ifBlank { "—" },
          )
          DetailLine("Owner Notes", m.notes.ifBlank { "—" })
        }
      }
    }

    item { Text("Attendance History (${memberAttendance.size})", style = MaterialTheme.typography.titleMedium) }
    if (memberAttendance.isEmpty()) {
      item {
        Text(
          "No check-ins in the selected date range.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    } else {
      items(memberAttendance.take(10), key = { "att_${it.attendance.id}" }) { att ->
        Card(
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(DateUtils.formatDateTime(att.attendance.checkInEpochMs), style = MaterialTheme.typography.bodyMedium)
            StatusPill(
              text = att.attendance.source,
              containerColor = MaterialTheme.colorScheme.surfaceVariant,
              contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    }

    item { Text("Payment History (${memberPayments.size})", style = MaterialTheme.typography.titleMedium) }
    if (memberPayments.isEmpty()) {
      item {
        Text(
          "No payments recorded in the selected date range.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    } else {
      items(memberPayments.take(10), key = { "pay_${it.payment.id}" }) { pay ->
        Card(
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column {
              Text(
                DateUtils.formatCurrencyCents(pay.payment.amountCents),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
              )
              Text(
                "${DateUtils.epochDayToDisplay(pay.payment.paymentDateEpochDay)} • ${pay.payment.method}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            StatusPill(
              text = pay.payment.status,
              containerColor =
                if (pay.payment.status == "PAID") MaterialTheme.colorScheme.primaryContainer
                else MaterialTheme.colorScheme.tertiaryContainer,
              contentColor =
                if (pay.payment.status == "PAID") MaterialTheme.colorScheme.onPrimaryContainer
                else MaterialTheme.colorScheme.onTertiaryContainer,
            )
          }
        }
      }
    }

    if (memberFollowUps.isNotEmpty()) {
      item { Text("Follow-Up Log (${memberFollowUps.size})", style = MaterialTheme.typography.titleMedium) }
      items(memberFollowUps, key = { "fu_${it.id}" }) { fu ->
        Card(
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        ) {
          Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(fu.note, style = MaterialTheme.typography.bodyMedium)
            Text(
              "${fu.reason} • ${DateUtils.formatDateTime(fu.createdAtEpochMs)}",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    }
  }

  if (showEditDialog) {
    MemberEditorDialog(
      existing = m,
      onDismiss = { showEditDialog = false },
      onSave = { name, email, phone, plan, rate, start, end, status, eName, ePhone, notes, cb ->
        onSaveMember(m.id, name, email, phone, plan, rate, start, end, status, eName, ePhone, notes) { err ->
          if (err == null) showEditDialog = false
          cb(err)
        }
      },
    )
  }

  if (showPaymentDialog) {
    PaymentEditorDialog(
      existing = null,
      members = listOf(memberMetrics),
      preselectedMemberId = m.id,
      onDismiss = { showPaymentDialog = false },
      onSave = { _, selectedMemberId, amount, dateIso, method, status, plan, desc, cb ->
        onSavePayment(null, selectedMemberId, amount, dateIso, method, status, plan, desc) { err ->
          if (err == null) showPaymentDialog = false
          cb(err)
        }
      },
    )
  }
}

@Composable
private fun DetailLine(label: String, value: String) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Text(
      text = value,
      style = MaterialTheme.typography.bodyMedium,
      fontWeight = FontWeight.Medium,
    )
  }
}
