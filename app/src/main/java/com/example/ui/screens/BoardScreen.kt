package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddAPhoto
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.EventNote
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CommitteeMemberEntity
import com.example.data.CommitteeRole
import com.example.data.MinutesEntity
import com.example.data.UnitEventEntity
import com.example.ui.UnitTab
import com.example.ui.UnitUiState
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.MemberAvatar
import com.example.ui.components.SectionHeader
import com.example.ui.components.UnitHeroBanner
import com.example.ui.theme.UnitTheme
import com.example.util.MemberPhotoStorage
import com.example.util.WhatsAppHelper
import kotlinx.coroutines.launch

@Composable
fun BoardScreen(
    uiState: UnitUiState,
    onNavigateTab: (UnitTab) -> Unit,
    onCabinetLockClick: () -> Unit,
    onAssignCabinetRole: (CommitteeRole, CommitteeMemberEntity?) -> Unit,
    onUpdateMemberPhoto: (Long, String) -> Unit,
    onScheduleEvent: (UnitEventEntity) -> Unit,
    onCompleteEvent: (UnitEventEntity) -> Unit,
    onOpenMinutes: (MinutesEntity) -> Unit,
    onAddUpcomingEvent: () -> Unit,
    onEditAccountRole: () -> Unit,
    onSignOut: () -> Unit,
    onToast: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var pendingPhotoMemberId by remember { mutableStateOf<Long?>(null) }

    val cabinetPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri: Uri? ->
        val targetId = pendingPhotoMemberId
        pendingPhotoMemberId = null
        if (uri != null && targetId != null) {
            scope.launch {
                val savedPath = MemberPhotoStorage.savePhotoFromUri(context, uri)
                if (savedPath != null) {
                    onUpdateMemberPhoto(targetId, savedPath)
                } else {
                    onToast("Could not load selected photo.")
                }
            }
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            UnitHeroBanner(
                title = stringResource(R.string.unit_header_title),
                subtitle = stringResource(R.string.unit_header_subtitle),
                memberCount = uiState.members.size,
                connectedWhatsAppCount = uiState.connectedWhatsAppCount,
                activeCabinetRole = uiState.activeCabinetRole,
                onCabinetClick = onCabinetLockClick,
            )
        }

        uiState.currentUser?.let { user ->
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        MemberAvatar(
                            name = user.fullName,
                            isCabinet = user.committeeRole.isCabinet,
                            size = 36.dp,
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = user.fullName,
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${user.displayRoleLabel} • ${user.username}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        IconButton(
                            onClick = onEditAccountRole,
                            modifier = Modifier.testTag("edit_account_role_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = "Edit account and role",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        IconButton(
                            onClick = onSignOut,
                            modifier = Modifier.testTag("sign_out_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Logout,
                                contentDescription = "Log out",
                                tint = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                }
            }
        }

        // Quick 2x2 Summary KPI Grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    DashboardStatCard(
                        title = "Net Balance",
                        value = WhatsAppHelper.formatCurrency(uiState.netBalance),
                        subtitle = if (uiState.isCabinetUnlocked) "Cabinet Unlocked" else "View Only",
                        icon = Icons.Rounded.AccountBalanceWallet,
                        onClick = { onNavigateTab(UnitTab.ACCOUNTS) },
                        modifier = Modifier.weight(1f),
                    )
                    DashboardStatCard(
                        title = "Upcoming",
                        value = uiState.upcomingEvents.size.toString(),
                        subtitle = "Ready to schedule",
                        icon = Icons.Rounded.EventNote,
                        onClick = { onNavigateTab(UnitTab.EVENTS) },
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    DashboardStatCard(
                        title = "Scheduled",
                        value = uiState.scheduledEvents.size.toString(),
                        subtitle = "Assigned to teams",
                        icon = Icons.Rounded.EventAvailable,
                        onClick = { onNavigateTab(UnitTab.EVENTS) },
                        modifier = Modifier.weight(1f),
                    )
                    DashboardStatCard(
                        title = "Minutes",
                        value = uiState.minutes.size.toString(),
                        subtitle = "Completed records",
                        icon = Icons.Rounded.Description,
                        onClick = { onNavigateTab(UnitTab.MINUTES) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        // Cabinet Board Section (STRICTLY President, Secretary, Treasurer)
        item {
            SectionHeader(
                title = stringResource(R.string.cabinet_board_title),
                subtitle = stringResource(R.string.cabinet_board_subtitle),
                actionLabel = if (uiState.isCabinetUnlocked) "Active" else "Unlock",
                onActionClick = onCabinetLockClick,
                actionTestTag = "cabinet_section_unlock_button",
            )
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                CabinetSeatCard(
                    role = CommitteeRole.PRESIDENT,
                    member = uiState.cabinetPresident,
                    icon = Icons.Rounded.Star,
                    onEditOrAssign = { onAssignCabinetRole(CommitteeRole.PRESIDENT, uiState.cabinetPresident) },
                    onPickPhoto = { member ->
                        pendingPhotoMemberId = member.id
                        cabinetPhotoPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                        )
                    },
                    onWhatsAppClick = { phone ->
                        if (!WhatsAppHelper.openWhatsAppChat(context, phone)) {
                            onToast("Could not open WhatsApp on this device.")
                        }
                    },
                )
                CabinetSeatCard(
                    role = CommitteeRole.SECRETARY,
                    member = uiState.cabinetSecretary,
                    icon = Icons.Rounded.AdminPanelSettings,
                    onEditOrAssign = { onAssignCabinetRole(CommitteeRole.SECRETARY, uiState.cabinetSecretary) },
                    onPickPhoto = { member ->
                        pendingPhotoMemberId = member.id
                        cabinetPhotoPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                        )
                    },
                    onWhatsAppClick = { phone ->
                        if (!WhatsAppHelper.openWhatsAppChat(context, phone)) {
                            onToast("Could not open WhatsApp on this device.")
                        }
                    },
                )
                CabinetSeatCard(
                    role = CommitteeRole.TREASURER,
                    member = uiState.cabinetTreasurer,
                    icon = Icons.Rounded.AccountBalanceWallet,
                    onEditOrAssign = { onAssignCabinetRole(CommitteeRole.TREASURER, uiState.cabinetTreasurer) },
                    onPickPhoto = { member ->
                        pendingPhotoMemberId = member.id
                        cabinetPhotoPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                        )
                    },
                    onWhatsAppClick = { phone ->
                        if (!WhatsAppHelper.openWhatsAppChat(context, phone)) {
                            onToast("Could not open WhatsApp on this device.")
                        }
                    },
                )
            }
        }

        // Upcoming & Scheduled Highlights
        item {
            SectionHeader(
                title = "Active Events",
                subtitle = "Upcoming & scheduled unit programs",
                actionLabel = "View All",
                onActionClick = { onNavigateTab(UnitTab.EVENTS) },
            )
        }

        if (uiState.upcomingEvents.isEmpty() && uiState.scheduledEvents.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.EventNote,
                    title = "No Active Events Yet",
                    subtitle = "Add an upcoming event, assign a committee team, and notify them via WhatsApp.",
                    actionLabel = "Add Upcoming Event",
                    onActionClick = onAddUpcomingEvent,
                    actionTestTag = "board_add_event_button",
                )
            }
        } else {
            items(uiState.upcomingEvents.take(2), key = { "up_${it.id}" }) { event ->
                BoardEventPreviewCard(
                    event = event,
                    isScheduled = false,
                    onPrimaryAction = { onScheduleEvent(event) },
                )
            }
            items(uiState.scheduledEvents.take(2), key = { "sch_${it.id}" }) { event ->
                BoardEventPreviewCard(
                    event = event,
                    isScheduled = true,
                    onPrimaryAction = { onCompleteEvent(event) },
                )
            }
        }

        // Recent Minutes
        item {
            SectionHeader(
                title = "Recent Minutes",
                subtitle = "Completed events & attendance logs",
                actionLabel = "All Minutes",
                onActionClick = { onNavigateTab(UnitTab.MINUTES) },
            )
        }

        if (uiState.minutes.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.Description,
                    title = "Minutes Archive Ready",
                    subtitle = "When a scheduled event is marked complete, its minutes and optional attendance appear here.",
                )
            }
        } else {
            items(uiState.minutes.take(2), key = { "min_${it.id}" }) { minute ->
                Surface(
                    onClick = { onOpenMinutes(minute) },
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.tertiaryContainer),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Description,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = minute.title,
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = minute.dateText,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(100.dp),
                            color = if (minute.attendanceRequired) {
                                UnitTheme.extended.incomeContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant
                            },
                        ) {
                            Text(
                                text = if (minute.attendanceRequired) {
                                    "${minute.presentMemberIds.size} Present"
                                } else {
                                    "No Attendance"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (minute.attendanceRequired) {
                                    UnitTheme.extended.income
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            )
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(72.dp)) }
    }
}

