package com.example

import com.example.data.ai.GymSanitizer
import com.example.data.ai.LocalSampleAiRepository
import com.example.data.ai.MessageDraftRequest
import com.example.data.ai.MessageTone
import com.example.data.local.AttendanceEntity
import com.example.data.local.MemberEntity
import com.example.data.local.PaymentEntity
import com.example.data.security.PasswordHasher
import com.example.domain.GymAnalyticsEngine
import com.example.domain.MemberFilter
import com.example.util.CsvExporter
import com.example.util.DateUtils
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GymRecoveryUnitTest {

  @Test
  fun passwordHashing_hashesWithSaltAndVerifiesCorrectly() {
    val hash1 = PasswordHasher.hashPassword("PeakGym2026!")
    val hash2 = PasswordHasher.hashPassword("PeakGym2026!")

    assertFalse(hash1.contains("PeakGym2026!"))
    assertFalse(hash1 == hash2) // unique salt per hash
    assertTrue(PasswordHasher.verifyPassword("PeakGym2026!", hash1))
    assertTrue(PasswordHasher.verifyPassword("PeakGym2026!", hash2))
    assertFalse(PasswordHasher.verifyPassword("WrongPassword", hash1))

    assertEquals("owner@gym.com", PasswordHasher.normalizeEmail("  Owner@Gym.com "))
    assertTrue(PasswordHasher.isValidEmail("owner@gym.com"))
    assertFalse(PasswordHasher.isValidEmail("invalid-email"))
  }

  @Test
  fun memberFilteringAndInactivityDetection_respectsConfigurableThresholds() {
    val today = 20_000L
    val dayMs = 86_400_000L

    val activeRecent =
      MemberEntity(
        id = 1L,
        ownerId = 10L,
        fullName = "Maya Lin",
        email = "maya@example.com",
        phone = "555-0101",
        planName = "Monthly Unlimited",
        monthlyRateCents = 8900,
        startDateEpochDay = today - 60,
        endDateEpochDay = today + 20,
        status = "ACTIVE",
      )
    val inactiveExpiring =
      MemberEntity(
        id = 2L,
        ownerId = 10L,
        fullName = "Marcus Vance",
        email = "marcus@example.com",
        phone = "555-0102",
        planName = "PT Plus",
        monthlyRateCents = 18900,
        startDateEpochDay = today - 60,
        endDateEpochDay = today + 4,
        status = "ACTIVE",
        emergencyContactName = "Secret Emergency Contact",
        notes = "Confidential medical note",
      )
    val expired =
      MemberEntity(
        id = 3L,
        ownerId = 10L,
        fullName = "Devon Brooks",
        email = "devon@example.com",
        phone = "555-0103",
        planName = "3-Day Flex",
        monthlyRateCents = 6500,
        startDateEpochDay = today - 45,
        endDateEpochDay = today - 3,
        status = "ACTIVE",
      )
    val archived =
      MemberEntity(
        id = 4L,
        ownerId = 10L,
        fullName = "Old Member",
        email = "old@example.com",
        phone = "555-0104",
        planName = "Monthly Unlimited",
        monthlyRateCents = 8900,
        startDateEpochDay = today - 90,
        endDateEpochDay = today - 30,
        status = "ARCHIVED",
      )

    val visits =
      listOf(
        AttendanceEntity(
          id = 101L,
          ownerId = 10L,
          memberId = 1L,
          checkInEpochMs = (today - 2) * dayMs,
          checkInDateEpochDay = today - 2,
          source = "FRONT_DESK",
        ),
        AttendanceEntity(
          id = 102L,
          ownerId = 10L,
          memberId = 2L,
          checkInEpochMs = (today - 18) * dayMs,
          checkInDateEpochDay = today - 18,
          source = "KIOSK",
        ),
      )

    val strict =
      GymAnalyticsEngine.computeMemberMetrics(
        members = listOf(activeRecent, inactiveExpiring, expired, archived),
        attendance = visits,
        payments = emptyList(),
        followUps = emptyList(),
        reminders = emptyList(),
        inactivityThresholdDays = 14,
        expiringSoonWindowDays = 7,
        todayEpochDay = today,
      )

    assertEquals(3, GymAnalyticsEngine.filterMembers(strict, "", MemberFilter.ALL).size)
    assertEquals(2, GymAnalyticsEngine.filterMembers(strict, "", MemberFilter.ACTIVE).size)
    assertEquals(1, GymAnalyticsEngine.filterMembers(strict, "", MemberFilter.INACTIVE).size)
    assertEquals(1, GymAnalyticsEngine.filterMembers(strict, "", MemberFilter.EXPIRING_SOON).size)
    assertEquals(1, GymAnalyticsEngine.filterMembers(strict, "", MemberFilter.EXPIRED).size)
    assertEquals(1, GymAnalyticsEngine.filterMembers(strict, "", MemberFilter.ARCHIVED).size)

    val marcus = strict.first { it.member.id == 2L }
    assertTrue(marcus.isInactiveFlagged)
    assertTrue(marcus.isExpiringSoon)
    assertNotNull(marcus.inactivityReason)
    assertTrue(marcus.inactivityReason!!.contains("18 days"))

    // Changing threshold to 21 days unflags Marcus
    val relaxed =
      GymAnalyticsEngine.computeMemberMetrics(
        members = listOf(inactiveExpiring),
        attendance = visits,
        payments = emptyList(),
        followUps = emptyList(),
        reminders = emptyList(),
        inactivityThresholdDays = 21,
        expiringSoonWindowDays = 7,
        todayEpochDay = today,
      )
    assertFalse(relaxed.first().isInactiveFlagged)
    assertNull(relaxed.first().inactivityReason)
  }

  @Test
  fun dashboardAndPayments_computesExactDateRangeRevenueAndQueries() = runTest {
    val today = 20_000L
    val member =
      MemberEntity(
        id = 1L,
        ownerId = 10L,
        fullName = "Nadia Okafor",
        email = "nadia@example.com",
        phone = "555-0155",
        planName = "Annual Pro",
        monthlyRateCents = 7500,
        startDateEpochDay = today - 90,
        endDateEpochDay = today + 5,
        status = "ACTIVE",
      )

    val payments =
      listOf(
        PaymentEntity(1L, 10L, 1L, 7500, today - 3, "CASH", "PAID", "Annual Pro", "Current"),
        PaymentEntity(2L, 10L, 1L, 2500, today - 1, "BANK_TRANSFER", "PENDING", "Annual Pro", "Addon"),
        PaymentEntity(3L, 10L, 1L, 7500, today - 45, "CASH", "PAID", "Annual Pro", "Prior month"),
      )
    val visits =
      listOf(
        AttendanceEntity(1L, 10L, 1L, (today - 1) * 86_400_000L, today - 1, "FRONT_DESK"),
        AttendanceEntity(2L, 10L, 1L, (today - 40) * 86_400_000L, today - 40, "KIOSK"),
      )

    val metrics =
      GymAnalyticsEngine.computeMemberMetrics(
        members = listOf(member),
        attendance = visits,
        payments = payments,
        followUps = emptyList(),
        reminders = emptyList(),
        inactivityThresholdDays = 14,
        expiringSoonWindowDays = 7,
        todayEpochDay = today,
      )
    val dashboard30 =
      GymAnalyticsEngine.computeDashboardMetrics(
        membersWithMetrics = metrics,
        attendance = visits,
        payments = payments,
        startEpochDay = today - 29,
        endEpochDay = today,
        chartDays = 7,
        todayEpochDay = today,
      )

    assertEquals(7500L, dashboard30.paidRevenueInRangeCents)
    assertEquals(2500L, dashboard30.pendingPaymentsCents)
    assertEquals(1, dashboard30.attendanceInRangeCount)
    assertEquals(1, dashboard30.uniqueAttendeesInRange)

    val answer =
      GymAnalyticsEngine.answerOwnerQuestion(
        question = "How many memberships expire this month?",
        members = metrics,
        payments = payments,
        attendance = visits,
        todayEpochDay = today,
      )
    assertTrue(answer.headlineFigure.contains("1"))
  }

  @Test
  fun aiPrivacySanitizer_andSampleAiRepository_neverExposeSensitiveNotesOrContacts() = runTest {
    val today = 20_000L
    val member =
      MemberEntity(
        id = 7L,
        ownerId = 1L,
        fullName = "Marcus Vance",
        email = "marcus.private@example.com",
        phone = "555-0999",
        planName = "PT Plus",
        monthlyRateCents = 18900,
        startDateEpochDay = today - 30,
        endDateEpochDay = today + 3,
        status = "ACTIVE",
        emergencyContactName = "Elena Vance (Spouse)",
        emergencyContactPhone = "555-8888",
        notes = "Private rehab note: left ACL surgery",
      )
    val metrics =
      GymAnalyticsEngine.computeMemberMetrics(
        members = listOf(member),
        attendance = emptyList(),
        payments = emptyList(),
        followUps = emptyList(),
        reminders = emptyList(),
        inactivityThresholdDays = 14,
        expiringSoonWindowDays = 7,
        todayEpochDay = today,
      )
    val dashboard =
      GymAnalyticsEngine.computeDashboardMetrics(
        metrics,
        emptyList(),
        emptyList(),
        today - 30,
        today,
        7,
        today,
      )

    val snapshot = GymSanitizer.buildSnapshot("IronPulse", metrics, dashboard)
    val snapshotDump = snapshot.toString()
    assertFalse(snapshotDump.contains("Private rehab note"))
    assertFalse(snapshotDump.contains("Elena Vance"))
    assertFalse(snapshotDump.contains("marcus.private@example.com"))
    assertFalse(snapshotDump.contains("555-0999"))

    val ai = LocalSampleAiRepository()
    val insights = ai.generateRetentionInsights(snapshot)
    assertTrue(insights.isSampleFallback)
    assertTrue(insights.body.contains("Marcus"))

    val draft =
      ai.draftMemberMessage(
        MessageDraftRequest(
          gymName = "IronPulse",
          memberFirstName = "Marcus",
          planName = "PT Plus",
          daysInactive = 30,
          endDateFormatted = DateUtils.epochDayToDisplay(today + 3),
          isExpired = false,
          tone = MessageTone.RENEWAL_REMINDER,
        )
      )
    assertTrue(draft.body.contains("Marcus"))
    assertTrue(draft.body.contains("IronPulse"))
  }

  @Test
  fun csvAndDates_roundTripAndEscapeCorrectly() {
    val epoch = DateUtils.parseIsoToEpochDay("2026-12-02")
    assertNotNull(epoch)
    assertEquals("2026-12-02", DateUtils.epochDayToIso(epoch!!))
    assertNull(DateUtils.parseIsoToEpochDay("2026-13-40"))

    val m =
      MemberEntity(
        id = 1L,
        ownerId = 1L,
        fullName = "Doe, Jane",
        email = "jane@example.com",
        phone = "555-0100",
        planName = "Monthly \"Pro\"",
        monthlyRateCents = 9900,
        startDateEpochDay = epoch,
        endDateEpochDay = epoch + 30,
      )
    val computed =
      GymAnalyticsEngine.computeMemberMetrics(
        members = listOf(m),
        attendance = emptyList(),
        payments = emptyList(),
        followUps = emptyList(),
        reminders = emptyList(),
        inactivityThresholdDays = 14,
        expiringSoonWindowDays = 7,
        todayEpochDay = epoch,
      )
    val csv = CsvExporter.membersToCsv(computed)
    assertTrue(csv.contains("\"Doe, Jane\""))
    assertTrue(csv.contains("\"Monthly \"\"Pro\"\"\""))
  }
}
