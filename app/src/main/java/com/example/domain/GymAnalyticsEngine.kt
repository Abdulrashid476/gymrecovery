package com.example.domain

import com.example.data.local.AttendanceEntity
import com.example.data.local.FollowUpEntity
import com.example.data.local.MemberEntity
import com.example.data.local.PaymentEntity
import com.example.data.local.RenewalReminderEntity
import com.example.util.DateUtils

object GymAnalyticsEngine {

  fun computeMemberMetrics(
    members: List<MemberEntity>,
    attendance: List<AttendanceEntity>,
    payments: List<PaymentEntity>,
    followUps: List<FollowUpEntity>,
    reminders: List<RenewalReminderEntity>,
    inactivityThresholdDays: Int,
    expiringSoonWindowDays: Int,
    todayEpochDay: Long = DateUtils.todayEpochDay(),
  ): List<MemberWithMetrics> {
    val attendanceByMember = attendance.groupBy { it.memberId }
    val paymentsByMember = payments.groupBy { it.memberId }
    val followUpsByMember = followUps.groupBy { it.memberId }
    val remindersByMember = reminders.groupBy { it.memberId }

    return members.map { member ->
      val memberVisits = attendanceByMember[member.id].orEmpty()
      val lastVisit = memberVisits.maxByOrNull { it.checkInEpochMs }
      val lastVisitDay = lastVisit?.checkInDateEpochDay
      val daysSinceVisit = lastVisitDay?.let { (todayEpochDay - it).toInt().coerceAtLeast(0) }
      val daysSinceStart = (todayEpochDay - member.startDateEpochDay).toInt().coerceAtLeast(0)
      val effectiveDaysInactive = daysSinceVisit ?: daysSinceStart

      val isArchived = member.status == "ARCHIVED"
      val isPaused = member.status == "PAUSED"
      val daysUntilExpiry = (member.endDateEpochDay - todayEpochDay).toInt()
      val isExpired = !isArchived && member.endDateEpochDay < todayEpochDay
      val isExpiringSoon =
        !isArchived &&
          !isPaused &&
          !isExpired &&
          daysUntilExpiry in 0..expiringSoonWindowDays

      val isInactiveFlagged =
        member.status == "ACTIVE" &&
          !isExpired &&
          effectiveDaysInactive >= inactivityThresholdDays

      val inactivityReason =
        if (isInactiveFlagged) {
          if (lastVisitDay != null) {
            "No check-in for $effectiveDaysInactive days (threshold: $inactivityThresholdDays days)"
          } else {
            "No visits recorded since joining $daysSinceStart days ago (threshold: $inactivityThresholdDays days)"
          }
        } else {
          null
        }

      val totalPaidCents =
        paymentsByMember[member.id]
          .orEmpty()
          .filter { it.status == "PAID" }
          .sumOf { it.amountCents }

      val latestFollowUp = followUpsByMember[member.id].orEmpty().maxByOrNull { it.createdAtEpochMs }
      val latestReminder = remindersByMember[member.id].orEmpty().maxByOrNull { it.updatedAtEpochMs }

      MemberWithMetrics(
        member = member,
        lastCheckInEpochMs = lastVisit?.checkInEpochMs,
        daysSinceLastVisit = daysSinceVisit,
        effectiveDaysInactive = effectiveDaysInactive,
        totalCheckIns = memberVisits.size,
        totalPaidCents = totalPaidCents,
        isExpired = isExpired,
        isExpiringSoon = isExpiringSoon,
        daysUntilExpiry = daysUntilExpiry,
        isInactiveFlagged = isInactiveFlagged,
        inactivityReason = inactivityReason,
        latestFollowUp = latestFollowUp,
        latestReminder = latestReminder,
      )
    }
  }

