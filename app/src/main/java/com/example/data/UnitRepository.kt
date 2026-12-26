package com.example.data

import androidx.room.withTransaction
import java.security.MessageDigest
import java.security.SecureRandom
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

class UnitRepository(private val db: UnitDatabase) {
    private val committeeDao = db.committeeDao()
    private val eventDao = db.eventDao()
    private val financeDao = db.financeDao()
    private val minutesDao = db.minutesDao()
    private val settingsDao = db.settingsDao()
    private val localUserDao = db.localUserDao()

    val members: Flow<List<CommitteeMemberEntity>> = committeeDao.observeAllMembers()
    val events: Flow<List<UnitEventEntity>> = eventDao.observeAllEvents()
    val financeEntries: Flow<List<FinanceEntryEntity>> = financeDao.observeAllEntries()
    val minutes: Flow<List<MinutesEntity>> = minutesDao.observeAllMinutes()
    val settings: Flow<UnitSettingsEntity> = settingsDao.observeSettings().map {
        it ?: UnitSettingsEntity()
    }
    val localUsers: Flow<List<LocalUserEntity>> = localUserDao.observeAllUsers()
    val currentUser: Flow<LocalUserEntity?> = combine(settings, localUsers) { setting, users ->
        val uid = setting.loggedInUserId ?: return@combine null
        users.firstOrNull { it.id == uid }
    }

    /**
     * Saves or updates a committee member.
     * Strictly enforces single-seat Cabinet Board rule:
     * only one PRESIDENT, one SECRETARY, and one TREASURER may hold those roles.
     */
    suspend fun saveMember(
        existingId: Long?,
        name: String,
        whatsappNumber: String,
        photoPath: String,
        teamName: String,
        role: CommitteeRole,
        customRoleLabel: String = "",
    ): Long = db.withTransaction {
        val cleanName = name.trim()
        val cleanPhone = whatsappNumber.trim()
        val cleanPhoto = photoPath.trim()
        val cleanTeam = teamName.trim().ifEmpty { "General" }
        val cleanCustomRole = customRoleLabel.trim()

        val targetId = if (existingId == null || existingId == 0L) {
            committeeDao.insertMember(
                CommitteeMemberEntity(
                    name = cleanName,
                    whatsappNumber = cleanPhone,
                    photoPath = cleanPhoto,
                    teamName = cleanTeam,
                    role = role.name,
                    customRoleLabel = cleanCustomRole,
                ),
            )
        } else {
            val current = committeeDao.getMemberById(existingId)
            val updated = (current ?: CommitteeMemberEntity(id = existingId, name = cleanName)).copy(
                name = cleanName,
                whatsappNumber = cleanPhone,
                photoPath = cleanPhoto,
                teamName = cleanTeam,
                role = role.name,
                customRoleLabel = cleanCustomRole,
            )
            committeeDao.updateMember(updated)
            existingId
        }

        if (role.isCabinet) {
            committeeDao.demoteOthersWithRole(role.name, excludeId = targetId)
        }
        targetId
    }

    suspend fun updateMemberRole(
        memberId: Long,
        role: CommitteeRole,
        customRoleLabel: String,
    ) = db.withTransaction {
        val existing = committeeDao.getMemberById(memberId) ?: return@withTransaction
        committeeDao.updateMember(
            existing.copy(
                role = role.name,
                customRoleLabel = customRoleLabel.trim(),
            ),
        )
        if (role.isCabinet) {
            committeeDao.demoteOthersWithRole(role.name, excludeId = memberId)
        }
    }

    suspend fun updateMemberPhoto(memberId: Long, photoPath: String): String? {
        val existing = committeeDao.getMemberById(memberId) ?: return null
        val oldPath = existing.photoPath
        committeeDao.updateMember(existing.copy(photoPath = photoPath.trim()))
        return oldPath.takeIf { it.isNotBlank() && it != photoPath.trim() }
    }

    suspend fun updateMemberWhatsApp(memberId: Long, phoneNumber: String) {
        val existing = committeeDao.getMemberById(memberId) ?: return
        committeeDao.updateMember(existing.copy(whatsappNumber = phoneNumber.trim()))
    }

    suspend fun deleteMember(memberId: Long): String? {
        val existing = committeeDao.getMemberById(memberId)
        committeeDao.deleteMemberById(memberId)
        return existing?.photoPath?.takeIf { it.isNotBlank() }
    }

