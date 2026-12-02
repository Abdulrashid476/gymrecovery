package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.ai.AiRepository
import com.example.data.ai.AiResult
import com.example.data.ai.GymSanitizer
import com.example.data.ai.MessageDraftRequest
import com.example.data.ai.MessageTone
import com.example.data.local.FollowUpEntity
import com.example.data.local.GymOwnerEntity
import com.example.data.local.PaymentEntity
import com.example.data.local.RenewalReminderEntity
import com.example.data.repository.GymRepository
import com.example.domain.AttendanceDisplayItem
import com.example.domain.CheckInResult
import com.example.domain.DashboardMetrics
import com.example.domain.DatabaseHealthReport
import com.example.domain.DateRangePreset
import com.example.domain.GymAnalyticsEngine
import com.example.domain.MemberFilter
import com.example.domain.MemberWithMetrics
import com.example.domain.PaymentDisplayItem
import com.example.util.CsvExporter
import com.example.util.DateUtils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class DuplicateCheckInPrompt(
  val memberId: Long,
  val memberName: String,
  val existingTimeFormatted: String,
  val source: String,
)

data class AiAssistantUiState(
  val isGenerating: Boolean = false,
  val retentionInsights: AiResult? = null,
  val assistantAnswer: AiResult? = null,
  val reportSummary: AiResult? = null,
  val draftedMessage: String = "",
  val draftTitle: String = "",
  val draftMemberId: Long? = null,
  val errorMessage: String? = null,
)

data class GymWorkspaceUiState(
  val isLoading: Boolean = true,
  val owner: GymOwnerEntity? = null,
  val autoRemindersEnabled: Boolean = true,
  val allMembers: List<MemberWithMetrics> = emptyList(),
  val filteredMembers: List<MemberWithMetrics> = emptyList(),
  val inactiveWatchlist: List<MemberWithMetrics> = emptyList(),
  val renewalWatchlist: List<MemberWithMetrics> = emptyList(),
  val attendanceItems: List<AttendanceDisplayItem> = emptyList(),
  val paymentItems: List<PaymentDisplayItem> = emptyList(),
  val followUps: List<FollowUpEntity> = emptyList(),
  val reminders: List<RenewalReminderEntity> = emptyList(),
  val dashboardMetrics: DashboardMetrics? = null,
  val memberSearchQuery: String = "",
  val memberFilter: MemberFilter = MemberFilter.ALL,
  val paymentSearchQuery: String = "",
  val dateRangePreset: DateRangePreset = DateRangePreset.THIRTY_DAYS,
  val customStartEpochDay: Long? = null,
  val customEndEpochDay: Long? = null,
  val healthReport: DatabaseHealthReport? = null,
  val snackbarMessage: String? = null,
  val duplicatePrompt: DuplicateCheckInPrompt? = null,
  val aiState: AiAssistantUiState = AiAssistantUiState(),
)

private data class FilterControls(
  val memberSearch: String = "",
  val memberFilter: MemberFilter = MemberFilter.ALL,
  val paymentSearch: String = "",
  val dateRangePreset: DateRangePreset = DateRangePreset.THIRTY_DAYS,
  val customStartEpochDay: Long? = null,
  val customEndEpochDay: Long? = null,
)

private data class TransientControls(
  val snackbarMessage: String? = null,
  val duplicatePrompt: DuplicateCheckInPrompt? = null,
  val healthReport: DatabaseHealthReport? = null,
  val aiState: AiAssistantUiState = AiAssistantUiState(),
)