  fun filterMembers(
    members: List<MemberWithMetrics>,
    query: String,
    filter: MemberFilter,
  ): List<MemberWithMetrics> {
    val q = query.trim().lowercase()
    return members.filter { item ->
      val matchesQuery =
        q.isEmpty() ||
          item.member.fullName.lowercase().contains(q) ||
          item.member.email.lowercase().contains(q) ||
          item.member.phone.lowercase().contains(q) ||
          item.member.planName.lowercase().contains(q)

      val matchesFilter =
        when (filter) {
          MemberFilter.ALL -> item.member.status != "ARCHIVED"
          MemberFilter.ACTIVE -> item.member.status == "ACTIVE" && !item.isExpired
          MemberFilter.INACTIVE -> item.isInactiveFlagged
          MemberFilter.EXPIRING_SOON -> item.isExpiringSoon
          MemberFilter.EXPIRED -> item.isExpired
          MemberFilter.ARCHIVED -> item.member.status == "ARCHIVED"
        }

      matchesQuery && matchesFilter
    }
  }

  fun computeDashboardMetrics(
    membersWithMetrics: List<MemberWithMetrics>,
    attendance: List<AttendanceEntity>,
    payments: List<PaymentEntity>,
    startEpochDay: Long,
    endEpochDay: Long,
    chartDays: Int = 7,
    todayEpochDay: Long = DateUtils.todayEpochDay(),
  ): DashboardMetrics {
    val nonArchived = membersWithMetrics.filter { it.member.status != "ARCHIVED" }
    val activeCount = nonArchived.count { it.member.status == "ACTIVE" && !it.isExpired }
    val inactiveCount = nonArchived.count { it.isInactiveFlagged }
    val expiringSoonCount = nonArchived.count { it.isExpiringSoon }
    val expiredCount = nonArchived.count { it.isExpired }
    val archivedCount = membersWithMetrics.count { it.member.status == "ARCHIVED" }

    val attendanceInRange =
      attendance.filter { it.checkInDateEpochDay in startEpochDay..endEpochDay }
    val uniqueAttendees = attendanceInRange.map { it.memberId }.distinct().size

    val paymentsInRange =
      payments.filter { it.paymentDateEpochDay in startEpochDay..endEpochDay }
    val paidRevenue = paymentsInRange.filter { it.status == "PAID" }.sumOf { it.amountCents }
    val pendingPayments = paymentsInRange.filter { it.status == "PENDING" }.sumOf { it.amountCents }
    val refundedRevenue = paymentsInRange.filter { it.status == "REFUNDED" }.sumOf { it.amountCents }

    val retentionRate =
      if (nonArchived.isEmpty()) {
        100
      } else {
        val retained = nonArchived.count { !it.isExpired && !it.isInactiveFlagged }
        ((retained * 100.0) / nonArchived.size).toInt().coerceIn(0, 100)
      }

    val seriesDays = chartDays.coerceIn(5, 14)
    val chartStart = todayEpochDay - (seriesDays - 1)
    val countByDay = attendance.groupingBy { it.checkInDateEpochDay }.eachCount()
    val dailySeries =
      (chartStart..todayEpochDay).map { day ->
        DailyAttendancePoint(
          epochDay = day,
          label = DateUtils.formatShortDay(day),
          count = countByDay[day] ?: 0,
        )
      }

    val planBreakdown =
      nonArchived
        .groupBy { it.member.planName.ifBlank { "Standard" } }
        .map { (plan, group) ->
          val memberIds = group.map { it.member.id }.toSet()
          val revenue =
            paymentsInRange
              .filter { it.memberId in memberIds && it.status == "PAID" }
              .sumOf { it.amountCents }
          PlanRevenueBreakdown(
            planName = plan,
            memberCount = group.size,
            revenueCents = revenue,
          )
        }
        .sortedByDescending { it.revenueCents }

    val sourceCounts = attendanceInRange.groupingBy { it.source }.eachCount()

    return DashboardMetrics(
      totalMembers = nonArchived.size,
      activeMembers = activeCount,
      inactiveFlaggedCount = inactiveCount,
      expiringSoonCount = expiringSoonCount,
      expiredCount = expiredCount,
      archivedCount = archivedCount,
      attendanceInRangeCount = attendanceInRange.size,
      uniqueAttendeesInRange = uniqueAttendees,
      paidRevenueInRangeCents = paidRevenue,
      pendingPaymentsCents = pendingPayments,
      refundedInRangeCents = refundedRevenue,
      retentionRatePercent = retentionRate,
      dailyAttendanceSeries = dailySeries,
      planRevenueBreakdown = planBreakdown,
      attendanceBySource = sourceCounts,
    )
  }

