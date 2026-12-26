package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class CommitteeRole(val label: String, val isCabinet: Boolean) {
    PRESIDENT("President", true),
    SECRETARY("Secretary", true),
    TREASURER("Treasurer", true),
    MEMBER("Member", false);

    companion object {
        val cabinetRoles: List<CommitteeRole> = listOf(PRESIDENT, SECRETARY, TREASURER)

        fun fromStorage(raw: String): CommitteeRole =
            entries.firstOrNull { it.name == raw } ?: MEMBER
    }
}

enum class EventStatus(val label: String) {
    UPCOMING("Upcoming"),
    SCHEDULED("Scheduled"),
    COMPLETED("Completed");

    companion object {
        fun fromStorage(raw: String): EventStatus =
            entries.firstOrNull { it.name == raw } ?: UPCOMING
    }
}

enum class TransactionType(val label: String) {
    INCOME("Income"),
    EXPENSE("Expense");

    companion object {
        fun fromStorage(raw: String): TransactionType =
            entries.firstOrNull { it.name == raw } ?: INCOME
    }
}

@Entity(tableName = "committee_members")
data class CommitteeMemberEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val whatsappNumber: String = "",
    val photoPath: String = "",
    val teamName: String = "General",
    val role: String = CommitteeRole.MEMBER.name,
    val customRoleLabel: String = "",
    val points: Int = 0,
    val eventsAttended: Int = 0,
    val eventsCompleted: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
) {
    val committeeRole: CommitteeRole
        get() = CommitteeRole.fromStorage(role)

    val displayRoleLabel: String
        get() = customRoleLabel.trim().ifEmpty { committeeRole.label }

    val hasWhatsApp: Boolean
        get() = whatsappNumber.filter { it.isDigit() }.length >= 10
}

@Entity(tableName = "unit_events")
data class UnitEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val description: String = "",
    val dateText: String,
    val timeText: String = "",
    val venue: String = "",
    val assignedTeam: String = "",
    val assignedMemberIdsCsv: String = "",
    val status: String = EventStatus.UPCOMING.name,
    val createdAt: Long = System.currentTimeMillis(),
    val scheduledAt: Long? = null,
    val completedAt: Long? = null,
) {
    val eventStatus: EventStatus
        get() = EventStatus.fromStorage(status)

    val assignedMemberIds: Set<Long>
        get() = assignedMemberIdsCsv
            .split(",")
            .mapNotNull { it.trim().toLongOrNull() }
            .toSet()
}

@Entity(tableName = "finance_entries")
data class FinanceEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val type: String = TransactionType.INCOME.name,
    val category: String = "General",
    val amount: Double,
    val dateText: String,
    val notes: String = "",
    val recordedByRole: String = CommitteeRole.TREASURER.name,
    val recordedByName: String = "",
    val createdAt: Long = System.currentTimeMillis(),
) {
    val transactionType: TransactionType
        get() = TransactionType.fromStorage(type)

    val recorderRole: CommitteeRole
        get() = CommitteeRole.fromStorage(recordedByRole)
}

@Entity(tableName = "minutes_records")
data class MinutesEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val eventId: Long? = null,
    val title: String,
    val dateText: String,
    val venue: String = "",
    val teamSummary: String = "",
    val summaryNotes: String = "",
    val decisions: String = "",
    val attendanceRequired: Boolean = true,
    val presentMemberIdsCsv: String = "",
    val recordedByRole: String = CommitteeRole.SECRETARY.name,
    val createdAt: Long = System.currentTimeMillis(),
) {
    val presentMemberIds: Set<Long>
        get() = presentMemberIdsCsv
            .split(",")
            .mapNotNull { it.trim().toLongOrNull() }
            .toSet()

    val recorderRole: CommitteeRole
        get() = CommitteeRole.fromStorage(recordedByRole)
}

@Entity(tableName = "local_users")
data class LocalUserEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val fullName: String,
    val username: String,
    val role: String = CommitteeRole.MEMBER.name,
    val customRoleLabel: String = "",
    val passwordSalt: String,
    val passwordHash: String,
    val createdAt: Long = System.currentTimeMillis(),
) {
    val committeeRole: CommitteeRole
        get() = CommitteeRole.fromStorage(role)

    val displayRoleLabel: String
        get() = customRoleLabel.trim().ifEmpty { committeeRole.label }
}

@Entity(tableName = "unit_settings")
data class UnitSettingsEntity(
    @PrimaryKey val id: Int = 1,
    val cabinetPinHash: String = "",
    val pinConfigured: Boolean = false,
    val defaultCountryCode: String = "91",
    val loggedInUserId: Long? = null,
)

val COMMITTEE_ROLE_PRESETS = listOf(
    "Q&D",
    "WEFI",
    "G&D",
    "SMART CORE",
    "LET'S SMILE",
    "PR",
    "HEALTH AND FITNESS",
)

val PRESET_TEAMS = listOf(
    "Executive",
    "Events & Stage",
    "Media & IT",
    "Welfare Wing",
    "Youth & Sports",
    "Finance Support",
    "General",
)

val INCOME_CATEGORIES = listOf(
    "Membership Fee",
    "Donation",
    "Event Fund",
    "Sponsorship",
    "Other Income",
)

val EXPENSE_CATEGORIES = listOf(
    "Event Expense",
    "Refreshments",
    "Printing & Media",
    "Venue & Sound",
    "Welfare Aid",
    "Transport",
    "Other Expense",
)
