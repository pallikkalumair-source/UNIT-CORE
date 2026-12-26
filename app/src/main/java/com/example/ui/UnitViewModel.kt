package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.CommitteeMemberEntity
import com.example.data.CommitteeRole
import com.example.data.EventStatus
import com.example.data.FinanceEntryEntity
import com.example.data.LocalUserEntity
import com.example.data.MinutesEntity
import com.example.data.TransactionType
import com.example.data.UnitEventEntity
import com.example.data.UnitRepository
import com.example.data.UnitSettingsEntity
import com.example.util.MemberPhotoStorage
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class UnitTab {
    BOARD,
    EVENTS,
    TEAM,
    ACCOUNTS,
    MINUTES,
}

data class UnitUiState(
    val members: List<CommitteeMemberEntity> = emptyList(),
    val events: List<UnitEventEntity> = emptyList(),
    val financeEntries: List<FinanceEntryEntity> = emptyList(),
    val minutes: List<MinutesEntity> = emptyList(),
    val settings: UnitSettingsEntity = UnitSettingsEntity(),
    val currentUser: LocalUserEntity? = null,
    val hasRegisteredUsers: Boolean = false,
    val activeCabinetRole: CommitteeRole? = null,
    val activeTab: UnitTab = UnitTab.BOARD,
    val isLoading: Boolean = true,
) {
    val cabinetPresident: CommitteeMemberEntity?
        get() = members.firstOrNull { it.committeeRole == CommitteeRole.PRESIDENT }

    val cabinetSecretary: CommitteeMemberEntity?
        get() = members.firstOrNull { it.committeeRole == CommitteeRole.SECRETARY }

    val cabinetTreasurer: CommitteeMemberEntity?
        get() = members.firstOrNull { it.committeeRole == CommitteeRole.TREASURER }

    val cabinetMembersCount: Int
        get() = listOfNotNull(cabinetPresident, cabinetSecretary, cabinetTreasurer).size

    val upcomingEvents: List<UnitEventEntity>
        get() = events.filter { it.eventStatus == EventStatus.UPCOMING }

    val scheduledEvents: List<UnitEventEntity>
        get() = events.filter { it.eventStatus == EventStatus.SCHEDULED }

    val completedEvents: List<UnitEventEntity>
        get() = events.filter { it.eventStatus == EventStatus.COMPLETED }

    val totalIncome: Double
        get() = financeEntries
            .filter { it.transactionType == TransactionType.INCOME }
            .sumOf { it.amount }

    val totalExpense: Double
        get() = financeEntries
            .filter { it.transactionType == TransactionType.EXPENSE }
            .sumOf { it.amount }

    val netBalance: Double
        get() = totalIncome - totalExpense

    val isCabinetUnlocked: Boolean
        get() = activeCabinetRole != null && activeCabinetRole.isCabinet

    val connectedWhatsAppCount: Int
        get() = members.count { it.hasWhatsApp }

    val membersById: Map<Long, CommitteeMemberEntity>
        get() = members.associateBy { it.id }

    val activeCabinetMemberName: String
        get() = when (activeCabinetRole) {
            CommitteeRole.PRESIDENT -> cabinetPresident?.name ?: CommitteeRole.PRESIDENT.label
            CommitteeRole.SECRETARY -> cabinetSecretary?.name ?: CommitteeRole.SECRETARY.label
            CommitteeRole.TREASURER -> cabinetTreasurer?.name ?: CommitteeRole.TREASURER.label
            else -> ""
        }
}

sealed interface UiMessage {
    data class Toast(val text: String) : UiMessage
}

private data class SessionState(
    val activeCabinetRole: CommitteeRole? = null,
    val cabinetManuallyLocked: Boolean = false,
    val activeTab: UnitTab = UnitTab.BOARD,
)

private data class AuthSnapshot(
    val settings: UnitSettingsEntity,
    val users: List<LocalUserEntity>,
    val session: SessionState,
)

