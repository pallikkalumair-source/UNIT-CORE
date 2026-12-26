package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Login
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.EventNote
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.CommitteeMemberEntity
import com.example.data.CommitteeRole
import com.example.data.MinutesEntity
import com.example.data.UnitEventEntity
import com.example.ui.UnitUiState
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.MemberAvatar
import com.example.ui.components.RoleBadge
import com.example.ui.components.SectionHeader
import com.example.ui.theme.UnitTheme
import com.example.util.WhatsAppHelper

private enum class PublicSectionFilter(val label: String) {
    OVERVIEW("All"),
    EVENTS("Events"),
    LEADERBOARD("Leaderboard"),
    MINUTES("Minutes"),
}

@Composable
fun PublicViewScreen(
    uiState: UnitUiState,
    onLoginClick: () -> Unit,
    onToast: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var sectionFilter by remember { mutableStateOf(PublicSectionFilter.OVERVIEW) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Public Hero Header with SSF Logo & Login CTA
            item {
                PublicHeroHeader(
                    memberCount = uiState.members.size,
                    upcomingCount = uiState.upcomingEvents.size,
                    scheduledCount = uiState.scheduledEvents.size,
                    onLoginClick = onLoginClick,
                )
            }

            // Quick Section Filter Chips
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    PublicSectionFilter.entries.forEach { option ->
                        FilterChip(
                            selected = sectionFilter == option,
                            onClick = { sectionFilter = option },
                            label = { Text(option.label, maxLines = 1) },
                            modifier = Modifier.testTag("public_filter_${option.name.lowercase()}"),
                        )
                    }
                }
            }

            // Cabinet Board Section (Overview)
            if (sectionFilter == PublicSectionFilter.OVERVIEW) {
                item {
                    SectionHeader(
                        title = stringResource(R.string.cabinet_board_title),
                        subtitle = stringResource(R.string.cabinet_board_subtitle),
                    )
                }
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        PublicCabinetCard(
                            role = CommitteeRole.PRESIDENT,
                            member = uiState.cabinetPresident,
                            icon = Icons.Rounded.Star,
                            onWhatsAppClick = { phone ->
                                if (!WhatsAppHelper.openWhatsAppChat(context, phone)) {
                                    onToast("Could not open WhatsApp on this device.")
                                }
                            },
                        )
                        PublicCabinetCard(
                            role = CommitteeRole.SECRETARY,
                            member = uiState.cabinetSecretary,
                            icon = Icons.Rounded.AdminPanelSettings,
                            onWhatsAppClick = { phone ->
                                if (!WhatsAppHelper.openWhatsAppChat(context, phone)) {
                                    onToast("Could not open WhatsApp on this device.")
                                }
                            },
                        )
                        PublicCabinetCard(
                            role = CommitteeRole.TREASURER,
                            member = uiState.cabinetTreasurer,
                            icon = Icons.Rounded.AccountBalanceWallet,
                            onWhatsAppClick = { phone ->
                                if (!WhatsAppHelper.openWhatsAppChat(context, phone)) {
                                    onToast("Could not open WhatsApp on this device.")
                                }
                            },
                        )
                    }
                }
            }

            // Upcoming & Scheduled Events Section
            if (sectionFilter == PublicSectionFilter.OVERVIEW || sectionFilter == PublicSectionFilter.EVENTS) {
                item {
                    SectionHeader(
                        title = "Upcoming & Scheduled Events",
                        subtitle = "Public unit programs and schedules",
                    )
                }
                if (uiState.upcomingEvents.isEmpty() && uiState.scheduledEvents.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Rounded.EventNote,
                            title = "No Events Published",
                            subtitle = "Upcoming and scheduled unit events will appear here automatically.",
                        )
                    }
                } else {
                    items(
                        items = if (sectionFilter == PublicSectionFilter.OVERVIEW) {
                            uiState.scheduledEvents.take(3) + uiState.upcomingEvents.take(3)
                        } else {
                            uiState.scheduledEvents + uiState.upcomingEvents
                        },
                        key = { "pub_ev_${it.id}" },
                    ) { event ->
                        PublicEventCard(event = event)
                    }
                }
            }

            // Leaderboard Section
            if (sectionFilter == PublicSectionFilter.OVERVIEW || sectionFilter == PublicSectionFilter.LEADERBOARD) {
                item {
                    SectionHeader(
                        title = stringResource(R.string.leaderboard_title),
                        subtitle = stringResource(R.string.leaderboard_subtitle),
                    )
                }
                if (uiState.members.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Rounded.EmojiEvents,
                            title = "Leaderboard Coming Soon",
                            subtitle = "Committee rankings will be displayed here once members are added.",
                        )
                    }
                } else {
                    val membersToShow = if (sectionFilter == PublicSectionFilter.OVERVIEW) {
                        uiState.members.take(5)
                    } else {
                        uiState.members
                    }
                    itemsIndexed(membersToShow, key = { _, m -> "pub_mem_${m.id}" }) { index, member ->
                        PublicLeaderboardRow(
                            rank = index + 1,
                            member = member,
                            onWhatsAppClick = { phone ->
                                if (!WhatsAppHelper.openWhatsAppChat(context, phone)) {
                                    onToast("Could not open WhatsApp on this device.")
                                }
                            },
                        )
                    }
                }
            }

            // Public Minutes Summary
            if (sectionFilter == PublicSectionFilter.OVERVIEW || sectionFilter == PublicSectionFilter.MINUTES) {
                item {
                    SectionHeader(
                        title = stringResource(R.string.minutes_title),
                        subtitle = "Completed programs and highlights",
                    )
                }
                if (uiState.minutes.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Rounded.Description,
                            title = "No Minutes Published",
                            subtitle = "Completed event summaries and decisions will appear here.",
                        )
                    }
                } else {
                    val minutesToShow = if (sectionFilter == PublicSectionFilter.OVERVIEW) {
                        uiState.minutes.take(3)
                    } else {
                        uiState.minutes
                    }
                    items(minutesToShow, key = { "pub_min_${it.id}" }) { minute ->
                        PublicMinutesCard(
                            minutes = minute,
                            totalMembers = uiState.members.size,
                        )
                    }
                }
            }

            // Bottom Login Prompt Card
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "Committee or Cabinet Member?",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            textAlign = TextAlign.Center,
                        )
                        Text(
                            text = "Sign in to manage events, WhatsApp dispatches, member photos, accounts, and meeting minutes.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                            textAlign = TextAlign.Center,
                        )
                        Button(
                            onClick = onLoginClick,
                            modifier = Modifier.testTag("public_footer_login_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Login,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Member / Cabinet Login")
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun PublicHeroHeader(
    memberCount: Int,
    upcomingCount: Int,
    scheduledCount: Int,
    onLoginClick: () -> Unit,
) {
    val logoPreview = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_unit_logo)
    } else {
        null
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.size(52.dp),
                    ) {
                        AsyncImage(
                            model = R.drawable.img_unit_logo,
                            contentDescription = "SSF Paruthikode Unit logo",
                            placeholder = logoPreview,
                            error = logoPreview,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(4.dp),
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.unit_header_title),
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = stringResource(R.string.unit_header_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    onClick = onLoginClick,
                    shape = RoundedCornerShape(100.dp),
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.testTag("public_header_login_button"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Login,
                            contentDescription = "Login",
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Login",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                    }
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = RoundedCornerShape(100.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Public,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(13.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Public View",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
                PublicStatPill(label = "$memberCount Members")
                PublicStatPill(label = "${upcomingCount + scheduledCount} Events")
            }
        }
    }
}

@Composable
private fun PublicStatPill(label: String) {
    Surface(
        shape = RoundedCornerShape(100.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
        )
    }
}

@Composable
private fun PublicCabinetCard(
    role: CommitteeRole,
    member: CommitteeMemberEntity?,
    icon: ImageVector,
    onWhatsAppClick: (String) -> Unit,
) {
    val ext = UnitTheme.extended
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            1.dp,
            if (member != null) {
                MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f)
            } else {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
            },
        ),
        modifier = Modifier.fillMaxWidth(),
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
                    text = member?.name ?: "Not assigned yet",
                    style = MaterialTheme.typography.titleMedium,
                    color = if (member != null) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (member?.hasWhatsApp == true) {
                IconButton(onClick = { onWhatsAppClick(member.whatsappNumber) }) {
                    Icon(
                        imageVector = Icons.Rounded.PhoneAndroid,
                        contentDescription = "Contact ${member.name} on WhatsApp",
                        tint = ext.whatsapp,
                    )
                }
            }
        }
    }
}