  fun answerOwnerQuestion(
    question: String,
    members: List<MemberWithMetrics>,
    payments: List<PaymentEntity>,
    attendance: List<AttendanceEntity>,
    todayEpochDay: Long = DateUtils.todayEpochDay(),
  ): OwnerQueryAnswer {
    val q = question.lowercase()
    val nonArchived = members.filter { it.member.status != "ARCHIVED" }
    val (monthStart, monthEnd) = DateUtils.currentMonthRange(todayEpochDay)

    return when {
      "expir" in q || "renew" in q -> {
        val expiringThisMonth =
          nonArchived.filter { it.member.endDateEpochDay in monthStart..monthEnd }
        val alreadyExpired = nonArchived.filter { it.isExpired }
        val upcoming = nonArchived.filter { it.isExpiringSoon }
        OwnerQueryAnswer(
          question = question,
          headlineFigure =
            "${expiringThisMonth.size} expiring this month (${upcoming.size} within renewal window, ${alreadyExpired.size} already expired)",
          supportingFacts =
            expiringThisMonth.take(6).map {
              "${it.member.fullName} — ${it.member.planName} (ends ${DateUtils.epochDayToDisplay(it.member.endDateEpochDay)})"
            } +
              if (expiringThisMonth.isEmpty()) listOf("No memberships expire in the current calendar month.")
              else emptyList(),
        )
      }
      "inactive" in q || "visit" in q || "churn" in q || "risk" in q || "recent" in q -> {
        val inactive = nonArchived.filter { it.isInactiveFlagged }.sortedByDescending { it.effectiveDaysInactive }
        OwnerQueryAnswer(
          question = question,
          headlineFigure = "${inactive.size} members currently flagged as inactive",
          supportingFacts =
            inactive.take(6).map {
              val last = it.lastCheckInEpochMs?.let { ms -> DateUtils.formatDateTime(ms) } ?: "Never visited"
              "${it.member.fullName} — ${it.effectiveDaysInactive}d inactive (last: $last)"
            } +
              if (inactive.isEmpty()) listOf("All active members have checked in within your inactivity threshold.")
              else emptyList(),
        )
      }
      "revenue" in q || "payment" in q || "money" in q || "earn" in q || "income" in q -> {
        val paidThisMonth =
          payments.filter { it.paymentDateEpochDay in monthStart..monthEnd && it.status == "PAID" }
        val pending = payments.filter { it.status == "PENDING" }
        val totalPaid = paidThisMonth.sumOf { it.amountCents }
        val totalPending = pending.sumOf { it.amountCents }
        OwnerQueryAnswer(
          question = question,
          headlineFigure = "${DateUtils.formatCurrencyCents(totalPaid)} paid this month",
          supportingFacts =
            listOf(
              "${paidThisMonth.size} paid transactions recorded this month.",
              "${DateUtils.formatCurrencyCents(totalPending)} currently pending across ${pending.size} records.",
            ),
        )
      }
      else -> {
        val active = nonArchived.count { it.member.status == "ACTIVE" && !it.isExpired }
        val inactive = nonArchived.count { it.isInactiveFlagged }
        val expiring = nonArchived.count { it.isExpiringSoon }
        val recentCheckIns = attendance.count { it.checkInDateEpochDay >= todayEpochDay - 7 }
        OwnerQueryAnswer(
          question = question,
          headlineFigure = "$active active members • $inactive inactive • $expiring expiring soon",
          supportingFacts =
            listOf(
              "$recentCheckIns check-ins logged over the last 7 days.",
              "${nonArchived.count { it.isExpired }} memberships are currently expired.",
            ),
        )
      }
    }
  }
}
