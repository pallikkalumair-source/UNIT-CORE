package com.example.util

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import com.example.data.CommitteeMemberEntity
import com.example.data.FinanceEntryEntity
import com.example.data.MinutesEntity
import com.example.data.TransactionType
import com.example.data.UnitEventEntity
import java.net.URLEncoder
import java.text.NumberFormat
import java.util.Locale

object WhatsAppHelper {

    fun formatCurrency(amount: Double): String {
        val format = NumberFormat.getCurrencyInstance(Locale("en", "IN"))
        format.maximumFractionDigits = if (amount % 1.0 == 0.0) 0 else 2
        return format.format(amount)
    }

    fun normalizePhoneForWhatsApp(raw: String, defaultCountryCode: String = "91"): String {
        val digits = raw.filter { it.isDigit() }
        if (digits.isEmpty()) return ""
        return when {
            digits.length == 10 -> "$defaultCountryCode$digits"
            digits.startsWith("0") && digits.length == 11 -> "$defaultCountryCode${digits.drop(1)}"
            else -> digits
        }
    }

    fun buildEventAssignmentMessage(
        event: UnitEventEntity,
        assignedTeam: String,
        assignedMembers: List<CommitteeMemberEntity>,
    ): String = buildString {
        appendLine("*PARUTHIKODE UNIT — Event Scheduled*")
        appendLine()
        appendLine("Event: ${event.title}")
        if (event.dateText.isNotBlank()) {
            val timePart = if (event.timeText.isNotBlank()) " • ${event.timeText}" else ""
            appendLine("Date: ${event.dateText}$timePart")
        }
        if (event.venue.isNotBlank()) appendLine("Venue: ${event.venue}")
        if (assignedTeam.isNotBlank()) appendLine("Assigned Team: $assignedTeam")
        if (assignedMembers.isNotEmpty()) {
            appendLine("Members: ${assignedMembers.joinToString(", ") { it.name }}")
        }
        if (event.description.isNotBlank()) {
            appendLine()
            appendLine("Details: ${event.description}")
        }
        appendLine()
        append("Please coordinate and confirm your participation.")
    }

    fun buildFinanceSummaryMessage(
        totalIncome: Double,
        totalExpense: Double,
        balance: Double,
        entries: List<FinanceEntryEntity>,
    ): String = buildString {
        appendLine("*PARUTHIKODE UNIT — Accounts Summary*")
        appendLine()
        appendLine("Total Income: ${formatCurrency(totalIncome)}")
        appendLine("Total Expense: ${formatCurrency(totalExpense)}")
        appendLine("Net Balance: ${formatCurrency(balance)}")
        if (entries.isNotEmpty()) {
            appendLine()
            appendLine("Recent Entries:")
            entries.take(5).forEach { entry ->
                val sign = if (entry.transactionType == TransactionType.INCOME) "+" else "-"
                appendLine("• ${entry.title}: $sign${formatCurrency(entry.amount)} (${entry.dateText})")
            }
        }
    }

    fun buildMinutesShareMessage(
        minutes: MinutesEntity,
        membersById: Map<Long, CommitteeMemberEntity>,
    ): String = buildString {
        appendLine("*PARUTHIKODE UNIT — Meeting Minutes*")
        appendLine()
        appendLine("Event: ${minutes.title}")
        if (minutes.dateText.isNotBlank()) appendLine("Date: ${minutes.dateText}")
        if (minutes.venue.isNotBlank()) appendLine("Venue: ${minutes.venue}")
        if (minutes.teamSummary.isNotBlank()) appendLine("Team: ${minutes.teamSummary}")
        if (minutes.summaryNotes.isNotBlank()) {
            appendLine()
            appendLine("Summary:")
            appendLine(minutes.summaryNotes)
        }
        if (minutes.decisions.isNotBlank()) {
            appendLine()
            appendLine("Decisions:")
            appendLine(minutes.decisions)
        }
        appendLine()
        if (minutes.attendanceRequired) {
            val presentNames = minutes.presentMemberIds
                .mapNotNull { membersById[it]?.name }
            appendLine("Attendance (${presentNames.size}): ${if (presentNames.isEmpty()) "None marked" else presentNames.joinToString(", ")}")
        } else {
            appendLine("Attendance: Not applicable for this event")
        }
    }

    /**
     * Opens a direct WhatsApp chat using https://wa.me/<digits> with optional pre-filled text.
     * Returns true if an activity was successfully started.
     */
    fun openWhatsAppChat(
        context: Context,
        phoneNumber: String,
        message: String? = null,
    ): Boolean {
        val normalized = normalizePhoneForWhatsApp(phoneNumber)
        if (normalized.isEmpty()) return false
        val encodedText = message?.takeIf { it.isNotBlank() }?.let {
            "?text=" + URLEncoder.encode(it, Charsets.UTF_8.name())
        } ?: ""
        val uri = Uri.parse("https://wa.me/$normalized$encodedText")
        val intent = Intent(Intent.ACTION_VIEW, uri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            context.startActivity(intent)
            true
        } catch (_: ActivityNotFoundException) {
            false
        }
    }

    /**
     * Shares text targeting WhatsApp first if installed, falling back to the system share sheet.
     */
    fun shareMessage(context: Context, message: String, chooserTitle: String = "Share via WhatsApp") {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, message)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val chooser = Intent.createChooser(sendIntent, chooserTitle).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(chooser)
        } catch (_: ActivityNotFoundException) {
            // Silently handled by UI messaging if needed
        }
    }
}