@Composable
private fun PublicEventCard(event: UnitEventEntity) {
    val isScheduled = event.eventStatus.name == "SCHEDULED"
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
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
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = if (isScheduled) Icons.Rounded.EventAvailable else Icons.Rounded.EventNote,
                            contentDescription = null,
                            tint = if (isScheduled) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            },
                            modifier = Modifier.size(13.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = event.eventStatus.label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isScheduled) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            },
                        )
                    }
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
            Text(
                text = event.title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.CalendarMonth,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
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
                            tint = MaterialTheme.colorScheme.primary,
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
            if (event.venue.isNotBlank()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.LocationOn,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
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
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun PublicLeaderboardRow(
    rank: Int,
    member: CommitteeMemberEntity,
    onWhatsAppClick: (String) -> Unit,
) {
    val ext = UnitTheme.extended
    val rankColor = when (rank) {
        1 -> MaterialTheme.colorScheme.secondary
        2 -> ext.silverRank
        3 -> ext.bronzeRank
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "#$rank",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = rankColor,
                modifier = Modifier.width(28.dp),
            )
            MemberAvatar(
                name = member.name,
                photoPath = member.photoPath,
                isCabinet = member.committeeRole.isCabinet,
                size = 44.dp,
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = member.name,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RoleBadge(
                        role = member.committeeRole,
                        customLabel = member.customRoleLabel,
                    )
                    Text(
                        text = member.teamName,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "${member.points}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = "pts",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (member.hasWhatsApp) {
                IconButton(onClick = { onWhatsAppClick(member.whatsappNumber) }) {
                    Icon(
                        imageVector = Icons.Rounded.PhoneAndroid,
                        contentDescription = "Message ${member.name} on WhatsApp",
                        tint = ext.whatsapp,
                    )
                }
            }
        }
    }
}

@Composable
private fun PublicMinutesCard(
    minutes: MinutesEntity,
    totalMembers: Int,
) {
    val ext = UnitTheme.extended
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = minutes.title,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(100.dp),
                    color = if (minutes.attendanceRequired) {
                        ext.incomeContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant
                    },
                ) {
                    Text(
                        text = if (minutes.attendanceRequired) {
                            if (totalMembers > 0) {
                                "${minutes.presentMemberIds.size}/$totalMembers Present"
                            } else {
                                "${minutes.presentMemberIds.size} Present"
                            }
                        } else {
                            "No Attendance"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (minutes.attendanceRequired) {
                            ext.income
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                    )
                }
            }
            Text(
                text = listOfNotNull(
                    minutes.dateText.takeIf { it.isNotBlank() },
                    minutes.venue.takeIf { it.isNotBlank() },
                ).joinToString(" • "),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (minutes.summaryNotes.isNotBlank()) {
                Text(
                    text = minutes.summaryNotes,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