    suspend fun saveEvent(
        existingId: Long?,
        title: String,
        description: String,
        dateText: String,
        timeText: String,
        venue: String,
    ): Long {
        val cleanTitle = title.trim()
        val cleanDate = dateText.trim()
        return if (existingId == null || existingId == 0L) {
            eventDao.insertEvent(
                UnitEventEntity(
                    title = cleanTitle,
                    description = description.trim(),
                    dateText = cleanDate,
                    timeText = timeText.trim(),
                    venue = venue.trim(),
                    status = EventStatus.UPCOMING.name,
                ),
            )
        } else {
            val current = eventDao.getEventById(existingId) ?: return existingId
            eventDao.updateEvent(
                current.copy(
                    title = cleanTitle,
                    description = description.trim(),
                    dateText = cleanDate,
                    timeText = timeText.trim(),
                    venue = venue.trim(),
                ),
            )
            existingId
        }
    }

    /**
     * Moves an Upcoming event to Scheduled and assigns a team + selected committee members.
     */
    suspend fun scheduleEvent(
        eventId: Long,
        assignedTeam: String,
        assignedMemberIds: Set<Long>,
    ): UnitEventEntity? {
        val current = eventDao.getEventById(eventId) ?: return null
        val updated = current.copy(
            assignedTeam = assignedTeam.trim(),
            assignedMemberIdsCsv = assignedMemberIds.sorted().joinToString(","),
            status = EventStatus.SCHEDULED.name,
            scheduledAt = System.currentTimeMillis(),
        )
        eventDao.updateEvent(updated)
        return updated
    }

    /**
     * Completes a Scheduled event, automatically creates a Minutes record,
     * optionally records attendance, and awards leaderboard points.
     */
    suspend fun completeEventAndRecordMinutes(
        eventId: Long,
        summaryNotes: String,
        decisions: String,
        attendanceRequired: Boolean,
        presentMemberIds: Set<Long>,
        recordedByRole: CommitteeRole,
    ): MinutesEntity? = db.withTransaction {
        val event = eventDao.getEventById(eventId) ?: return@withTransaction null
        val now = System.currentTimeMillis()
        eventDao.updateEvent(
            event.copy(
                status = EventStatus.COMPLETED.name,
                completedAt = now,
            ),
        )

        val assignedIds = event.assignedMemberIds
        val effectivePresentIds = if (attendanceRequired) presentMemberIds else emptySet()

        // Award leaderboard points for completed events and attendance
        assignedIds.forEach { memberId ->
            committeeDao.addMemberContribution(
                memberId = memberId,
                pointsDelta = 15,
                completedDelta = 1,
                attendedDelta = 0,
            )
        }
        effectivePresentIds.forEach { memberId ->
            committeeDao.addMemberContribution(
                memberId = memberId,
                pointsDelta = 10,
                completedDelta = 0,
                attendedDelta = 1,
            )
        }

        val minutes = MinutesEntity(
            eventId = event.id,
            title = event.title,
            dateText = event.dateText,
            venue = event.venue,
            teamSummary = event.assignedTeam,
            summaryNotes = summaryNotes.trim(),
            decisions = decisions.trim(),
            attendanceRequired = attendanceRequired,
            presentMemberIdsCsv = effectivePresentIds.sorted().joinToString(","),
            recordedByRole = recordedByRole.name,
            createdAt = now,
        )
        val minutesId = minutesDao.insertMinutes(minutes)
        minutes.copy(id = minutesId)
    }

    suspend fun deleteEvent(eventId: Long) {
        eventDao.deleteEventById(eventId)
    }

    suspend fun saveFinanceEntry(
        existingId: Long?,
        title: String,
        type: TransactionType,
        category: String,
        amount: Double,
        dateText: String,
        notes: String,
        recordedByRole: CommitteeRole,
        recordedByName: String,
    ) {
        val entry = FinanceEntryEntity(
            id = existingId ?: 0L,
            title = title.trim(),
            type = type.name,
            category = category.trim().ifEmpty { "General" },
            amount = amount,
            dateText = dateText.trim(),
            notes = notes.trim(),
            recordedByRole = recordedByRole.name,
            recordedByName = recordedByName.trim(),
        )
        if (existingId == null || existingId == 0L) {
            financeDao.insertEntry(entry)
        } else {
            financeDao.updateEntry(entry)
        }
    }

    suspend fun deleteFinanceEntry(entryId: Long) {
        financeDao.deleteEntryById(entryId)
    }

    suspend fun saveStandaloneMinutes(
        title: String,
        dateText: String,
        venue: String,
        teamSummary: String,
        summaryNotes: String,
        decisions: String,
        attendanceRequired: Boolean,
        presentMemberIds: Set<Long>,
        recordedByRole: CommitteeRole,
    ) = db.withTransaction {
        val effectivePresent = if (attendanceRequired) presentMemberIds else emptySet()
        effectivePresent.forEach { memberId ->
            committeeDao.addMemberContribution(
                memberId = memberId,
                pointsDelta = 10,
                completedDelta = 0,
                attendedDelta = 1,
            )
        }
        minutesDao.insertMinutes(
            MinutesEntity(
                eventId = null,
                title = title.trim(),
                dateText = dateText.trim(),
                venue = venue.trim(),
                teamSummary = teamSummary.trim(),
                summaryNotes = summaryNotes.trim(),
                decisions = decisions.trim(),
                attendanceRequired = attendanceRequired,
                presentMemberIdsCsv = effectivePresent.sorted().joinToString(","),
                recordedByRole = recordedByRole.name,
            ),
        )
    }