class UnitViewModel(
    private val repository: UnitRepository,
) : ViewModel() {

    private val sessionState = MutableStateFlow(SessionState())

    private val _messages = MutableSharedFlow<UiMessage>(extraBufferCapacity = 8)
    val messages: SharedFlow<UiMessage> = _messages.asSharedFlow()

    private val _lastScheduledDispatch = MutableStateFlow<Pair<UnitEventEntity, List<CommitteeMemberEntity>>?>(null)
    val lastScheduledDispatch: StateFlow<Pair<UnitEventEntity, List<CommitteeMemberEntity>>?> =
        _lastScheduledDispatch

    private val authSnapshot = combine(
        repository.settings,
        repository.localUsers,
        sessionState,
    ) { settings, users, session ->
        AuthSnapshot(settings = settings, users = users, session = session)
    }

    val uiState: StateFlow<UnitUiState> = combine(
        repository.members,
        repository.events,
        repository.financeEntries,
        repository.minutes,
        authSnapshot,
    ) { members, events, finance, minutes, auth ->
        val currentUser = auth.settings.loggedInUserId?.let { uid ->
            auth.users.firstOrNull { it.id == uid }
        }
        val effectiveCabinetRole = if (auth.session.cabinetManuallyLocked) {
            null
        } else {
            auth.session.activeCabinetRole ?: currentUser?.committeeRole?.takeIf { it.isCabinet }
        }
        UnitUiState(
            members = members,
            events = events,
            financeEntries = finance,
            minutes = minutes,
            settings = auth.settings,
            currentUser = currentUser,
            hasRegisteredUsers = auth.users.isNotEmpty(),
            activeCabinetRole = effectiveCabinetRole,
            activeTab = auth.session.activeTab,
            isLoading = false,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = UnitUiState(),
    )

    fun signIn(
        username: String,
        password: String,
        onError: (String) -> Unit,
    ) {
        viewModelScope.launch {
            val result = repository.loginLocalUser(username, password)
            result.onSuccess { user ->
                val cabinetRole = user.committeeRole.takeIf { it.isCabinet }
                sessionState.value = sessionState.value.copy(
                    activeCabinetRole = cabinetRole,
                    activeTab = UnitTab.BOARD,
                )
                emitMessage("Welcome back, ${user.fullName}")
            }.onFailure { err ->
                onError(err.message ?: "Unable to sign in.")
            }
        }
    }

    fun createAccount(
        fullName: String,
        username: String,
        password: String,
        role: CommitteeRole,
        onError: (String) -> Unit,
    ) {
        viewModelScope.launch {
            val result = repository.registerLocalUser(fullName, username, password, role)
            result.onSuccess { user ->
                val cabinetRole = user.committeeRole.takeIf { it.isCabinet }
                sessionState.value = sessionState.value.copy(
                    activeCabinetRole = cabinetRole,
                    activeTab = UnitTab.BOARD,
                )
                emitMessage("Account created • Signed in as ${user.committeeRole.label}")
            }.onFailure { err ->
                onError(err.message ?: "Unable to create account.")
            }
        }
    }

    fun signOut() {
        viewModelScope.launch {
            repository.logoutLocalUser()
            sessionState.value = SessionState()
            emitMessage("Signed out")
        }
    }

    fun updateCurrentUserProfile(
        fullName: String,
        role: CommitteeRole,
        customRoleLabel: String,
    ) {
        val current = uiState.value.currentUser ?: return
        if (fullName.isBlank()) {
            emitMessage("Name cannot be empty.")
            return
        }
        viewModelScope.launch {
            repository.updateLocalUserProfile(
                userId = current.id,
                fullName = fullName,
                role = role,
                customRoleLabel = customRoleLabel,
            )
            sessionState.value = sessionState.value.copy(
                activeCabinetRole = role.takeIf { it.isCabinet },
                cabinetManuallyLocked = !role.isCabinet && sessionState.value.cabinetManuallyLocked,
            )
            emitMessage("Role updated to ${customRoleLabel.trim().ifEmpty { role.label }}")
        }
    }

    fun selectTab(tab: UnitTab) {
        sessionState.value = sessionState.value.copy(activeTab = tab)
    }

    fun lockCabinet() {
        sessionState.value = sessionState.value.copy(
            activeCabinetRole = null,
            cabinetManuallyLocked = true,
        )
        emitMessage("Cabinet access locked (View Only)")
    }

    fun unlockCabinet(
        role: CommitteeRole,
        pin: String,
        isSettingNewPin: Boolean,
        onResult: (Boolean, String?) -> Unit,
    ) {
        if (!role.isCabinet) {
            onResult(false, "Only President, Secretary, or Treasurer can unlock Cabinet Board.")
            return
        }
        val cleanPin = pin.filter { it.isDigit() }
        if (cleanPin.length < 4) {
            onResult(false, "Enter a 4-digit PIN.")
            return
        }
        viewModelScope.launch {
            if (isSettingNewPin) {
                repository.setCabinetPin(cleanPin)
                sessionState.value = sessionState.value.copy(
                    activeCabinetRole = role,
                    cabinetManuallyLocked = false,
                )
                emitMessage("Cabinet PIN set • Unlocked as ${role.label}")
                onResult(true, null)
            } else {
                val ok = repository.verifyCabinetPin(cleanPin)
                if (ok) {
                    sessionState.value = sessionState.value.copy(
                        activeCabinetRole = role,
                        cabinetManuallyLocked = false,
                    )
                    emitMessage("Unlocked as ${role.label}")
                    onResult(true, null)
                } else {
                    onResult(false, "Incorrect Cabinet PIN.")
                }
            }
        }
    }

    fun changeCabinetPin(
        oldPin: String,
        newPin: String,
        onResult: (Boolean, String?) -> Unit,
    ) {
        val cleanNew = newPin.filter { it.isDigit() }
        if (cleanNew.length < 4) {
            onResult(false, "New PIN must be at least 4 digits.")
            return
        }
        viewModelScope.launch {
            val valid = repository.verifyCabinetPin(oldPin.filter { it.isDigit() })
            if (!valid) {
                onResult(false, "Current PIN does not match.")
                return@launch
            }
            repository.setCabinetPin(cleanNew)
            emitMessage("Cabinet PIN updated")
            onResult(true, null)
        }
    }

    fun saveMember(
        existingId: Long?,
        name: String,
        whatsappNumber: String,
        photoPath: String,
        teamName: String,
        role: CommitteeRole,
        customRoleLabel: String = "",
    ) {
        if (name.isBlank()) {
            emitMessage("Member name is required.")
            return
        }
        viewModelScope.launch {
            val previousPhotoPath = if (existingId != null && existingId != 0L) {
                uiState.value.membersById[existingId]?.photoPath ?: ""
            } else {
                ""
            }
            repository.saveMember(
                existingId = existingId,
                name = name,
                whatsappNumber = whatsappNumber,
                photoPath = photoPath,
                teamName = teamName,
                role = role,
                customRoleLabel = customRoleLabel,
            )
            if (previousPhotoPath.isNotBlank() && previousPhotoPath != photoPath) {
                MemberPhotoStorage.deletePhotoIfExists(previousPhotoPath)
            }
            val displayRole = customRoleLabel.trim().ifEmpty { role.label }
            val msg = if (role.isCabinet) {
                "${name.trim()} assigned as $displayRole in Cabinet Board"
            } else if (existingId == null) {
                "${name.trim()} added as $displayRole"
            } else {
                "${name.trim()} updated ($displayRole)"
            }
            emitMessage(msg)
        }
    }

    fun updateMemberRole(
        memberId: Long,
        role: CommitteeRole,
        customRoleLabel: String,
    ) {
        viewModelScope.launch {
            repository.updateMemberRole(memberId, role, customRoleLabel)
            val label = customRoleLabel.trim().ifEmpty { role.label }
            emitMessage("Role updated to $label")
        }
    }

    fun updateMemberPhoto(memberId: Long, photoPath: String) {
        viewModelScope.launch {
            val oldPath = repository.updateMemberPhoto(memberId, photoPath)
            if (oldPath != null) {
                MemberPhotoStorage.deletePhotoIfExists(oldPath)
            }
            emitMessage(if (photoPath.isNotBlank()) "Photo updated" else "Photo removed")
        }
    }

    fun updateMemberWhatsApp(memberId: Long, phoneNumber: String) {
        viewModelScope.launch {
            repository.updateMemberWhatsApp(memberId, phoneNumber)
            emitMessage(
                if (phoneNumber.filter { it.isDigit() }.length >= 10) {
                    "WhatsApp number connected"
                } else {
                    "WhatsApp number updated"
                },
            )
        }
    }

    fun deleteMember(memberId: Long) {
        viewModelScope.launch {
            val oldPhotoPath = repository.deleteMember(memberId)
            if (oldPhotoPath != null) {
                MemberPhotoStorage.deletePhotoIfExists(oldPhotoPath)
            }
            emitMessage("Member removed")
        }
    }

    fun saveEvent(
        existingId: Long?,
        title: String,
        description: String,
        dateText: String,
        timeText: String,
        venue: String,
    ) {
        if (title.isBlank() || dateText.isBlank()) {
            emitMessage("Event title and date are required.")
            return
        }
        viewModelScope.launch {
            repository.saveEvent(existingId, title, description, dateText, timeText, venue)
            emitMessage(if (existingId == null) "Upcoming event added" else "Event updated")
        }
    }

    fun scheduleEvent(
        eventId: Long,
        assignedTeam: String,
        assignedMemberIds: Set<Long>,
        openDispatchSheetAfter: Boolean = true,
    ) {
        viewModelScope.launch {
            val updated = repository.scheduleEvent(eventId, assignedTeam, assignedMemberIds)
            if (updated != null) {
                emitMessage("Moved to Scheduled • Assigned to ${updated.assignedTeam.ifBlank { "Selected Team" }}")
                if (openDispatchSheetAfter) {
                    val assignedMembers = uiState.value.members.filter { it.id in assignedMemberIds }
                    _lastScheduledDispatch.value = updated to assignedMembers
                }
            }
        }
    }

    fun dismissDispatchSheet() {
        _lastScheduledDispatch.value = null
    }

    fun completeEventAndRecordMinutes(
        eventId: Long,
        summaryNotes: String,
        decisions: String,
        attendanceRequired: Boolean,
        presentMemberIds: Set<Long>,
    ) {
        val role = uiState.value.activeCabinetRole ?: CommitteeRole.SECRETARY
        viewModelScope.launch {
            val record = repository.completeEventAndRecordMinutes(
                eventId = eventId,
                summaryNotes = summaryNotes,
                decisions = decisions,
                attendanceRequired = attendanceRequired,
                presentMemberIds = presentMemberIds,
                recordedByRole = role,
            )
            if (record != null) {
                emitMessage("Event completed & saved to Minutes")
            }
        }
    }

    fun deleteEvent(eventId: Long) {
        viewModelScope.launch {
            repository.deleteEvent(eventId)
            emitMessage("Event deleted")
        }
    }

    fun saveFinanceEntry(
        existingId: Long?,
        title: String,
        type: TransactionType,
        category: String,
        amount: Double,
        dateText: String,
        notes: String,
    ): Boolean {
        val role = uiState.value.activeCabinetRole
        if (role == null || !role.isCabinet) {
            emitMessage("Cabinet Board unlock required to manage accounts.")
            return false
        }
        if (title.isBlank() || amount <= 0.0 || dateText.isBlank()) {
            emitMessage("Enter valid title, amount, and date.")
            return false
        }
        val recorderName = uiState.value.activeCabinetMemberName
        viewModelScope.launch {
            repository.saveFinanceEntry(
                existingId = existingId,
                title = title,
                type = type,
                category = category,
                amount = amount,
                dateText = dateText,
                notes = notes,
                recordedByRole = role,
                recordedByName = recorderName,
            )
            emitMessage("${type.label} entry saved by ${role.label}")
        }
        return true
    }

    fun deleteFinanceEntry(entryId: Long) {
        val role = uiState.value.activeCabinetRole
        if (role == null || !role.isCabinet) {
            emitMessage("Only Cabinet Board can delete finance entries.")
            return
        }
        viewModelScope.launch {
            repository.deleteFinanceEntry(entryId)
            emitMessage("Entry deleted")
        }
    }

    fun saveStandaloneMinutes(
        title: String,
        dateText: String,
        venue: String,
        teamSummary: String,
        summaryNotes: String,
        decisions: String,
        attendanceRequired: Boolean,
        presentMemberIds: Set<Long>,
    ) {
        if (title.isBlank() || dateText.isBlank()) {
            emitMessage("Title and date are required.")
            return
        }
        val role = uiState.value.activeCabinetRole ?: CommitteeRole.SECRETARY
        viewModelScope.launch {
            repository.saveStandaloneMinutes(
                title = title,
                dateText = dateText,
                venue = venue,
                teamSummary = teamSummary,
                summaryNotes = summaryNotes,
                decisions = decisions,
                attendanceRequired = attendanceRequired,
                presentMemberIds = presentMemberIds,
                recordedByRole = role,
            )
            emitMessage("Minutes saved")
        }
    }

    fun updateMinutes(updated: MinutesEntity) {
        viewModelScope.launch {
            repository.updateMinutes(updated)
            emitMessage("Minutes updated")
        }
    }

    fun deleteMinutes(minutesId: Long) {
        viewModelScope.launch {
            repository.deleteMinutes(minutesId)
            emitMessage("Minutes deleted")
        }
    }

    fun emitMessage(text: String) {
        _messages.tryEmit(UiMessage.Toast(text))
    }

    companion object {
        fun factory(repository: UnitRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return UnitViewModel(repository) as T
                }
            }
    }
}
