package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.EventNote
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.CommitteeMemberEntity
import com.example.data.EventStatus
import com.example.data.UnitEventEntity
import com.example.ui.UnitUiState
import com.example.ui.components.EmptyStateCard
import com.example.ui.theme.UnitTheme

@Composable
fun EventsScreen(
    uiState: UnitUiState,
    onAddEvent: () -> Unit,
    onEditEvent: (UnitEventEntity) -> Unit,
    onScheduleEvent: (UnitEventEntity) -> Unit,
    onNotifyTeam: (UnitEventEntity, List<CommitteeMemberEntity>) -> Unit,
    onCompleteEvent: (UnitEventEntity) -> Unit,
    onViewMinutesTab: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedStatus by remember { mutableStateOf(EventStatus.UPCOMING) }

    val displayedEvents = when (selectedStatus) {
        EventStatus.UPCOMING -> uiState.upcomingEvents
        EventStatus.SCHEDULED -> uiState.scheduledEvents
        EventStatus.COMPLETED -> uiState.completedEvents
    }

    Column(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Column {
                Text(
                    text = "Events",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = "Upcoming • Scheduled with team WhatsApp dispatch",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                EventStatus.entries.forEachIndexed { index, status ->
                    val count = when (status) {
                        EventStatus.UPCOMING -> uiState.upcomingEvents.size
                        EventStatus.SCHEDULED -> uiState.scheduledEvents.size
                        EventStatus.COMPLETED -> uiState.completedEvents.size
                    }
                    SegmentedButton(
                        selected = selectedStatus == status,
                        onClick = { selectedStatus = status },
                        shape = SegmentedButtonDefaults.itemShape(
                            index = index,
                            count = EventStatus.entries.size,
                        ),
                        modifier = Modifier.testTag("events_tab_${status.name.lowercase()}"),
                    ) {
                        Text("${status.label} ($count)", maxLines = 1)
                    }
                }
            }
        }

        if (displayedEvents.isEmpty()) {
            BoxEmptyWrapper {
                when (selectedStatus) {
                    EventStatus.UPCOMING -> EmptyStateCard(
                        icon = Icons.Rounded.EventNote,
                        title = "No Upcoming Events",
                        subtitle = "Create an upcoming event, then schedule it to a team with WhatsApp notification.",
                        actionLabel = "Add Upcoming Event",
                        onActionClick = onAddEvent,
                        actionTestTag = "events_empty_add_button",
                    )

                    EventStatus.SCHEDULED -> EmptyStateCard(
                        icon = Icons.Rounded.EventAvailable,
                        title = "No Scheduled Events",
                        subtitle = "Move an Upcoming event into Scheduled to assign a team and message members.",
                    )

                    EventStatus.COMPLETED -> EmptyStateCard(
                        icon = Icons.Rounded.CheckCircle,
                        title = "No Completed Events",
                        subtitle = "Complete a Scheduled event to record its Minutes and optional attendance.",
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(displayedEvents, key = { it.id }) { event ->
                    val assignedMembers = remember(event.assignedMemberIdsCsv, uiState.members) {
                        uiState.members.filter { it.id in event.assignedMemberIds }
                    }
                    EventCard(
                        event = event,
                        assignedMembers = assignedMembers,
                        onEdit = { onEditEvent(event) },
                        onSchedule = { onScheduleEvent(event) },
                        onNotifyTeam = { onNotifyTeam(event, assignedMembers) },
                        onComplete = { onCompleteEvent(event) },
                        onViewMinutes = onViewMinutesTab,
                    )
                }
                item { Spacer(modifier = Modifier.height(84.dp)) }
            }
        }
    }
}

@Composable
private fun BoxEmptyWrapper(content: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 20.dp),
    ) {
        content()
    }
}

@Composable
private fun EventCard(
    event: UnitEventEntity,
    assignedMembers: List<CommitteeMemberEntity>,
    onEdit: () -> Unit,
    onSchedule: () -> Unit,
    onNotifyTeam: () -> Unit,
    onComplete: () -> Unit,
    onViewMinutes: () -> Unit,
) {
    val ext = UnitTheme.extended
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = event.title,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                if (event.eventStatus != EventStatus.COMPLETED) {
                    IconButton(onClick = onEdit) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = "Edit ${event.title}",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.CalendarMonth,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = event.dateText,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                    )
                }
                if (event.timeText.isNotBlank()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Schedule,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = event.timeText,
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            }

            if (event.venue.isNotBlank()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.LocationOn,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = event.venue,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (event.description.isNotBlank()) {
                Text(
                    text = event.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            if (event.assignedTeam.isNotBlank() || assignedMembers.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Groups,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Team: ${event.assignedTeam.ifBlank { "Assigned" }}",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                            if (assignedMembers.isNotEmpty()) {
                                Text(
                                    text = assignedMembers.joinToString(", ") { it.name },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(2.dp))
            when (event.eventStatus) {
                EventStatus.UPCOMING -> {
                    Button(
                        onClick = onSchedule,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("schedule_event_button_${event.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.EventAvailable,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Schedule & Assign Team (WhatsApp)")
                    }
                }

                EventStatus.SCHEDULED -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = onNotifyTeam,
                            modifier = Modifier.weight(0.45f),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Send,
                                contentDescription = null,
                                tint = ext.whatsapp,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Message", color = ext.whatsapp)
                        }
                        Button(
                            onClick = onComplete,
                            modifier = Modifier
                                .weight(0.55f)
                                .testTag("complete_event_button_${event.id}"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Complete")
                        }
                    }
                }

                EventStatus.COMPLETED -> {
                    OutlinedButton(
                        onClick = onViewMinutes,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("View in Minutes")
                    }
                }
            }
        }
    }
}
