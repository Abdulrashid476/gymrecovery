package com.example.data.ai

import com.example.domain.DashboardMetrics
import com.example.domain.MemberWithMetrics
import com.example.domain.OwnerQueryAnswer
import com.example.util.DateUtils

data class SanitizedMemberSignal(
  val firstName: String,
  val planName: String,
  val effectiveDaysInactive: Int,
  val daysUntilExpiry: Int,
  val isInactiveFlagged: Boolean,
  val isExpiringSoon: Boolean,
  val isExpired: Boolean,
  val signalSummary: String,
)

data class SanitizedGymSnapshot(
  val gymName: String,
  val activeCount: Int,
  val inactiveCount: Int,
  val expiringSoonCount: Int,
  val expiredCount: Int,
  val retentionRatePercent: Int,
  val recentCheckIns: Int,
  val revenueInRangeFormatted: String,
  val atRiskMembers: List<SanitizedMemberSignal>,
)

enum class MessageTone(val label: String) {
  FRIENDLY_CHECK_IN("Friendly Check-In"),
  RENEWAL_REMINDER("Renewal Reminder"),
  WIN_BACK("Win-Back Offer"),
}

data class MessageDraftRequest(
  val gymName: String,
  val memberFirstName: String,
  val planName: String,
  val daysInactive: Int,
  val endDateFormatted: String,
  val isExpired: Boolean,
  val tone: MessageTone,
)

data class AiResult(
  val title: String,
  val body: String,
  val isSampleFallback: Boolean = true,
  val modelNotice: String =
    "AI Sample Mode (Firebase Required): Connect Firebase AI Logic in AI Studio to enable live Gemini responses.",
)

object GymSanitizer {
  fun buildSnapshot(
    gymName: String,
    members: List<MemberWithMetrics>,
    metrics: DashboardMetrics,
  ): SanitizedGymSnapshot {
    // Privacy guard: never include notes, emergency contacts, phone numbers, or emails.
    val atRisk =
      members
        .filter { it.member.status != "ARCHIVED" && (it.isInactiveFlagged || it.isExpiringSoon || it.isExpired) }
        .sortedByDescending { it.effectiveDaysInactive }
        .take(10)
        .map { m ->
          val firstName = m.member.fullName.trim().substringBefore(" ").ifBlank { "Member" }
          val signal =
            buildList {
                if (m.isInactiveFlagged) add("${m.effectiveDaysInactive}d without check-in")
                if (m.isExpired) add("membership expired ${-m.daysUntilExpiry}d ago")
                else if (m.isExpiringSoon) add("expires in ${m.daysUntilExpiry}d")
              }
              .joinToString("; ")
          SanitizedMemberSignal(
            firstName = firstName,
            planName = m.member.planName,
            effectiveDaysInactive = m.effectiveDaysInactive,
            daysUntilExpiry = m.daysUntilExpiry,
            isInactiveFlagged = m.isInactiveFlagged,
            isExpiringSoon = m.isExpiringSoon,
            isExpired = m.isExpired,
            signalSummary = signal,
          )
        }

    return SanitizedGymSnapshot(
      gymName = gymName,
      activeCount = metrics.activeMembers,
      inactiveCount = metrics.inactiveFlaggedCount,
      expiringSoonCount = metrics.expiringSoonCount,
      expiredCount = metrics.expiredCount,
      retentionRatePercent = metrics.retentionRatePercent,
      recentCheckIns = metrics.attendanceInRangeCount,
      revenueInRangeFormatted = DateUtils.formatCurrencyCents(metrics.paidRevenueInRangeCents),
      atRiskMembers = atRisk,
    )
  }
}

interface AiRepository {
  suspend fun generateRetentionInsights(snapshot: SanitizedGymSnapshot): AiResult

  suspend fun askOwnerAssistant(
    question: String,
    snapshot: SanitizedGymSnapshot,
    exactAnswer: OwnerQueryAnswer,
  ): AiResult

  suspend fun draftMemberMessage(request: MessageDraftRequest): AiResult

  suspend fun summarizeReport(
    gymName: String,
    rangeLabel: String,
    metrics: DashboardMetrics,
  ): AiResult
}

/**
 * Sample / placeholder AI implementation used when Firebase AI Logic is disabled.
 * Uses only exact backend figures computed from Room and clearly labels every output.
 */
class LocalSampleAiRepository : AiRepository {

