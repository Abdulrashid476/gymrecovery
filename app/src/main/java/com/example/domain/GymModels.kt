package com.example.domain

import com.example.data.local.AttendanceEntity
import com.example.data.local.FollowUpEntity
import com.example.data.local.MemberEntity
import com.example.data.local.PaymentEntity
import com.example.data.local.RenewalReminderEntity

enum class MemberFilter(val label: String) {
  ALL("All"),
  ACTIVE("Active"),
  INACTIVE("Inactive"),
  EXPIRING_SOON("Expiring Soon"),
  EXPIRED("Expired"),
  ARCHIVED("Archived"),
}

enum class DateRangePreset(val days: Int, val label: String) {
  SEVEN_DAYS(7, "7D"),
  THIRTY_DAYS(30, "30D"),
  NINETY_DAYS(90, "90D"),
  ALL(36500, "All"),
}

data class MemberWithMetrics(
  val member: MemberEntity,
  val lastCheckInEpochMs: Long?,
  val daysSinceLastVisit: Int?,
  val effectiveDaysInactive: Int,
  val totalCheckIns: Int,
  val totalPaidCents: Long,
  val isExpired: Boolean,
  val isExpiringSoon: Boolean,
  val daysUntilExpiry: Int,
  val isInactiveFlagged: Boolean,
  val inactivityReason: String?,
  val latestFollowUp: FollowUpEntity?,
  val latestReminder: RenewalReminderEntity?,
)

data class DailyAttendancePoint(
  val epochDay: Long,
  val label: String,
  val count: Int,
)

data class PlanRevenueBreakdown(
  val planName: String,
  val memberCount: Int,
  val revenueCents: Long,
)

data class DashboardMetrics(
  val totalMembers: Int,
  val activeMembers: Int,
  val inactiveFlaggedCount: Int,
  val expiringSoonCount: Int,
  val expiredCount: Int,
  val archivedCount: Int,
  val attendanceInRangeCount: Int,
  val uniqueAttendeesInRange: Int,
  val paidRevenueInRangeCents: Long,
  val pendingPaymentsCents: Long,
  val refundedInRangeCents: Long,
  val retentionRatePercent: Int,
  val dailyAttendanceSeries: List<DailyAttendancePoint>,
  val planRevenueBreakdown: List<PlanRevenueBreakdown>,
  val attendanceBySource: Map<String, Int>,
)

data class AttendanceDisplayItem(
  val attendance: AttendanceEntity,
  val memberName: String,
  val memberPlan: String,
)

data class PaymentDisplayItem(
  val payment: PaymentEntity,
  val memberName: String,
)

data class DatabaseHealthReport(
  val schemaVersion: Int,
  val memberCount: Int,
  val attendanceCount: Int,
  val paymentCount: Int,
  val statusLabel: String,
)

sealed interface CheckInResult {
  data object Success : CheckInResult

  data class DuplicateDetected(val existingCheckInEpochMs: Long) : CheckInResult

  data class Error(val message: String) : CheckInResult
}

data class OwnerQueryAnswer(
  val question: String,
  val headlineFigure: String,
  val supportingFacts: List<String>,
)
