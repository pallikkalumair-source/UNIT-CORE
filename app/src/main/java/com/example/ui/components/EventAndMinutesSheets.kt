package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.CommitteeMemberEntity
import com.example.data.EXPENSE_CATEGORIES
import com.example.data.FinanceEntryEntity
import com.example.data.INCOME_CATEGORIES
import com.example.data.MinutesEntity
import com.example.data.PRESET_TEAMS
import com.example.data.TransactionType
import com.example.data.UnitEventEntity
import com.example.ui.theme.UnitTheme
import com.example.util.WhatsAppHelper
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private fun todayFormatted(): String =
    SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date())

@Composable
fun AddEditEventDialog(
    existingEvent: UnitEventEntity?,
    onSave: (title: String, description: String, date: String, time: String, venue: String) -> Unit,
    onDelete: (() -> Unit)? = null,
    onDismiss: () -> Unit,
) {
    var title by remember(existingEvent) { mutableStateOf(existingEvent?.title ?: "") }
    var description by remember(existingEvent) { mutableStateOf(existingEvent?.description ?: "") }
    var dateText by remember(existingEvent) { mutableStateOf(existingEvent?.dateText ?: todayFormatted()) }
    var timeText by remember(existingEvent) { mutableStateOf(existingEvent?.timeText ?: "") }
    var venue by remember(existingEvent) { mutableStateOf(existingEvent?.venue ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (existingEvent == null) "New Upcoming Event" else "Edit Event",
                style = MaterialTheme.typography.titleLarge,
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Event Title *") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("event_title_input"),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = dateText,
                        onValueChange = { dateText = it },
                        label = { Text("Date *") },
                        leadingIcon = { Icon(Icons.Rounded.CalendarMonth, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("event_date_input"),
                    )
                    OutlinedTextField(
                        value = timeText,
                        onValueChange = { timeText = it },
                        label = { Text("Time") },
                        placeholder = { Text("6:30 PM") },
                        leadingIcon = { Icon(Icons.Rounded.Schedule, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier.weight(0.9f),
                    )
                }
                OutlinedTextField(
                    value = venue,
                    onValueChange = { venue = it },
                    label = { Text("Venue") },
                    leadingIcon = { Icon(Icons.Rounded.LocationOn, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Details / Notes") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (onDelete != null && existingEvent != null) {
                    TextButton(
                        onClick = onDelete,
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    ) {
                        Text("Delete Event")
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(title, description, dateText, timeText, venue) },
                enabled = title.isNotBlank() && dateText.isNotBlank(),
                modifier = Modifier.testTag("save_event_button"),
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScheduleEventSheet(
    event: UnitEventEntity,
    allMembers: List<CommitteeMemberEntity>,
    onSchedule: (assignedTeam: String, assignedMemberIds: Set<Long>) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val availableTeams = remember(allMembers) {
        (PRESET_TEAMS + allMembers.map { it.teamName }.filter { it.isNotBlank() }).distinct()
    }
    var selectedTeam by remember {
        mutableStateOf(event.assignedTeam.ifBlank { availableTeams.firstOrNull() ?: "General" })
    }
    var selectedMemberIds by remember(event) {
        mutableStateOf(event.assignedMemberIds)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "Schedule & Assign Team",
                style = MaterialTheme.typography.headlineSmall,
            )
            Text(
                text = "Moving \"${event.title}\" to Scheduled Events. Assign a team and send WhatsApp notification.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Text(
                text = "1. Assign Team",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                availableTeams.forEach { team ->
                    FilterChip(
                        selected = selectedTeam == team,
                        onClick = {
                            selectedTeam = team
                            val teamMembers = allMembers.filter { it.teamName.equals(team, ignoreCase = true) }
                            if (teamMembers.isNotEmpty()) {
                                selectedMemberIds = teamMembers.map { it.id }.toSet()
                            }
                        },
                        label = { Text(team) },
                    )
                }
            }
            OutlinedTextField(
                value = selectedTeam,
                onValueChange = { selectedTeam = it },
                label = { Text("Team Label") },
                leadingIcon = { Icon(Icons.Rounded.Group, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            Text(
                text = "2. Select Members to Notify via WhatsApp (${selectedMemberIds.size})",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
            )
            if (allMembers.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                ) {
                    Text(
                        text = "No committee members added yet. You can still schedule this event and share the message via WhatsApp group.",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(12.dp),
                    )
                }
            } else {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    TextButton(onClick = { selectedMemberIds = allMembers.map { it.id }.toSet() }) {
                        Text("Select All")
                    }
                    TextButton(onClick = { selectedMemberIds = emptySet() }) {
                        Text("Clear")
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    allMembers.forEach { member ->
                        val isSelected = member.id in selectedMemberIds
                        Surface(
                            onClick = {
                                selectedMemberIds = if (isSelected) {
                                    selectedMemberIds - member.id
                                } else {
                                    selectedMemberIds + member.id
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerLow
                            },
                            border = BorderStroke(
                                1.dp,
                                if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                            ),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                MemberAvatar(
                                    name = member.name,
                                    photoPath = member.photoPath,
                                    isCabinet = member.committeeRole.isCabinet,
                                    size = 36.dp,
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = member.name,
                                        style = MaterialTheme.typography.titleSmall,
                                    )
                                    Text(
                                        text = "${member.committeeRole.label} • ${member.teamName}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                WhatsAppBadge(connected = member.hasWhatsApp)
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            Button(
                onClick = { onSchedule(selectedTeam, selectedMemberIds) },
                enabled = selectedTeam.isNotBlank(),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("confirm_schedule_button"),
            ) {
                Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Schedule & Send Message")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WhatsAppDispatchSheet(
    event: UnitEventEntity,
    assignedMembers: List<CommitteeMemberEntity>,
    onToast: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val message = remember(event, assignedMembers) {
        WhatsAppHelper.buildEventAssignmentMessage(event, event.assignedTeam, assignedMembers)
    }
    val ext = UnitTheme.extended

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "Send WhatsApp Assignment",
                style = MaterialTheme.typography.headlineSmall,
            )
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(14.dp),
                )
            }
            Button(
                onClick = { WhatsAppHelper.shareMessage(context, message, "Send Event Assignment") },
                colors = ButtonDefaults.buttonColors(containerColor = ext.whatsapp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("broadcast_whatsapp_button"),
            ) {
                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Share to WhatsApp Group / Contacts")
            }

            if (assignedMembers.isNotEmpty()) {
                HorizontalDivider()
                Text(
                    text = "Direct Message to Assigned Members",
                    style = MaterialTheme.typography.titleSmall,
                )
                assignedMembers.forEach { member ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(member.name, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = if (member.hasWhatsApp) member.whatsappNumber else "No WhatsApp connected",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            if (member.hasWhatsApp) {
                                OutlinedButton(
                                    onClick = {
                                        val ok = WhatsAppHelper.openWhatsAppChat(
                                            context = context,
                                            phoneNumber = member.whatsappNumber,
                                            message = message,
                                        )
                                        if (!ok) {
                                            onToast("WhatsApp not found — use Share button above.")
                                        }
                                    },
                                ) {
                                    Text("Send WA")
                                }
                            }
                        }
                    }
                }
            }
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.align(Alignment.End),
            ) {
                Text("Done")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CompleteEventMinutesSheet(
    event: UnitEventEntity,
    allMembers: List<CommitteeMemberEntity>,
    onComplete: (
        summaryNotes: String,
        decisions: String,
        attendanceRequired: Boolean,
        presentMemberIds: Set<Long>,
    ) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var summaryNotes by remember { mutableStateOf("") }
    var decisions by remember { mutableStateOf("") }
    var attendanceRequired by remember { mutableStateOf(true) }
    var presentIds by remember(event) { mutableStateOf(event.assignedMemberIds) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "Complete Event & Record Minutes",
                style = MaterialTheme.typography.headlineSmall,
            )
            Text(
                text = "${event.title} • ${event.dateText}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Medium,
            )
            OutlinedTextField(
                value = summaryNotes,
                onValueChange = { summaryNotes = it },
                label = { Text("Event Summary / Minutes Notes") },
                minLines = 3,
                maxLines = 5,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("minutes_summary_input"),
            )
            OutlinedTextField(
                value = decisions,
                onValueChange = { decisions = it },
                label = { Text("Key Decisions / Follow-ups") },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier.fillMaxWidth(),
            )
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Attendance Applicable?",
                            style = MaterialTheme.typography.titleSmall,
                        )
                        Text(
                            text = if (attendanceRequired) {
                                "Mark present members below"
                            } else {
                                "Saved without attendance"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = attendanceRequired,
                        onCheckedChange = { attendanceRequired = it },
                        modifier = Modifier.testTag("attendance_required_switch"),
                    )
                }
            }
            if (attendanceRequired && allMembers.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Present (${presentIds.size}/${allMembers.size})",
                        style = MaterialTheme.typography.titleSmall,
                    )
                    Row {
                        TextButton(onClick = { presentIds = allMembers.map { it.id }.toSet() }) {
                            Text("All")
                        }
                        TextButton(onClick = { presentIds = emptySet() }) {
                            Text("None")
                        }
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    allMembers.forEach { member ->
                        val present = member.id in presentIds
                        Surface(
                            onClick = {
                                presentIds = if (present) presentIds - member.id else presentIds + member.id
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = if (present) {
                                UnitTheme.extended.incomeContainer
                            } else {
                                MaterialTheme.colorScheme.surface
                            },
                            border = BorderStroke(
                                1.dp,
                                if (present) UnitTheme.extended.income else MaterialTheme.colorScheme.outlineVariant,
                            ),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(member.name, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        member.committeeRole.label,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Text(
                                    text = if (present) "Present" else "Absent",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (present) UnitTheme.extended.income else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Button(
                onClick = {
                    onComplete(
                        summaryNotes,
                        decisions,
                        attendanceRequired,
                        if (attendanceRequired) presentIds else emptySet(),
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("confirm_complete_event_button"),
            ) {
                Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Complete & Save to Minutes")
            }
        }
    }
}

@Composable
fun AddEditFinanceDialog(
    existingEntry: FinanceEntryEntity?,
    initialType: TransactionType = TransactionType.INCOME,
    onSave: (
        title: String,
        type: TransactionType,
        category: String,
        amount: Double,
        dateText: String,
        notes: String,
    ) -> Boolean,
    onDelete: (() -> Unit)? = null,
    onDismiss: () -> Unit,
) {
    var type by remember(existingEntry, initialType) {
        mutableStateOf(existingEntry?.transactionType ?: initialType)
    }
    var title by remember(existingEntry) {
        mutableStateOf(existingEntry?.title ?: "")
    }
    var amountText by remember(existingEntry) {
        mutableStateOf(
            existingEntry?.amount?.let {
                if (it % 1.0 == 0.0) it.toLong().toString() else it.toString()
            } ?: "",
        )
    }
    var category by remember(existingEntry, type) {
        val defaults = if (type == TransactionType.INCOME) INCOME_CATEGORIES else EXPENSE_CATEGORIES
        mutableStateOf(existingEntry?.category ?: defaults.first())
    }
    var dateText by remember(existingEntry) {
        mutableStateOf(existingEntry?.dateText ?: todayFormatted())
    }
    var notes by remember(existingEntry) { mutableStateOf(existingEntry?.notes ?: "") }
    val categories = if (type == TransactionType.INCOME) INCOME_CATEGORIES else EXPENSE_CATEGORIES

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (existingEntry == null) "Record Transaction" else "Edit Transaction",
                style = MaterialTheme.typography.titleLarge,
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    TransactionType.entries.forEach { option ->
                        FilterChip(
                            selected = type == option,
                            onClick = {
                                type = option
                                category = if (option == TransactionType.INCOME) {
                                    INCOME_CATEGORIES.first()
                                } else {
                                    EXPENSE_CATEGORIES.first()
                                }
                            },
                            label = { Text(option.label) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("finance_type_${option.name.lowercase()}"),
                        )
                    }
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Description / Title *") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("finance_title_input"),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { amountText = it.filter { c -> c.isDigit() || c == '.' } },
                        label = { Text("Amount (₹) *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("finance_amount_input"),
                    )
                    OutlinedTextField(
                        value = dateText,
                        onValueChange = { dateText = it },
                        label = { Text("Date *") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                }
                Text("Category", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    categories.forEach { item ->
                        FilterChip(
                            selected = category == item,
                            onClick = { category = item },
                            label = { Text(item) },
                        )
                    }
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes / Receipt Ref") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (onDelete != null && existingEntry != null) {
                    TextButton(
                        onClick = onDelete,
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    ) {
                        Text("Delete Entry")
                    }
                }
            }
        },
        confirmButton = {
            val parsedAmount = amountText.toDoubleOrNull() ?: 0.0
            Button(
                onClick = {
                    val saved = onSave(title, type, category, parsedAmount, dateText, notes)
                    if (saved) onDismiss()
                },
                enabled = title.isNotBlank() && parsedAmount > 0.0 && dateText.isNotBlank(),
                modifier = Modifier.testTag("save_finance_button"),
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MinutesEditorSheet(
    existing: MinutesEntity?,
    allMembers: List<CommitteeMemberEntity>,
    onSave: (
        title: String,
        dateText: String,
        venue: String,
        teamSummary: String,
        summaryNotes: String,
        decisions: String,
        attendanceRequired: Boolean,
        presentMemberIds: Set<Long>,
    ) -> Unit,
    onDelete: (() -> Unit)? = null,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var title by remember(existing) { mutableStateOf(existing?.title ?: "") }
    var dateText by remember(existing) { mutableStateOf(existing?.dateText ?: todayFormatted()) }
    var venue by remember(existing) { mutableStateOf(existing?.venue ?: "") }
    var teamSummary by remember(existing) { mutableStateOf(existing?.teamSummary ?: "") }
    var summaryNotes by remember(existing) { mutableStateOf(existing?.summaryNotes ?: "") }
    var decisions by remember(existing) { mutableStateOf(existing?.decisions ?: "") }
    var attendanceRequired by remember(existing) { mutableStateOf(existing?.attendanceRequired ?: true) }
    var presentIds by remember(existing) { mutableStateOf(existing?.presentMemberIds ?: emptySet()) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (existing == null) "Add Meeting Minutes" else "Minutes Details",
                    style = MaterialTheme.typography.headlineSmall,
                )
                if (existing != null) {
                    TextButton(
                        onClick = {
                            val shareText = WhatsAppHelper.buildMinutesShareMessage(
                                minutes = existing.copy(
                                    title = title,
                                    dateText = dateText,
                                    venue = venue,
                                    teamSummary = teamSummary,
                                    summaryNotes = summaryNotes,
                                    decisions = decisions,
                                    attendanceRequired = attendanceRequired,
                                    presentMemberIdsCsv = presentIds.joinToString(","),
                                ),
                                membersById = allMembers.associateBy { it.id },
                            )
                            WhatsAppHelper.shareMessage(context, shareText, "Share Minutes")
                        },
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = "Share minutes", modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Share")
                    }
                }
            }
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Meeting / Event Title *") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = dateText,
                    onValueChange = { dateText = it },
                    label = { Text("Date *") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = venue,
                    onValueChange = { venue = it },
                    label = { Text("Venue") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
            }
            OutlinedTextField(
                value = teamSummary,
                onValueChange = { teamSummary = it },
                label = { Text("Assigned Team") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = summaryNotes,
                onValueChange = { summaryNotes = it },
                label = { Text("Summary / Discussion") },
                minLines = 3,
                maxLines = 5,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = decisions,
                onValueChange = { decisions = it },
                label = { Text("Decisions") },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier.fillMaxWidth(),
            )
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Attendance Applicable?", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = if (attendanceRequired) "Track present members" else "No attendance required",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = attendanceRequired,
                        onCheckedChange = { attendanceRequired = it },
                    )
                }
            }
            if (attendanceRequired && allMembers.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Attendance (${presentIds.size}/${allMembers.size})",
                        style = MaterialTheme.typography.titleSmall,
                    )
                    Row {
                        TextButton(onClick = { presentIds = allMembers.map { it.id }.toSet() }) {
                            Text("All")
                        }
                        TextButton(onClick = { presentIds = emptySet() }) {
                            Text("None")
                        }
                    }
                }
                allMembers.forEach { member ->
                    val present = member.id in presentIds
                    Surface(
                        onClick = {
                            presentIds = if (present) presentIds - member.id else presentIds + member.id
                        },
                        shape = RoundedCornerShape(12.dp),
                        color = if (present) UnitTheme.extended.incomeContainer else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            1.dp,
                            if (present) UnitTheme.extended.income else MaterialTheme.colorScheme.outlineVariant,
                        ),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(member.name, style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = if (present) "Present" else "Absent",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (present) UnitTheme.extended.income else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (onDelete != null && existing != null) {
                    OutlinedButton(
                        onClick = onDelete,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier.weight(0.4f),
                    ) {
                        Text("Delete")
                    }
                }
                Button(
                    onClick = {
                        onSave(
                            title,
                            dateText,
                            venue,
                            teamSummary,
                            summaryNotes,
                            decisions,
                            attendanceRequired,
                            if (attendanceRequired) presentIds else emptySet(),
                        )
                    },
                    enabled = title.isNotBlank() && dateText.isNotBlank(),
                    modifier = Modifier.weight(0.6f),
                ) {
                    Text("Save Minutes")
                }
            }
        }
    }
}