class GymWorkspaceViewModel(
  private val ownerId: Long,
  private val repository: GymRepository,
  private val aiRepository: AiRepository,
) : ViewModel() {

  private val filterControls = MutableStateFlow(FilterControls())
  private val transientControls = MutableStateFlow(TransientControls())

  private val baseDataFlow =
    combine(
      repository.observeOwner(ownerId),
      repository.observeMembers(ownerId),
      repository.observeAttendance(ownerId),
      repository.observePayments(ownerId),
      repository.observeFollowUps(ownerId),
    ) { owner, members, attendance, payments, followUps ->
      BaseBundle(owner, members, attendance, payments, followUps)
    }

  private val secondaryFlow =
    combine(
      repository.observeReminders(ownerId),
      repository.autoRemindersEnabled,
      filterControls,
      transientControls,
    ) { reminders, autoReminders, filters, transient ->
      SecondaryBundle(reminders, autoReminders, filters, transient)
    }

  val uiState: StateFlow<GymWorkspaceUiState> =
    combine(baseDataFlow, secondaryFlow) { base, secondary ->
        val owner = base.owner
        val thresholdDays = owner?.inactivityThresholdDays ?: 14
        val expiringWindow = owner?.expiringSoonWindowDays ?: 7
        val today = DateUtils.todayEpochDay()

        val membersWithMetrics =
          GymAnalyticsEngine.computeMemberMetrics(
            members = base.members,
            attendance = base.attendance,
            payments = base.payments,
            followUps = base.followUps,
            reminders = secondary.reminders,
            inactivityThresholdDays = thresholdDays,
            expiringSoonWindowDays = expiringWindow,
            todayEpochDay = today,
          )

        val filters = secondary.filters
        val (rangeStart, rangeEnd) =
          if (filters.customStartEpochDay != null && filters.customEndEpochDay != null) {
            filters.customStartEpochDay to filters.customEndEpochDay
          } else {
            (today - filters.dateRangePreset.days.toLong() + 1L) to today
          }

        val dashboard =
          GymAnalyticsEngine.computeDashboardMetrics(
            membersWithMetrics = membersWithMetrics,
            attendance = base.attendance,
            payments = base.payments,
            startEpochDay = rangeStart,
            endEpochDay = rangeEnd,
            chartDays = if (filters.dateRangePreset == DateRangePreset.SEVEN_DAYS) 7 else 10,
            todayEpochDay = today,
          )

        val filteredMembers =
          GymAnalyticsEngine.filterMembers(
            members = membersWithMetrics,
            query = filters.memberSearch,
            filter = filters.memberFilter,
          )

        val memberMap = base.members.associateBy { it.id }

        val attendanceItems =
          base.attendance
            .filter { it.checkInDateEpochDay in rangeStart..rangeEnd }
            .map { att ->
              val m = memberMap[att.memberId]
              AttendanceDisplayItem(
                attendance = att,
                memberName = m?.fullName ?: "Member #${att.memberId}",
                memberPlan = m?.planName ?: "-",
              )
            }

        val pq = filters.paymentSearch.trim().lowercase()
        val paymentItems =
          base.payments
            .filter { it.paymentDateEpochDay in rangeStart..rangeEnd }
            .map { pay ->
              PaymentDisplayItem(
                payment = pay,
                memberName = memberMap[pay.memberId]?.fullName ?: "Member #${pay.memberId}",
              )
            }
            .filter { item ->
              pq.isEmpty() ||
                item.memberName.lowercase().contains(pq) ||
                item.payment.membershipPlan.lowercase().contains(pq) ||
                item.payment.method.lowercase().contains(pq) ||
                item.payment.status.lowercase().contains(pq) ||
                item.payment.description.lowercase().contains(pq)
            }

        val inactiveWatchlist =
          membersWithMetrics
            .filter { it.isInactiveFlagged }
            .sortedByDescending { it.effectiveDaysInactive }

        val renewalWatchlist =
          membersWithMetrics
            .filter { it.member.status != "ARCHIVED" && (it.isExpired || it.isExpiringSoon) }
            .sortedBy { it.daysUntilExpiry }

        GymWorkspaceUiState(
          isLoading = false,
          owner = owner,
          autoRemindersEnabled = secondary.autoReminders,
          allMembers = membersWithMetrics,
          filteredMembers = filteredMembers,
          inactiveWatchlist = inactiveWatchlist,
          renewalWatchlist = renewalWatchlist,
          attendanceItems = attendanceItems,
          paymentItems = paymentItems,
          followUps = base.followUps,
          reminders = secondary.reminders,
          dashboardMetrics = dashboard,
          memberSearchQuery = filters.memberSearch,
          memberFilter = filters.memberFilter,
          paymentSearchQuery = filters.paymentSearch,
          dateRangePreset = filters.dateRangePreset,
          customStartEpochDay = filters.customStartEpochDay,
          customEndEpochDay = filters.customEndEpochDay,
          healthReport = secondary.transient.healthReport,
          snackbarMessage = secondary.transient.snackbarMessage,
          duplicatePrompt = secondary.transient.duplicatePrompt,
          aiState = secondary.transient.aiState,
        )
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = GymWorkspaceUiState(),
      )

  init {
    refreshHealthReport()
  }

  fun setMemberSearch(query: String) {
    filterControls.update { it.copy(memberSearch = query) }
  }

  fun setMemberFilter(filter: MemberFilter) {
    filterControls.update { it.copy(memberFilter = filter) }
  }

  fun setPaymentSearch(query: String) {
    filterControls.update { it.copy(paymentSearch = query) }
  }

  fun setDateRangePreset(preset: DateRangePreset) {
    filterControls.update {
      it.copy(
        dateRangePreset = preset,
        customStartEpochDay = null,
        customEndEpochDay = null,
      )
    }
  }

  fun setCustomDateRange(startIso: String, endIso: String): String? {
    val start = DateUtils.parseIsoToEpochDay(startIso)
      ?: return "Enter start date as YYYY-MM-DD."
    val end = DateUtils.parseIsoToEpochDay(endIso)
      ?: return "Enter end date as YYYY-MM-DD."
    if (end < start) return "End date must be on or after start date."
    filterControls.update {
      it.copy(customStartEpochDay = start, customEndEpochDay = end)
    }
    return null
  }

  fun clearSnackbar() {
    transientControls.update { it.copy(snackbarMessage = null) }
  }

  fun showMessage(msg: String) {
    transientControls.update { it.copy(snackbarMessage = msg) }
  }

  fun dismissDuplicatePrompt() {
    transientControls.update { it.copy(duplicatePrompt = null) }
  }

  fun saveMember(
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
  ) {
    val rateCents = parseDollarsToCents(monthlyRateDollarsText)
    if (rateCents == null || rateCents < 0L) {
      onResult("Enter a valid monthly rate (e.g., 79.00).")
      return
    }
    val startDay = DateUtils.parseIsoToEpochDay(startDateIso)
    if (startDay == null) {
      onResult("Start date must use YYYY-MM-DD format.")
      return
    }
    val endDay = DateUtils.parseIsoToEpochDay(endDateIso)
    if (endDay == null) {
      onResult("End date must use YYYY-MM-DD format.")
      return
    }

    viewModelScope.launch {
      val result =
        repository.saveMember(
          ownerId = ownerId,
          memberId = memberId,
          fullName = fullName,
          email = email,
          phone = phone,
          planName = planName,
          monthlyRateCents = rateCents,
          startDateEpochDay = startDay,
          endDateEpochDay = endDay,
          status = status,
          emergencyContactName = emergencyContactName,
          emergencyContactPhone = emergencyContactPhone,
          notes = notes,
        )
      if (result.isSuccess) {
        refreshHealthReport()
        showMessage(if (memberId == null) "Member added." else "Member updated.")
        onResult(null)
      } else {
        onResult(result.exceptionOrNull()?.message ?: "Failed to save member.")
      }
    }
  }

  fun setMemberArchived(memberId: Long, archived: Boolean) {
    viewModelScope.launch {
      val result = repository.setMemberArchived(ownerId, memberId, archived)
      if (result.isSuccess) {
        showMessage(if (archived) "Member archived." else "Member restored to active.")
      } else {
        showMessage(result.exceptionOrNull()?.message ?: "Unable to update member status.")
      }
    }
  }

  fun recordCheckIn(memberId: Long, memberName: String, source: String = "FRONT_DESK", notes: String = "") {
    viewModelScope.launch {
      when (val res = repository.recordCheckIn(ownerId, memberId, source = source, notes = notes)) {
        is CheckInResult.Success -> {
          refreshHealthReport()
          showMessage("Checked in $memberName at ${DateUtils.formatTimeOnly(System.currentTimeMillis())}")
        }
        is CheckInResult.DuplicateDetected -> {
          transientControls.update {
            it.copy(
              duplicatePrompt =
                DuplicateCheckInPrompt(
                  memberId = memberId,
                  memberName = memberName,
                  existingTimeFormatted = DateUtils.formatTimeOnly(res.existingCheckInEpochMs),
                  source = source,
                )
            )
          }
        }
        is CheckInResult.Error -> showMessage(res.message)
      }
    }
  }

  fun forceDuplicateCheckIn() {
    val prompt = transientControls.value.duplicatePrompt ?: return
    viewModelScope.launch {
      transientControls.update { it.copy(duplicatePrompt = null) }
      when (
        val res =
          repository.recordCheckIn(
            ownerId = ownerId,
            memberId = prompt.memberId,
            source = prompt.source,
            notes = "2nd visit today",
            allowDuplicate = true,
          )
      ) {
        is CheckInResult.Success -> {
          refreshHealthReport()
          showMessage("Recorded additional check-in for ${prompt.memberName}.")
        }
        is CheckInResult.Error -> showMessage(res.message)
        is CheckInResult.DuplicateDetected -> Unit
      }
    }
  }

  fun savePayment(
    paymentId: Long?,
    memberId: Long,
    amountDollarsText: String,
    dateIso: String,
    method: String,
    status: String,
    membershipPlan: String,
    description: String,
    onResult: (String?) -> Unit,
  ) {
    val amountCents = parseDollarsToCents(amountDollarsText)
    if (amountCents == null || amountCents <= 0L) {
      onResult("Enter a valid positive amount (e.g., 89.00).")
      return
    }
    val dateEpoch = DateUtils.parseIsoToEpochDay(dateIso)
    if (dateEpoch == null) {
      onResult("Payment date must use YYYY-MM-DD format.")
      return
    }

    viewModelScope.launch {
      val result =
        repository.savePayment(
          ownerId = ownerId,
          paymentId = paymentId,
          memberId = memberId,
          amountCents = amountCents,
          paymentDateEpochDay = dateEpoch,
          method = method,
          status = status,
          membershipPlan = membershipPlan,
          description = description,
        )
      if (result.isSuccess) {
        refreshHealthReport()
        showMessage(if (paymentId == null) "Payment recorded." else "Payment updated.")
        onResult(null)
      } else {
        onResult(result.exceptionOrNull()?.message ?: "Failed to record payment.")
      }
    }
  }

  fun markFollowUpCompleted(member: MemberWithMetrics, note: String) {
    viewModelScope.launch {
      val reason = member.inactivityReason ?: "Manual owner follow-up"
      val res =
        repository.markFollowUpCompleted(
          ownerId = ownerId,
          memberId = member.member.id,
          reason = reason,
          note = note.ifBlank { "Follow-up completed by owner." },
          lastVisitEpochMs = member.lastCheckInEpochMs,
        )
      if (res.isSuccess) {
        showMessage("Follow-up logged for ${member.member.fullName}.")
      } else {
        showMessage(res.exceptionOrNull()?.message ?: "Could not save follow-up.")
      }
    }
  }

  fun updateReminderStatus(
    member: MemberWithMetrics,
    status: String,
    channel: String = "IN_APP",
    messageDraft: String? = null,
  ) {
    viewModelScope.launch {
      val type =
        when {
          member.isExpired -> "EXPIRED"
          member.isExpiringSoon -> "EXPIRING_SOON"
          else -> "RE_ENGAGEMENT"
        }
      val draft =
        messageDraft
          ?: member.latestReminder?.messageDraft
          ?: "Hi ${member.member.fullName.substringBefore(" ")}, your ${member.member.planName} ends ${DateUtils.epochDayToDisplay(member.member.endDateEpochDay)}."
      val res =
        repository.saveReminderAction(
          ownerId = ownerId,
          memberId = member.member.id,
          reminderType = type,
          channel = channel,
          status = status,
          messageDraft = draft,
        )
      if (res.isSuccess) {
        showMessage("Reminder marked $status for ${member.member.fullName}.")
      } else {
        showMessage(res.exceptionOrNull()?.message ?: "Failed to update reminder.")
      }
    }
  }

  fun renewMember30Days(memberId: Long, memberName: String) {
    viewModelScope.launch {
      val res = repository.renewMemberByDays(ownerId, memberId, 30)
      if (res.isSuccess) {
        showMessage("Renewed $memberName for +30 days.")
      } else {
        showMessage(res.exceptionOrNull()?.message ?: "Renewal failed.")
      }
    }
  }

  fun updateOwnerProfile(
    fullName: String,
    gymName: String,
    email: String,
    inactivityDays: Int,
    expiringWindowDays: Int,
    onResult: (String?) -> Unit,
  ) {
    viewModelScope.launch {
      val res =
        repository.updateOwnerProfile(
          ownerId = ownerId,
          fullName = fullName,
          gymName = gymName,
          email = email,
          inactivityThresholdDays = inactivityDays,
          expiringSoonWindowDays = expiringWindowDays,
        )
      if (res.isSuccess) {
        showMessage("Gym settings saved.")
        onResult(null)
      } else {
        onResult(res.exceptionOrNull()?.message ?: "Failed to update profile.")
      }
    }
  }

  fun changePassword(
    currentPassword: String,
    newPassword: String,
    onResult: (String?) -> Unit,
  ) {
    viewModelScope.launch {
      val res = repository.changePassword(ownerId, currentPassword, newPassword)
      if (res.isSuccess) {
        showMessage("Password updated securely.")
        onResult(null)
      } else {
        onResult(res.exceptionOrNull()?.message ?: "Password change failed.")
      }
    }
  }

  fun setAutoRemindersEnabled(enabled: Boolean) {
    viewModelScope.launch { repository.setAutoRemindersEnabled(enabled) }
  }

  fun loadSampleData() {
    viewModelScope.launch {
      repository.loadSampleDataForCurrentOwner(ownerId)
      refreshHealthReport()
      showMessage("Sample demo members loaded (marked as Sample Data).")
    }
  }

  fun clearSampleData() {
    viewModelScope.launch {
      repository.clearSampleDataForOwner(ownerId)
      refreshHealthReport()
      showMessage("Sample demo records cleared.")
    }
  }

  fun refreshHealthReport() {
    viewModelScope.launch {
      val report = repository.getDatabaseHealth(ownerId)
      transientControls.update { it.copy(healthReport = report) }
    }
  }

  // AI Operations (Routed through AiRepository; uses exact local metrics & sanitized snapshot)
  fun generateRetentionInsights() {
    val state = uiState.value
    val metrics = state.dashboardMetrics ?: return
    val gymName = state.owner?.gymName ?: "Your Gym"
    viewModelScope.launch {
      transientControls.update {
        it.copy(aiState = it.aiState.copy(isGenerating = true, errorMessage = null))
      }
      val snapshot = GymSanitizer.buildSnapshot(gymName, state.allMembers, metrics)
      val result = aiRepository.generateRetentionInsights(snapshot)
      transientControls.update {
        it.copy(aiState = it.aiState.copy(isGenerating = false, retentionInsights = result))
      }
    }
  }

  fun askOwnerAssistant(question: String) {
    val cleanQ = question.trim()
    if (cleanQ.isEmpty()) return
    val state = uiState.value
    val metrics = state.dashboardMetrics ?: return
    val gymName = state.owner?.gymName ?: "Your Gym"
    viewModelScope.launch {
      transientControls.update {
        it.copy(aiState = it.aiState.copy(isGenerating = true, errorMessage = null))
      }
      val snapshot = GymSanitizer.buildSnapshot(gymName, state.allMembers, metrics)
      val payments = state.paymentItems.map { it.payment }
      val attendance = state.attendanceItems.map { it.attendance }
      val exactAnswer =
        GymAnalyticsEngine.answerOwnerQuestion(
          question = cleanQ,
          members = state.allMembers,
          payments = payments,
          attendance = attendance,
        )
      val result = aiRepository.askOwnerAssistant(cleanQ, snapshot, exactAnswer)
      transientControls.update {
        it.copy(aiState = it.aiState.copy(isGenerating = false, assistantAnswer = result))
      }
    }
  }

  fun draftMessageForMember(memberId: Long, tone: MessageTone) {
    val state = uiState.value
    val member = state.allMembers.firstOrNull { it.member.id == memberId } ?: return
    val gymName = state.owner?.gymName ?: "Your Gym"
    val firstName = member.member.fullName.trim().substringBefore(" ").ifBlank { "there" }
    viewModelScope.launch {
      transientControls.update {
        it.copy(aiState = it.aiState.copy(isGenerating = true, errorMessage = null))
      }
      val res =
        aiRepository.draftMemberMessage(
          MessageDraftRequest(
            gymName = gymName,
            memberFirstName = firstName,
            planName = member.member.planName,
            daysInactive = member.effectiveDaysInactive,
            endDateFormatted = DateUtils.epochDayToDisplay(member.member.endDateEpochDay),
            isExpired = member.isExpired,
            tone = tone,
          )
        )
      transientControls.update {
        it.copy(
          aiState =
            it.aiState.copy(
              isGenerating = false,
              draftedMessage = res.body,
              draftTitle = res.title,
              draftMemberId = memberId,
            )
        )
      }
    }
  }

  fun updateDraftMessage(text: String) {
    transientControls.update { it.copy(aiState = it.aiState.copy(draftedMessage = text)) }
  }

  fun saveDraftToMemberReminder(memberId: Long, draft: String) {
    val member = uiState.value.allMembers.firstOrNull { it.member.id == memberId } ?: return
    updateReminderStatus(
      member = member,
      status = "REVIEWED_SENT",
      channel = "IN_APP",
      messageDraft = draft,
    )
  }

  fun summarizeCurrentReport() {
    val state = uiState.value
    val metrics = state.dashboardMetrics ?: return
    val gymName = state.owner?.gymName ?: "Your Gym"
    val rangeLabel =
      if (state.customStartEpochDay != null && state.customEndEpochDay != null) {
        "${DateUtils.epochDayToDisplay(state.customStartEpochDay)} - ${DateUtils.epochDayToDisplay(state.customEndEpochDay)}"
      } else {
        "Last ${state.dateRangePreset.label}"
      }
    viewModelScope.launch {
      transientControls.update {
        it.copy(aiState = it.aiState.copy(isGenerating = true, errorMessage = null))
      }
      val res = aiRepository.summarizeReport(gymName, rangeLabel, metrics)
      transientControls.update {
        it.copy(aiState = it.aiState.copy(isGenerating = false, reportSummary = res))
      }
    }
  }

  fun buildMembersCsv(): String = CsvExporter.membersToCsv(uiState.value.filteredMembers)

  fun buildPaymentsCsv(): String {
    val state = uiState.value
    val nameMap = state.allMembers.associate { it.member.id to it.member.fullName }
    return CsvExporter.paymentsToCsv(state.paymentItems.map { it.payment }, nameMap)
  }

  fun buildAttendanceCsv(): String = CsvExporter.attendanceToCsv(uiState.value.attendanceItems)

  private fun parseDollarsToCents(input: String): Long? {
    val cleaned = input.trim().replace("$", "").replace(",", "")
    val value = cleaned.toDoubleOrNull() ?: return null
    return Math.round(value * 100.0)
  }

  private data class BaseBundle(
    val owner: GymOwnerEntity?,
    val members: List<com.example.data.local.MemberEntity>,
    val attendance: List<com.example.data.local.AttendanceEntity>,
    val payments: List<PaymentEntity>,
    val followUps: List<FollowUpEntity>,
  )

  private data class SecondaryBundle(
    val reminders: List<RenewalReminderEntity>,
    val autoReminders: Boolean,
    val filters: FilterControls,
    val transient: TransientControls,
  )

  class Factory(
    private val ownerId: Long,
    private val repository: GymRepository,
    private val aiRepository: AiRepository,
  ) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
      return GymWorkspaceViewModel(ownerId, repository, aiRepository) as T
    }
  }
}
