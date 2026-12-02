package com.example.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
  tableName = "gym_owners",
  indices = [Index(value = ["email"], unique = true)],
)
data class GymOwnerEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  @ColumnInfo(name = "full_name") val fullName: String,
  val email: String,
  @ColumnInfo(name = "gym_name") val gymName: String,
  @ColumnInfo(name = "password_hash") val passwordHash: String,
  @ColumnInfo(name = "inactivity_threshold_days") val inactivityThresholdDays: Int = 14,
  @ColumnInfo(name = "expiring_soon_window_days") val expiringSoonWindowDays: Int = 7,
  @ColumnInfo(name = "is_demo_account") val isDemoAccount: Boolean = false,
  @ColumnInfo(name = "created_at_epoch_ms") val createdAtEpochMs: Long = System.currentTimeMillis(),
)

@Entity(
  tableName = "members",
  foreignKeys =
    [
      ForeignKey(
        entity = GymOwnerEntity::class,
        parentColumns = ["id"],
        childColumns = ["owner_id"],
        onDelete = ForeignKey.CASCADE,
      )
    ],
  indices =
    [
      Index(value = ["owner_id"]),
      Index(value = ["owner_id", "status"]),
      Index(value = ["owner_id", "end_date_epoch_day"]),
    ],
)
data class MemberEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  @ColumnInfo(name = "owner_id") val ownerId: Long,
  @ColumnInfo(name = "full_name") val fullName: String,
  val email: String,
  val phone: String,
  @ColumnInfo(name = "plan_name") val planName: String,
  @ColumnInfo(name = "monthly_rate_cents") val monthlyRateCents: Long,
  @ColumnInfo(name = "start_date_epoch_day") val startDateEpochDay: Long,
  @ColumnInfo(name = "end_date_epoch_day") val endDateEpochDay: Long,
  val status: String = "ACTIVE", // ACTIVE, PAUSED, ARCHIVED
  @ColumnInfo(name = "emergency_contact_name") val emergencyContactName: String = "",
  @ColumnInfo(name = "emergency_contact_phone") val emergencyContactPhone: String = "",
  val notes: String = "",
  @ColumnInfo(name = "is_sample_data") val isSampleData: Boolean = false,
  @ColumnInfo(name = "created_at_epoch_ms") val createdAtEpochMs: Long = System.currentTimeMillis(),
  @ColumnInfo(name = "updated_at_epoch_ms") val updatedAtEpochMs: Long = System.currentTimeMillis(),
)

@Entity(
  tableName = "attendance",
  foreignKeys =
    [
      ForeignKey(
        entity = GymOwnerEntity::class,
        parentColumns = ["id"],
        childColumns = ["owner_id"],
        onDelete = ForeignKey.CASCADE,
      ),
      ForeignKey(
        entity = MemberEntity::class,
        parentColumns = ["id"],
        childColumns = ["member_id"],
        onDelete = ForeignKey.CASCADE,
      ),
    ],
  indices =
    [
      Index(value = ["owner_id"]),
      Index(value = ["member_id"]),
      Index(value = ["owner_id", "check_in_date_epoch_day"]),
      Index(value = ["member_id", "check_in_date_epoch_day"]),
    ],
)
data class AttendanceEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  @ColumnInfo(name = "owner_id") val ownerId: Long,
  @ColumnInfo(name = "member_id") val memberId: Long,
  @ColumnInfo(name = "check_in_epoch_ms") val checkInEpochMs: Long,
  @ColumnInfo(name = "check_in_date_epoch_day") val checkInDateEpochDay: Long,
  val source: String = "FRONT_DESK",
  val notes: String = "",
)

