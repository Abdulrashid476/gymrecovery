package com.example.data.repository

import com.example.data.local.AttendanceEntity
import com.example.data.local.FollowUpEntity
import com.example.data.local.GymDatabase
import com.example.data.local.GymOwnerEntity
import com.example.data.local.MemberEntity
import com.example.data.local.PaymentEntity
import com.example.data.local.RenewalReminderEntity
import com.example.data.preferences.SessionPreferences
import com.example.data.security.PasswordHasher
import com.example.domain.CheckInResult
import com.example.domain.DatabaseHealthReport
import com.example.ui.theme.ThemeMode
import com.example.util.DateUtils
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

class GymRepository(
  private val db: GymDatabase,
  private val prefs: SessionPreferences,
) {
  private val ownerDao = db.ownerDao()
  private val memberDao = db.memberDao()
  private val attendanceDao = db.attendanceDao()
  private val paymentDao = db.paymentDao()
  private val followUpDao = db.followUpDao()
  private val reminderDao = db.renewalReminderDao()

  val currentOwnerId: Flow<Long?> = prefs.currentOwnerId
  val themeMode: Flow<ThemeMode> = prefs.themeMode
  val autoRemindersEnabled: Flow<Boolean> = prefs.autoRemindersEnabled

  fun observeOwner(ownerId: Long): Flow<GymOwnerEntity?> = ownerDao.observeOwnerById(ownerId)

  fun observeMembers(ownerId: Long): Flow<List<MemberEntity>> =
    memberDao.observeMembersByOwner(ownerId)

  fun observeAttendance(ownerId: Long): Flow<List<AttendanceEntity>> =
    attendanceDao.observeAttendanceByOwner(ownerId)

  fun observePayments(ownerId: Long): Flow<List<PaymentEntity>> =
    paymentDao.observePaymentsByOwner(ownerId)

  fun observeFollowUps(ownerId: Long): Flow<List<FollowUpEntity>> =
    followUpDao.observeFollowUpsByOwner(ownerId)

  fun observeReminders(ownerId: Long): Flow<List<RenewalReminderEntity>> =
    reminderDao.observeRemindersByOwner(ownerId)

  suspend fun setThemeMode(mode: ThemeMode) = prefs.setThemeMode(mode)

  suspend fun setAutoRemindersEnabled(enabled: Boolean) = prefs.setAutoRemindersEnabled(enabled)

  suspend fun registerOwner(
    fullName: String,
    email: String,
    gymName: String,
    password: String,
  ): Result<GymOwnerEntity> {
    val cleanName = fullName.trim()
    val cleanEmail = PasswordHasher.normalizeEmail(email)
    val cleanGym = gymName.trim()

    if (cleanName.isBlank()) return Result.failure(IllegalArgumentException("Owner name is required."))
    if (!PasswordHasher.isValidEmail(cleanEmail)) {
      return Result.failure(IllegalArgumentException("Please enter a valid email address."))
    }
    if (cleanGym.isBlank()) return Result.failure(IllegalArgumentException("Gym name is required."))
    if (password.length < 8) {
      return Result.failure(IllegalArgumentException("Password must be at least 8 characters."))
    }

    val existing = ownerDao.getOwnerByEmail(cleanEmail)
    if (existing != null) {
      return Result.failure(IllegalArgumentException("An account with that email already exists."))
    }

    val entity =
      GymOwnerEntity(
        fullName = cleanName,
        email = cleanEmail,
        gymName = cleanGym,
        passwordHash = PasswordHasher.hashPassword(password),
        isDemoAccount = false,
      )
    val id = ownerDao.insertOwner(entity)
    val saved = entity.copy(id = id)
    prefs.setCurrentOwnerId(id)
    return Result.success(saved)
  }

  suspend fun loginOwner(email: String, password: String): Result<GymOwnerEntity> {
    val cleanEmail = PasswordHasher.normalizeEmail(email)
    if (!PasswordHasher.isValidEmail(cleanEmail)) {
      return Result.failure(IllegalArgumentException("Enter a valid email address."))
    }
    if (password.isEmpty()) {
      return Result.failure(IllegalArgumentException("Password is required."))
    }
    val owner = ownerDao.getOwnerByEmail(cleanEmail)
      ?: return Result.failure(IllegalArgumentException("Invalid email or password."))

    if (!PasswordHasher.verifyPassword(password, owner.passwordHash)) {
      return Result.failure(IllegalArgumentException("Invalid email or password."))
    }

    prefs.setCurrentOwnerId(owner.id)
    return Result.success(owner)
  }

  suspend fun logout() {
    prefs.setCurrentOwnerId(null)
  }

  suspend fun updateOwnerProfile(
    ownerId: Long,
    fullName: String,
    gymName: String,
    email: String,
    inactivityThresholdDays: Int,
    expiringSoonWindowDays: Int,
  ): Result<GymOwnerEntity> {
    val current =
      ownerDao.getOwnerById(ownerId)
        ?: return Result.failure(IllegalStateException("Owner session not found."))
    val cleanName = fullName.trim()
    val cleanGym = gymName.trim()
    val cleanEmail = PasswordHasher.normalizeEmail(email)
    if (cleanName.isBlank() || cleanGym.isBlank()) {
      return Result.failure(IllegalArgumentException("Name and gym name cannot be empty."))
    }
    if (!PasswordHasher.isValidEmail(cleanEmail)) {
      return Result.failure(IllegalArgumentException("Please enter a valid email address."))
    }
    val existingWithEmail = ownerDao.getOwnerByEmail(cleanEmail)
    if (existingWithEmail != null && existingWithEmail.id != ownerId) {
      return Result.failure(IllegalArgumentException("That email is already in use by another owner."))
    }

    val updated =
      current.copy(
        fullName = cleanName,
        gymName = cleanGym,
        email = cleanEmail,
        inactivityThresholdDays = inactivityThresholdDays.coerceIn(1, 180),
        expiringSoonWindowDays = expiringSoonWindowDays.coerceIn(1, 60),
      )
    ownerDao.updateOwner(updated)
    return Result.success(updated)
  }

  suspend fun changePassword(
    ownerId: Long,
    currentPassword: String,
    newPassword: String,
  ): Result<Unit> {
    val owner =
      ownerDao.getOwnerById(ownerId)
        ?: return Result.failure(IllegalStateException("Owner account not found."))
    if (!PasswordHasher.verifyPassword(currentPassword, owner.passwordHash)) {
      return Result.failure(IllegalArgumentException("Current password is incorrect."))
    }
    if (newPassword.length < 8) {
      return Result.failure(IllegalArgumentException("New password must be at least 8 characters."))
    }
    ownerDao.updateOwner(owner.copy(passwordHash = PasswordHasher.hashPassword(newPassword)))
    return Result.success(Unit)
  }

  suspend fun saveMember(
    ownerId: Long,
    memberId: Long?,
    fullName: String,
    email: String,
    phone: String,
    planName: String,
    monthlyRateCents: Long,
    startDateEpochDay: Long,
    endDateEpochDay: Long,
    status: String,
    emergencyContactName: String,
    emergencyContactPhone: String,
    notes: String,
  ): Result<Long> {
    val cleanName = fullName.trim()
    val cleanEmail = email.trim()
    val cleanPhone = phone.trim()
    val cleanPlan = planName.trim()

    if (cleanName.isBlank()) return Result.failure(IllegalArgumentException("Member name is required."))
    if (cleanEmail.isNotBlank() && !PasswordHasher.isValidEmail(cleanEmail)) {
      return Result.failure(IllegalArgumentException("Member email format is invalid."))
    }
    if (cleanPlan.isBlank()) return Result.failure(IllegalArgumentException("Membership plan is required."))
    if (monthlyRateCents < 0L) return Result.failure(IllegalArgumentException("Rate cannot be negative."))
    if (endDateEpochDay < startDateEpochDay) {
      return Result.failure(IllegalArgumentException("End date must be on or after start date."))
    }

    val now = System.currentTimeMillis()
    return if (memberId == null) {
      val insertedId =
        memberDao.insertMember(
          MemberEntity(
            ownerId = ownerId,
            fullName = cleanName,
            email = cleanEmail,
            phone = cleanPhone,
            planName = cleanPlan,
            monthlyRateCents = monthlyRateCents,
            startDateEpochDay = startDateEpochDay,
            endDateEpochDay = endDateEpochDay,
            status = status,
            emergencyContactName = emergencyContactName.trim(),
            emergencyContactPhone = emergencyContactPhone.trim(),
            notes = notes.trim(),
            isSampleData = false,
            createdAtEpochMs = now,
            updatedAtEpochMs = now,
          )
        )
      Result.success(insertedId)
    } else {
      val existing =
        memberDao.getMemberById(ownerId, memberId)
          ?: return Result.failure(IllegalArgumentException("Member not found for your gym."))
      memberDao.updateMember(
        existing.copy(
          fullName = cleanName,
          email = cleanEmail,
          phone = cleanPhone,
          planName = cleanPlan,
          monthlyRateCents = monthlyRateCents,
          startDateEpochDay = startDateEpochDay,
          endDateEpochDay = endDateEpochDay,
          status = status,
          emergencyContactName = emergencyContactName.trim(),
          emergencyContactPhone = emergencyContactPhone.trim(),
          notes = notes.trim(),
          updatedAtEpochMs = now,
        )
      )
      Result.success(memberId)
    }
  }

  suspend fun setMemberArchived(ownerId: Long, memberId: Long, archived: Boolean): Result<Unit> {
    memberDao.getMemberById(ownerId, memberId)
      ?: return Result.failure(IllegalArgumentException("Member not found for your gym."))
    memberDao.updateMemberStatus(ownerId, memberId, if (archived) "ARCHIVED" else "ACTIVE")
    return Result.success(Unit)
  }

  suspend fun recordCheckIn(
    ownerId: Long,
    memberId: Long,
    source: String = "FRONT_DESK",
    notes: String = "",
    allowDuplicate: Boolean = false,
    nowMillis: Long = System.currentTimeMillis(),
  ): CheckInResult {
    val member =
      memberDao.getMemberById(ownerId, memberId)
        ?: return CheckInResult.Error("Member not found for your gym.")
    if (member.status == "ARCHIVED") {
      return CheckInResult.Error("Cannot check in an archived member. Restore them first.")
    }

    val epochDay = DateUtils.epochDayFromMillis(nowMillis)
    if (!allowDuplicate) {
      val existing = attendanceDao.findCheckInOnDay(ownerId, memberId, epochDay)
      if (existing != null) {
        return CheckInResult.DuplicateDetected(existing.checkInEpochMs)
      }
    }

    attendanceDao.insertAttendance(
      AttendanceEntity(
        ownerId = ownerId,
        memberId = memberId,
        checkInEpochMs = nowMillis,
        checkInDateEpochDay = epochDay,
        source = source,
        notes = notes.trim(),
      )
    )
    return CheckInResult.Success
  }

  suspend fun savePayment(
    ownerId: Long,
    paymentId: Long?,
    memberId: Long,
    amountCents: Long,
    paymentDateEpochDay: Long,
    method: String,
    status: String,
    membershipPlan: String,
    description: String,
  ): Result<Long> {
    val member =
      memberDao.getMemberById(ownerId, memberId)
        ?: return Result.failure(IllegalArgumentException("Selected member does not belong to your gym."))
    if (amountCents <= 0L) {
      return Result.failure(IllegalArgumentException("Payment amount must be greater than $0.00."))
    }
    val plan = membershipPlan.trim().ifBlank { member.planName }
    return if (paymentId == null) {
      val id =
        paymentDao.insertPayment(
          PaymentEntity(
            ownerId = ownerId,
            memberId = memberId,
            amountCents = amountCents,
            paymentDateEpochDay = paymentDateEpochDay,
            method = method,
            status = status,
            membershipPlan = plan,
            description = description.trim(),
          )
        )
      Result.success(id)
    } else {
      val existing =
        paymentDao.getPaymentById(ownerId, paymentId)
          ?: return Result.failure(IllegalArgumentException("Payment record not found for your gym."))
      paymentDao.updatePayment(
        existing.copy(
          memberId = memberId,
          amountCents = amountCents,
          paymentDateEpochDay = paymentDateEpochDay,
          method = method,
          status = status,
          membershipPlan = plan,
          description = description.trim(),
        )
      )
      Result.success(paymentId)
    }
  }

  suspend fun markFollowUpCompleted(
    ownerId: Long,
    memberId: Long,
    reason: String,
    note: String,
    lastVisitEpochMs: Long?,
  ): Result<Unit> {
    memberDao.getMemberById(ownerId, memberId)
      ?: return Result.failure(IllegalArgumentException("Member not found for your gym."))
    val now = System.currentTimeMillis()
    followUpDao.insertFollowUp(
      FollowUpEntity(
        ownerId = ownerId,
        memberId = memberId,
        reason = reason,
        status = "COMPLETED",
        note = note.trim(),
        lastVisitEpochMs = lastVisitEpochMs,
        completedAtEpochMs = now,
        createdAtEpochMs = now,
      )
    )
    return Result.success(Unit)
  }

  suspend fun saveReminderAction(
    ownerId: Long,
    memberId: Long,
    reminderType: String,
    channel: String,
    status: String,
    messageDraft: String,
  ): Result<Unit> {
    memberDao.getMemberById(ownerId, memberId)
      ?: return Result.failure(IllegalArgumentException("Member not found for your gym."))
    val existing = reminderDao.getReminderForMember(ownerId, memberId)
    val now = System.currentTimeMillis()
    if (existing == null) {
      reminderDao.insertReminder(
        RenewalReminderEntity(
          ownerId = ownerId,
          memberId = memberId,
          reminderType = reminderType,
          channel = channel,
          status = status,
          messageDraft = messageDraft.trim(),
          updatedAtEpochMs = now,
          createdAtEpochMs = now,
        )
      )
    } else {
      reminderDao.updateReminder(
        existing.copy(
          reminderType = reminderType,
          channel = channel,
          status = status,
          messageDraft = messageDraft.trim(),
          updatedAtEpochMs = now,
        )
      )
    }
    return Result.success(Unit)
  }

  suspend fun renewMemberByDays(
    ownerId: Long,
    memberId: Long,
    daysToAdd: Int = 30,
  ): Result<Unit> {
    val member =
      memberDao.getMemberById(ownerId, memberId)
        ?: return Result.failure(IllegalArgumentException("Member not found for your gym."))
    val today = DateUtils.todayEpochDay()
    val baseDay = maxOf(member.endDateEpochDay, today)
    val newEndDay = baseDay + daysToAdd
    memberDao.renewMember(ownerId, memberId, newEndDay)
    saveReminderAction(
      ownerId = ownerId,
      memberId = memberId,
      reminderType = "EXPIRING_SOON",
      channel = "IN_APP",
      status = "RENEWED",
      messageDraft = "Membership renewed +$daysToAdd days to ${DateUtils.epochDayToDisplay(newEndDay)}.",
    )
    return Result.success(Unit)
  }

  suspend fun getDatabaseHealth(ownerId: Long): DatabaseHealthReport {
    return DatabaseHealthReport(
      schemaVersion = GymDatabase.SCHEMA_VERSION,
      memberCount = memberDao.countMembersForOwner(ownerId),
      attendanceCount = attendanceDao.countAttendanceForOwner(ownerId),
      paymentCount = paymentDao.countPaymentsForOwner(ownerId),
      statusLabel = "OK (Local SQLite Room v${GymDatabase.SCHEMA_VERSION})",
    )
  }

  /**
   * Dedicated demo gym account with clearly labeled sample records.
   * Never touches or mixes with any real gym owner's records.
   */
  suspend fun signInDemoGym(): GymOwnerEntity {
    val demoEmail = "demo@ironpulse.local"
    val existing = ownerDao.getOwnerByEmail(demoEmail)
    if (existing != null) {
      val count = memberDao.countMembersForOwner(existing.id)
      if (count == 0) {
        seedSampleRecordsForOwner(existing.id)
      }
      prefs.setCurrentOwnerId(existing.id)
      return existing
    }

    val ownerId =
      ownerDao.insertOwner(
        GymOwnerEntity(
          fullName = "Alex Rivera",
          email = demoEmail,
          gymName = "IronPulse Athletics (Demo)",
          passwordHash = PasswordHasher.hashPassword("DemoGym2026!"),
          inactivityThresholdDays = 14,
          expiringSoonWindowDays = 7,
          isDemoAccount = true,
        )
      )
    seedSampleRecordsForOwner(ownerId)
    prefs.setCurrentOwnerId(ownerId)
    return ownerDao.getOwnerById(ownerId)!!
  }

  suspend fun loadSampleDataForCurrentOwner(ownerId: Long) {
    seedSampleRecordsForOwner(ownerId)
  }

  suspend fun clearSampleDataForOwner(ownerId: Long) {
    memberDao.deleteSampleMembersForOwner(ownerId)
  }

  private suspend fun seedSampleRecordsForOwner(ownerId: Long) {
    val today = DateUtils.todayEpochDay()
    val nowMs = System.currentTimeMillis()
    val dayMs = 86_400_000L

    data class SeedSpec(
      val name: String,
      val email: String,
      val phone: String,
      val plan: String,
      val rateCents: Long,
      val startOffset: Int,
      val endOffset: Int,
      val status: String,
      val visitOffsets: List<Int>,
      val emergencyName: String,
      val emergencyPhone: String,
      val notes: String,
    )

    val specs =
      listOf(
        SeedSpec(
          name = "Maya Lin",
          email = "maya.lin@sample.local",
          phone = "555-0104",
          plan = "Monthly Unlimited",
          rateCents = 8900,
          startOffset = -90,
          endOffset = 18,
          status = "ACTIVE",
          visitOffsets = listOf(-1, -3, -5, -8, -11),
          emergencyName = "David Lin",
          emergencyPhone = "555-0199",
          notes = "Prefers 6am conditioning classes.",
        ),
        SeedSpec(
          name = "Marcus Vance",
          email = "marcus.v@sample.local",
          phone = "555-0118",
          plan = "Personal Training+",
          rateCents = 18900,
          startOffset = -60,
          endOffset = 12,
          status = "ACTIVE",
          visitOffsets = listOf(-19, -24, -29),
          emergencyName = "Elena Vance",
          emergencyPhone = "555-0188",
          notes = "Recovering from mild knee strain; prefers low-impact.",
        ),
        SeedSpec(
          name = "Chloe Bennett",
          email = "chloe.b@sample.local",
          phone = "555-0122",
          plan = "Monthly Unlimited",
          rateCents = 8900,
          startOffset = -45,
          endOffset = 3,
          status = "ACTIVE",
          visitOffsets = listOf(-2, -6, -9),
          emergencyName = "Sam Bennett",
          emergencyPhone = "555-0177",
          notes = "Interested in annual renewal discount.",
        ),
        SeedSpec(
          name = "Devon Brooks",
          email = "devon.b@sample.local",
          phone = "555-0135",
          plan = "3-Day Flex",
          rateCents = 6500,
          startOffset = -75,
          endOffset = -4,
          status = "ACTIVE",
          visitOffsets = listOf(-16, -21),
          emergencyName = "Tara Brooks",
          emergencyPhone = "555-0166",
          notes = "Travels frequently for work.",
        ),
        SeedSpec(
          name = "Nadia Okafor",
          email = "nadia.o@sample.local",
          phone = "555-0149",
          plan = "Annual Pro",
          rateCents = 7500,
          startOffset = -120,
          endOffset = 245,
          status = "ACTIVE",
          visitOffsets = listOf(0, -2, -4, -7),
          emergencyName = "Chidi Okafor",
          emergencyPhone = "555-0155",
          notes = "Consistent evening strength member.",
        ),
        SeedSpec(
          name = "Liam Carter",
          email = "liam.c@sample.local",
          phone = "555-0161",
          plan = "3-Day Flex",
          rateCents = 6500,
          startOffset = -22,
          endOffset = 8,
          status = "ACTIVE",
          visitOffsets = emptyList(),
          emergencyName = "Grace Carter",
          emergencyPhone = "555-0144",
          notes = "Signed up online; hasn't completed onboarding visit yet.",
        ),
      )

    specs.forEachIndexed { idx, spec ->
      val mId =
        memberDao.insertMember(
          MemberEntity(
            ownerId = ownerId,
            fullName = spec.name,
            email = spec.email,
            phone = spec.phone,
            planName = spec.plan,
            monthlyRateCents = spec.rateCents,
            startDateEpochDay = today + spec.startOffset,
            endDateEpochDay = today + spec.endOffset,
            status = spec.status,
            emergencyContactName = spec.emergencyName,
            emergencyContactPhone = spec.emergencyPhone,
            notes = spec.notes,
            isSampleData = true,
          )
        )

      spec.visitOffsets.forEach { offset ->
        val visitDay = today + offset
        val visitMs = nowMs + (offset * dayMs) - ((idx + 1) * 3_600_000L)
        attendanceDao.insertAttendance(
          AttendanceEntity(
            ownerId = ownerId,
            memberId = mId,
            checkInEpochMs = visitMs,
            checkInDateEpochDay = visitDay,
            source = if (offset % 2 == 0) "KIOSK" else "FRONT_DESK",
            notes = if (offset == 0) "Morning session" else "",
          )
        )
      }

      paymentDao.insertPayment(
        PaymentEntity(
          ownerId = ownerId,
          memberId = mId,
          amountCents = spec.rateCents,
          paymentDateEpochDay = today - (idx * 3 + 2),
          method = if (idx % 2 == 0) "EXTERNAL_POS" else "BANK_TRANSFER",
          status = if (spec.endOffset < 0) "PENDING" else "PAID",
          membershipPlan = spec.plan,
          description = "Sample billing cycle record",
        )
      )
    }

    // Add one sample reminder for expiring member
    val members = memberDao.getMembersByOwner(ownerId)
    val expiring = members.firstOrNull { it.fullName == "Chloe Bennett" }
    if (expiring != null) {
      reminderDao.insertReminder(
        RenewalReminderEntity(
          ownerId = ownerId,
          memberId = expiring.id,
          reminderType = "EXPIRING_SOON",
          channel = "IN_APP",
          status = "PENDING",
          messageDraft = "Hi Chloe, your Monthly Unlimited plan renews in 3 days!",
        )
      )
    }
  }
}