  override suspend fun generateRetentionInsights(snapshot: SanitizedGymSnapshot): AiResult {
    val lines = buildString {
      appendLine("[Sample AI Retention Summary — ${snapshot.gymName}]")
      appendLine()
      appendLine(
        "• Retention Pulse: ${snapshot.retentionRatePercent}% healthy (${snapshot.activeCount} active, ${snapshot.inactiveCount} inactive flagged, ${snapshot.expiringSoonCount} expiring soon, ${snapshot.expiredCount} expired)."
      )
      appendLine(
        "• Attendance & Revenue: ${snapshot.recentCheckIns} check-ins and ${snapshot.revenueInRangeFormatted} paid revenue recorded in the selected window."
      )
      appendLine()
      if (snapshot.atRiskMembers.isEmpty()) {
        appendLine("• Priority Follow-Ups: None right now — all active members are visiting regularly.")
      } else {
        appendLine("• Priority Members & Signals:")
        snapshot.atRiskMembers.take(5).forEach { signal ->
          appendLine("  - ${signal.firstName} (${signal.planName}): ${signal.signalSummary}.")
        }
      }
      appendLine()
      append("Note: Enable Firebase AI Logic in AI Studio for live Gemini-generated coaching strategies.")
    }
    return AiResult(title = "Retention Insights (Sample Mode)", body = lines)
  }

  override suspend fun askOwnerAssistant(
    question: String,
    snapshot: SanitizedGymSnapshot,
    exactAnswer: OwnerQueryAnswer,
  ): AiResult {
    val body = buildString {
      appendLine("Verified Gym Data Answer:")
      appendLine(exactAnswer.headlineFigure)
      if (exactAnswer.supportingFacts.isNotEmpty()) {
        appendLine()
        exactAnswer.supportingFacts.forEach { fact -> appendLine("• $fact") }
      }
      appendLine()
      append(
        "[Sample Assistant Response] Totals above come directly from your local gym database so figures are never estimated."
      )
    }
    return AiResult(title = "Owner Assistant", body = body)
  }

  override suspend fun draftMemberMessage(request: MessageDraftRequest): AiResult {
    val draft =
      when (request.tone) {
        MessageTone.FRIENDLY_CHECK_IN ->
          "Hi ${request.memberFirstName}, we missed seeing you at ${request.gymName} over the past ${request.daysInactive} days! Want us to reserve a quick 20-minute reset session with a coach this week?"
        MessageTone.RENEWAL_REMINDER ->
          if (request.isExpired) {
            "Hi ${request.memberFirstName}, your ${request.planName} membership at ${request.gymName} ended on ${request.endDateFormatted}. Reply if you'd like us to reactivate your plan at the front desk."
          } else {
            "Hi ${request.memberFirstName}, quick heads-up that your ${request.planName} plan at ${request.gymName} renews/ends on ${request.endDateFormatted}. Let us know if you want to lock in your next month!"
          }
        MessageTone.WIN_BACK ->
          "Hi ${request.memberFirstName}, it's been ${request.daysInactive} days since your last visit to ${request.gymName}. Come back this week for a complimentary recovery check-in on your ${request.planName} plan!"
      }
    return AiResult(
      title = "Sample Draft (${request.tone.label})",
      body = draft,
    )
  }

  override suspend fun summarizeReport(
    gymName: String,
    rangeLabel: String,
    metrics: DashboardMetrics,
  ): AiResult {
    val topPlan = metrics.planRevenueBreakdown.firstOrNull()
    val summary = buildString {
      appendLine("[Sample AI Report Brief — $gymName ($rangeLabel)]")
      appendLine()
      appendLine(
        "During $rangeLabel, $gymName recorded ${metrics.attendanceInRangeCount} check-ins across ${metrics.uniqueAttendeesInRange} unique members and ${DateUtils.formatCurrencyCents(metrics.paidRevenueInRangeCents)} in paid revenue."
      )
      if (topPlan != null) {
        appendLine(
          "Top revenue plan: ${topPlan.planName} (${topPlan.memberCount} members, ${DateUtils.formatCurrencyCents(topPlan.revenueCents)})."
        )
      }
      append(
        "Watchlist: ${metrics.inactiveFlaggedCount} inactive members and ${metrics.expiringSoonCount + metrics.expiredCount} expiring/expired memberships need follow-up."
      )
    }
    return AiResult(title = "Report Summary (Sample Mode)", body = summary)
  }
}