@Entity(
  tableName = "payments",
  foreignKeys =
    [
      ForeignKey(
        entity = GymOwnerEntity::class,
        parentColumns = ["id"],
        childColumns = ["owner_id"],
        onDelete = ForeignKey.CASCADE,
      ),
      ForeignKey(
        entity = MemberEntity::class,
        parentColumns = ["id"],
        childColumns = ["member_id"],
        onDelete = ForeignKey.CASCADE,
      ),
    ],
  indices =
    [
      Index(value = ["owner_id"]),
      Index(value = ["member_id"]),
      Index(value = ["owner_id", "payment_date_epoch_day"]),
    ],
)
data class PaymentEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  @ColumnInfo(name = "owner_id") val ownerId: Long,
  @ColumnInfo(name = "member_id") val memberId: Long,
  @ColumnInfo(name = "amount_cents") val amountCents: Long,
  @ColumnInfo(name = "payment_date_epoch_day") val paymentDateEpochDay: Long,
  val method: String = "CASH", // CASH, BANK_TRANSFER, EXTERNAL_POS, CHECK, OTHER
  val status: String = "PAID", // PAID, PENDING, REFUNDED
  @ColumnInfo(name = "membership_plan") val membershipPlan: String,
  val description: String = "",
  @ColumnInfo(name = "created_at_epoch_ms") val createdAtEpochMs: Long = System.currentTimeMillis(),
)

@Entity(
  tableName = "follow_ups",
  foreignKeys =
    [
      ForeignKey(
        entity = GymOwnerEntity::class,
        parentColumns = ["id"],
        childColumns = ["owner_id"],
        onDelete = ForeignKey.CASCADE,
      ),
      ForeignKey(
        entity = MemberEntity::class,
        parentColumns = ["id"],
        childColumns = ["member_id"],
        onDelete = ForeignKey.CASCADE,
      ),
    ],
  indices =
    [
      Index(value = ["owner_id"]),
      Index(value = ["member_id"]),
      Index(value = ["owner_id", "status"]),
    ],
)
data class FollowUpEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  @ColumnInfo(name = "owner_id") val ownerId: Long,
  @ColumnInfo(name = "member_id") val memberId: Long,
  val reason: String,
  val status: String = "COMPLETED", // COMPLETED, PENDING
  val note: String = "",
  @ColumnInfo(name = "last_visit_epoch_ms") val lastVisitEpochMs: Long? = null,
  @ColumnInfo(name = "completed_at_epoch_ms") val completedAtEpochMs: Long? = null,
  @ColumnInfo(name = "created_at_epoch_ms") val createdAtEpochMs: Long = System.currentTimeMillis(),
)

@Entity(
  tableName = "renewal_reminders",
  foreignKeys =
    [
      ForeignKey(
        entity = GymOwnerEntity::class,
        parentColumns = ["id"],
        childColumns = ["owner_id"],
        onDelete = ForeignKey.CASCADE,
      ),
      ForeignKey(
        entity = MemberEntity::class,
        parentColumns = ["id"],
        childColumns = ["member_id"],
        onDelete = ForeignKey.CASCADE,
      ),
    ],
  indices =
    [
      Index(value = ["owner_id"]),
      Index(value = ["member_id"]),
      Index(value = ["owner_id", "status"]),
    ],
)
data class RenewalReminderEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  @ColumnInfo(name = "owner_id") val ownerId: Long,
  @ColumnInfo(name = "member_id") val memberId: Long,
  @ColumnInfo(name = "reminder_type") val reminderType: String, // EXPIRING_SOON, EXPIRED, RE_ENGAGEMENT
  val channel: String = "IN_APP", // IN_APP, EMAIL_DRAFT, SMS_DRAFT
  val status: String = "PENDING", // PENDING, REVIEWED_SENT, SNOOZED, RENEWED
  @ColumnInfo(name = "message_draft") val messageDraft: String = "",
  @ColumnInfo(name = "updated_at_epoch_ms") val updatedAtEpochMs: Long = System.currentTimeMillis(),
  @ColumnInfo(name = "created_at_epoch_ms") val createdAtEpochMs: Long = System.currentTimeMillis(),
)
