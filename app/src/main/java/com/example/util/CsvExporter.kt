package com.example.util

import com.example.data.local.PaymentEntity
import com.example.domain.AttendanceDisplayItem
import com.example.domain.MemberWithMetrics

object CsvExporter {

  fun membersToCsv(members: List<MemberWithMetrics>): String {
    val sb = StringBuilder()
    sb.appendLine("ID,Full Name,Email,Phone,Plan,Monthly Rate,Start Date,End Date,Status,Inactive Flag,Days Inactive,Total Check-Ins,Total Paid")
    members.forEach { m ->
      val statusLabel =
        when {
          m.member.status == "ARCHIVED" -> "ARCHIVED"
          m.isExpired -> "EXPIRED"
          m.isExpiringSoon -> "EXPIRING_SOON"
          else -> m.member.status
        }
      sb.appendLine(
        listOf(
            m.member.id.toString(),
            m.member.fullName,
            m.member.email,
            m.member.phone,
            m.member.planName,
            DateUtils.formatCurrencyCents(m.member.monthlyRateCents),
            DateUtils.epochDayToIso(m.member.startDateEpochDay),
            DateUtils.epochDayToIso(m.member.endDateEpochDay),
            statusLabel,
            if (m.isInactiveFlagged) "YES" else "NO",
            m.effectiveDaysInactive.toString(),
            m.totalCheckIns.toString(),
            DateUtils.formatCurrencyCents(m.totalPaidCents),
          )
          .joinToString(",") { escapeCsv(it) }
      )
    }
    return sb.toString()
  }

  fun paymentsToCsv(payments: List<PaymentEntity>, memberNamesById: Map<Long, String>): String {
    val sb = StringBuilder()
    sb.appendLine("Payment ID,Member,Plan,Amount,Date,Method,Status,Description")
    payments.forEach { p ->
      sb.appendLine(
        listOf(
            p.id.toString(),
            memberNamesById[p.memberId] ?: "Member #${p.memberId}",
            p.membershipPlan,
            DateUtils.formatCurrencyCents(p.amountCents),
            DateUtils.epochDayToIso(p.paymentDateEpochDay),
            p.method,
            p.status,
            p.description,
          )
          .joinToString(",") { escapeCsv(it) }
      )
    }
    return sb.toString()
  }

  fun attendanceToCsv(items: List<AttendanceDisplayItem>): String {
    val sb = StringBuilder()
    sb.appendLine("Check-In ID,Member,Plan,Timestamp,Source,Notes")
    items.forEach { item ->
      sb.appendLine(
        listOf(
            item.attendance.id.toString(),
            item.memberName,
            item.memberPlan,
            DateUtils.formatDateTime(item.attendance.checkInEpochMs),
            item.attendance.source,
            item.attendance.notes,
          )
          .joinToString(",") { escapeCsv(it) }
      )
    }
    return sb.toString()
  }

  private fun escapeCsv(value: String): String {
    val needsQuotes = value.contains(',') || value.contains('"') || value.contains('\n') || value.contains('\r')
    val escaped = value.replace("\"", "\"\"")
    return if (needsQuotes) "\"$escaped\"" else escaped
  }
}
