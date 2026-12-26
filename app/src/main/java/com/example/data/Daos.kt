package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface CommitteeDao {
    @Query("SELECT * FROM committee_members ORDER BY points DESC, name ASC")
    fun observeAllMembers(): Flow<List<CommitteeMemberEntity>>

    @Query("SELECT * FROM committee_members")
    suspend fun getAllMembersOnce(): List<CommitteeMemberEntity>

    @Query("SELECT * FROM committee_members WHERE role = :role")
    suspend fun getMembersByRole(role: String): List<CommitteeMemberEntity>

    @Query("SELECT * FROM committee_members WHERE id = :id LIMIT 1")
    suspend fun getMemberById(id: Long): CommitteeMemberEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMember(member: CommitteeMemberEntity): Long

    @Update
    suspend fun updateMember(member: CommitteeMemberEntity)

    @Query("UPDATE committee_members SET role = 'MEMBER' WHERE role = :role AND id != :excludeId")
    suspend fun demoteOthersWithRole(role: String, excludeId: Long)

    @Query("DELETE FROM committee_members WHERE id = :id")
    suspend fun deleteMemberById(id: Long)

    @Query(
        "UPDATE committee_members SET points = points + :pointsDelta, " +
            "eventsCompleted = eventsCompleted + :completedDelta, " +
            "eventsAttended = eventsAttended + :attendedDelta WHERE id = :memberId"
    )
    suspend fun addMemberContribution(
        memberId: Long,
        pointsDelta: Int,
        completedDelta: Int,
        attendedDelta: Int,
    )
}

@Dao
interface EventDao {
    @Query("SELECT * FROM unit_events ORDER BY createdAt DESC")
    fun observeAllEvents(): Flow<List<UnitEventEntity>>

    @Query("SELECT * FROM unit_events WHERE id = :id LIMIT 1")
    suspend fun getEventById(id: Long): UnitEventEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEvent(event: UnitEventEntity): Long

    @Update
    suspend fun updateEvent(event: UnitEventEntity)

    @Query("DELETE FROM unit_events WHERE id = :id")
    suspend fun deleteEventById(id: Long)
}

@Dao
interface FinanceDao {
    @Query("SELECT * FROM finance_entries ORDER BY createdAt DESC")
    fun observeAllEntries(): Flow<List<FinanceEntryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEntry(entry: FinanceEntryEntity): Long

    @Update
    suspend fun updateEntry(entry: FinanceEntryEntity)

    @Query("DELETE FROM finance_entries WHERE id = :id")
    suspend fun deleteEntryById(id: Long)
}

@Dao
interface MinutesDao {
    @Query("SELECT * FROM minutes_records ORDER BY createdAt DESC")
    fun observeAllMinutes(): Flow<List<MinutesEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMinutes(minutes: MinutesEntity): Long

    @Update
    suspend fun updateMinutes(minutes: MinutesEntity)

    @Query("DELETE FROM minutes_records WHERE id = :id")
    suspend fun deleteMinutesById(id: Long)
}

@Dao
interface LocalUserDao {
    @Query("SELECT * FROM local_users ORDER BY createdAt ASC")
    fun observeAllUsers(): Flow<List<LocalUserEntity>>

    @Query("SELECT * FROM local_users WHERE LOWER(username) = LOWER(:username) LIMIT 1")
    suspend fun getUserByUsername(username: String): LocalUserEntity?

    @Query("SELECT * FROM local_users WHERE id = :id LIMIT 1")
    suspend fun getUserById(id: Long): LocalUserEntity?

    @Query("SELECT COUNT(*) FROM local_users")
    suspend fun getUserCount(): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertUser(user: LocalUserEntity): Long

    @Query(
        "UPDATE local_users SET fullName = :fullName, role = :role, customRoleLabel = :customRoleLabel WHERE id = :id"
    )
    suspend fun updateUserProfile(
        id: Long,
        fullName: String,
        role: String,
        customRoleLabel: String,
    )
}

@Dao
interface SettingsDao {
    @Query("SELECT * FROM unit_settings WHERE id = 1 LIMIT 1")
    fun observeSettings(): Flow<UnitSettingsEntity?>

    @Query("SELECT * FROM unit_settings WHERE id = 1 LIMIT 1")
    suspend fun getSettingsOnce(): UnitSettingsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSettings(settings: UnitSettingsEntity)
}