@Composable
private fun DashboardStatCard(
    title: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun CabinetSeatCard(
    role: CommitteeRole,
    member: CommitteeMemberEntity?,
    icon: ImageVector,
    onEditOrAssign: () -> Unit,
    onPickPhoto: (CommitteeMemberEntity) -> Unit,
    onWhatsAppClick: (String) -> Unit,
) {
    val ext = UnitTheme.extended
    Surface(
        onClick = onEditOrAssign,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 1.dp,
            color = if (member != null) {
                MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f)
            } else {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
            },
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("cabinet_seat_${role.name.lowercase()}"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (member != null) {
                MemberAvatar(
                    name = member.name,
                    photoPath = member.photoPath,
                    isCabinet = true,
                    size = 48.dp,
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable { onPickPhoto(member) }
                        .testTag("cabinet_photo_${role.name.lowercase()}"),
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.secondaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = role.label,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (member != null && member.customRoleLabel.isNotBlank()) {
                        "${role.label} • ${member.customRoleLabel.trim()}"
                    } else {
                        role.label
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.secondary,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = member?.name ?: "Tap to assign ${role.label}",
                    style = MaterialTheme.typography.titleMedium,
                    color = if (member != null) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (member?.hasWhatsApp == true) {
                    Text(
                        text = member.whatsappNumber,
                        style = MaterialTheme.typography.bodySmall,
                        color = ext.whatsapp,
                    )
                }
            }
            if (member != null) {
                IconButton(
                    onClick = { onPickPhoto(member) },
                    modifier = Modifier.testTag("cabinet_add_photo_${role.name.lowercase()}"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AddAPhoto,
                        contentDescription = "Change ${member.name} photo",
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
            }
            if (member?.hasWhatsApp == true) {
                IconButton(
                    onClick = { onWhatsAppClick(member.whatsappNumber) },
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PhoneAndroid,
                        contentDescription = "Message ${member.name} on WhatsApp",
                        tint = ext.whatsapp,
                    )
                }
            } else if (member == null) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = "Assign ${role.label}",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(end = 4.dp),
                )
            }
        }
    }
}

@Composable
private fun BoardEventPreviewCard(
    event: UnitEventEntity,
    isScheduled: Boolean,
    onPrimaryAction: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = RoundedCornerShape(100.dp),
                    color = if (isScheduled) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.secondaryContainer
                    },
                ) {
                    Text(
                        text = if (isScheduled) "Scheduled" else "Upcoming",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isScheduled) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSecondaryContainer
                        },
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
                if (isScheduled && event.assignedTeam.isNotBlank()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Groups,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = event.assignedTeam,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = event.title,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.CalendarMonth,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = event.dateText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (event.timeText.isNotBlank()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Schedule,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = event.timeText,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Button(
                onClick = onPrimaryAction,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(
                    imageVector = if (isScheduled) Icons.Rounded.CheckCircle else Icons.Rounded.EventAvailable,
                    contentDescription = null,
                    modifier = Modifier.size(17.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (isScheduled) "Complete & Record Minutes" else "Schedule & Assign Team")
            }
        }
    }
}
