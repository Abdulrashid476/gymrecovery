package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface GymOwnerDao {
  @Query("SELECT * FROM gym_owners WHERE id = :ownerId LIMIT 1")
  fun observeOwnerById(ownerId: Long): Flow<GymOwnerEntity?>

  @Query("SELECT * FROM gym_owners WHERE id = :ownerId LIMIT 1")
  suspend fun getOwnerById(ownerId: Long): GymOwnerEntity?

  @Query("SELECT * FROM gym_owners WHERE email = :email LIMIT 1")
  suspend fun getOwnerByEmail(email: String): GymOwnerEntity?

  @Insert(onConflict = OnConflictStrategy.ABORT)
  suspend fun insertOwner(owner: GymOwnerEntity): Long

  @Update suspend fun updateOwner(owner: GymOwnerEntity)
}

@Dao
interface MemberDao {
  @Query("SELECT * FROM members WHERE owner_id = :ownerId ORDER BY full_name ASC")
  fun observeMembersByOwner(ownerId: Long): Flow<List<MemberEntity>>

  @Query("SELECT * FROM members WHERE owner_id = :ownerId ORDER BY full_name ASC")
  suspend fun getMembersByOwner(ownerId: Long): List<MemberEntity>

  @Query("SELECT * FROM members WHERE owner_id = :ownerId AND id = :memberId LIMIT 1")
  suspend fun getMemberById(ownerId: Long, memberId: Long): MemberEntity?

  @Insert(onConflict = OnConflictStrategy.ABORT)
  suspend fun insertMember(member: MemberEntity): Long

  @Update suspend fun updateMember(member: MemberEntity)

  @Query(
    "UPDATE members SET status = :status, updated_at_epoch_ms = :updatedAt WHERE owner_id = :ownerId AND id = :memberId"
  )
  suspend fun updateMemberStatus(
    ownerId: Long,
    memberId: Long,
    status: String,
    updatedAt: Long = System.currentTimeMillis(),
  )

  @Query(
    "UPDATE members SET end_date_epoch_day = :newEndEpochDay, status = 'ACTIVE', updated_at_epoch_ms = :updatedAt WHERE owner_id = :ownerId AND id = :memberId"
  )
  suspend fun renewMember(
    ownerId: Long,
    memberId: Long,
    newEndEpochDay: Long,
    updatedAt: Long = System.currentTimeMillis(),
  )

  @Query("DELETE FROM members WHERE owner_id = :ownerId AND is_sample_data = 1")
  suspend fun deleteSampleMembersForOwner(ownerId: Long)

  @Query("SELECT COUNT(*) FROM members WHERE owner_id = :ownerId")
  suspend fun countMembersForOwner(ownerId: Long): Int
}

@Dao
interface AttendanceDao {
  @Query("SELECT * FROM attendance WHERE owner_id = :ownerId ORDER BY check_in_epoch_ms DESC")
  fun observeAttendanceByOwner(ownerId: Long): Flow<List<AttendanceEntity>>

  @Query(
    "SELECT * FROM attendance WHERE owner_id = :ownerId AND member_id = :memberId AND check_in_date_epoch_day = :epochDay ORDER BY check_in_epoch_ms DESC LIMIT 1"
  )
  suspend fun findCheckInOnDay(
    ownerId: Long,
    memberId: Long,
    epochDay: Long,
  ): AttendanceEntity?

  @Insert(onConflict = OnConflictStrategy.ABORT)
  suspend fun insertAttendance(attendance: AttendanceEntity): Long

  @Query("SELECT COUNT(*) FROM attendance WHERE owner_id = :ownerId")
  suspend fun countAttendanceForOwner(ownerId: Long): Int
}

@Dao
interface PaymentDao {
  @Query(
    "SELECT * FROM payments WHERE owner_id = :ownerId ORDER BY payment_date_epoch_day DESC, created_at_epoch_ms DESC"
  )
  fun observePaymentsByOwner(ownerId: Long): Flow<List<PaymentEntity>>

  @Query("SELECT * FROM payments WHERE owner_id = :ownerId AND id = :paymentId LIMIT 1")
  suspend fun getPaymentById(ownerId: Long, paymentId: Long): PaymentEntity?

  @Insert(onConflict = OnConflictStrategy.ABORT)
  suspend fun insertPayment(payment: PaymentEntity): Long

  @Update suspend fun updatePayment(payment: PaymentEntity)

  @Query("SELECT COUNT(*) FROM payments WHERE owner_id = :ownerId")
  suspend fun countPaymentsForOwner(ownerId: Long): Int
}

@Dao
interface FollowUpDao {
  @Query("SELECT * FROM follow_ups WHERE owner_id = :ownerId ORDER BY created_at_epoch_ms DESC")
  fun observeFollowUpsByOwner(ownerId: Long): Flow<List<FollowUpEntity>>

  @Insert(onConflict = OnConflictStrategy.ABORT)
  suspend fun insertFollowUp(followUp: FollowUpEntity): Long
}

@Dao
interface RenewalReminderDao {
  @Query(
    "SELECT * FROM renewal_reminders WHERE owner_id = :ownerId ORDER BY updated_at_epoch_ms DESC"
  )
  fun observeRemindersByOwner(ownerId: Long): Flow<List<RenewalReminderEntity>>

  @Query("SELECT * FROM renewal_reminders WHERE owner_id = :ownerId AND member_id = :memberId LIMIT 1")
  suspend fun getReminderForMember(ownerId: Long, memberId: Long): RenewalReminderEntity?

  @Query("SELECT * FROM renewal_reminders WHERE owner_id = :ownerId AND id = :reminderId LIMIT 1")
  suspend fun getReminderById(ownerId: Long, reminderId: Long): RenewalReminderEntity?

  @Insert(onConflict = OnConflictStrategy.ABORT)
  suspend fun insertReminder(reminder: RenewalReminderEntity): Long

  @Update suspend fun updateReminder(reminder: RenewalReminderEntity)
}