    suspend fun updateMinutes(updated: MinutesEntity) {
        minutesDao.updateMinutes(
            updated.copy(
                presentMemberIdsCsv = if (updated.attendanceRequired) {
                    updated.presentMemberIds.sorted().joinToString(",")
                } else {
                    ""
                },
            ),
        )
    }

    suspend fun deleteMinutes(minutesId: Long) {
        minutesDao.deleteMinutesById(minutesId)
    }

    suspend fun setCabinetPin(newPin: String) {
        val existing = settingsDao.getSettingsOnce() ?: UnitSettingsEntity()
        settingsDao.upsertSettings(
            existing.copy(
                cabinetPinHash = hashPin(newPin),
                pinConfigured = true,
            ),
        )
    }

    suspend fun verifyCabinetPin(candidatePin: String): Boolean {
        val existing = settingsDao.getSettingsOnce() ?: return false
        if (!existing.pinConfigured) return false
        return existing.cabinetPinHash == hashPin(candidatePin)
    }

    suspend fun registerLocalUser(
        fullName: String,
        username: String,
        password: String,
        role: CommitteeRole,
    ): Result<LocalUserEntity> = db.withTransaction {
        val cleanName = fullName.trim()
        val cleanUser = username.trim().lowercase()
        if (cleanName.isBlank()) {
            return@withTransaction Result.failure(IllegalArgumentException("Enter your full name."))
        }
        if (cleanUser.length < 3) {
            return@withTransaction Result.failure(IllegalArgumentException("Username or phone must be at least 3 characters."))
        }
        if (password.length < 4) {
            return@withTransaction Result.failure(IllegalArgumentException("Password must be at least 4 characters."))
        }
        if (localUserDao.getUserByUsername(cleanUser) != null) {
            return@withTransaction Result.failure(IllegalArgumentException("An account with this username or phone already exists."))
        }

        val salt = generateSaltHex()
        val hash = hashPasswordWithSalt(password, salt)
        val user = LocalUserEntity(
            fullName = cleanName,
            username = cleanUser,
            role = role.name,
            passwordSalt = salt,
            passwordHash = hash,
        )
        val id = localUserDao.insertUser(user)
        val savedUser = user.copy(id = id)

        val currentSettings = settingsDao.getSettingsOnce() ?: UnitSettingsEntity()
        settingsDao.upsertSettings(currentSettings.copy(loggedInUserId = id))
        Result.success(savedUser)
    }

    suspend fun loginLocalUser(
        username: String,
        password: String,
    ): Result<LocalUserEntity> {
        val cleanUser = username.trim().lowercase()
        if (cleanUser.isBlank() || password.isBlank()) {
            return Result.failure(IllegalArgumentException("Enter both username/phone and password."))
        }
        val existing = localUserDao.getUserByUsername(cleanUser)
            ?: return Result.failure(IllegalArgumentException("Account not found. Please create an account first."))
        val candidateHash = hashPasswordWithSalt(password, existing.passwordSalt)
        if (candidateHash != existing.passwordHash) {
            return Result.failure(IllegalArgumentException("Incorrect password."))
        }
        val currentSettings = settingsDao.getSettingsOnce() ?: UnitSettingsEntity()
        settingsDao.upsertSettings(currentSettings.copy(loggedInUserId = existing.id))
        return Result.success(existing)
    }

    suspend fun logoutLocalUser() {
        val currentSettings = settingsDao.getSettingsOnce() ?: UnitSettingsEntity()
        settingsDao.upsertSettings(currentSettings.copy(loggedInUserId = null))
    }

    suspend fun updateLocalUserProfile(
        userId: Long,
        fullName: String,
        role: CommitteeRole,
        customRoleLabel: String,
    ) {
        localUserDao.updateUserProfile(
            id = userId,
            fullName = fullName.trim(),
            role = role.name,
            customRoleLabel = customRoleLabel.trim(),
        )
    }

    private fun generateSaltHex(): String {
        val bytes = ByteArray(16)
        SecureRandom().nextBytes(bytes)
        return bytes.joinToString("") { "%02x".format(it) }
    }

    private fun hashPasswordWithSalt(password: String, salt: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val bytes = digest.digest("$salt:$password".toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }

    private fun hashPin(pin: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val bytes = digest.digest("paruthikode_unit_salt:$pin".toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }
}
