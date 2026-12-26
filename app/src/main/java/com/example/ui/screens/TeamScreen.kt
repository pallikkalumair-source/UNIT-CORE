package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddAPhoto
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CommitteeMemberEntity
import com.example.ui.UnitUiState
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.MemberAvatar
import com.example.ui.components.RoleBadge
import com.example.ui.components.WhatsAppBadge
import com.example.ui.theme.UnitTheme
import com.example.util.MemberPhotoStorage
import com.example.util.WhatsAppHelper
import kotlinx.coroutines.launch

@Composable
fun TeamScreen(
    uiState: UnitUiState,
    onAddMember: () -> Unit,
    onEditMember: (CommitteeMemberEntity) -> Unit,
    onEditMemberRole: (CommitteeMemberEntity) -> Unit,
    onUpdateMemberPhoto: (Long, String) -> Unit,
    onConnectWhatsApp: (CommitteeMemberEntity) -> Unit,
    onToast: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var selectedTeamFilter by remember { mutableStateOf("All") }
    var pendingPhotoMemberId by remember { mutableStateOf<Long?>(null) }

    val memberPhotoPicker = rememberLauncherForActivityResult(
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

    val teamNames = remember(uiState.members) {
        listOf("All") + uiState.members.map { it.teamName }.filter { it.isNotBlank() }.distinct().sorted()
    }

    val filteredMembers = remember(uiState.members, selectedTeamFilter) {
        if (selectedTeamFilter == "All") {
            uiState.members
        } else {
            uiState.members.filter { it.teamName == selectedTeamFilter }
        }
    }

    val topThree = remember(uiState.members) {
        uiState.members.take(3)
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Column {
                Text(
                    text = stringResource(R.string.leaderboard_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = stringResource(R.string.leaderboard_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        if (uiState.members.isEmpty()) {
            item {
                Spacer(modifier = Modifier.height(8.dp))
                EmptyStateCard(
                    icon = Icons.Rounded.Groups,
                    title = "Add Paruthikode Unit Members",
                    subtitle = "Include every committee member, assign Cabinet seats (President, Secretary, Treasurer), and connect their WhatsApp numbers.",
                    actionLabel = "Add Committee Member",
                    onActionClick = onAddMember,
                    actionTestTag = "team_empty_add_button",
                )
            }
        } else {
            // Top 3 Leaderboard Podium
            if (topThree.isNotEmpty() && selectedTeamFilter == "All") {
                item {
                    LeaderboardPodiumCard(topMembers = topThree)
                }
            }

            // Team filter chips
            if (teamNames.size > 2) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        teamNames.forEach { team ->
                            FilterChip(
                                selected = selectedTeamFilter == team,
                                onClick = { selectedTeamFilter = team },
                                label = { Text(team) },
                            )
                        }
                    }
                }
            }

            itemsIndexed(filteredMembers, key = { _, m -> m.id }) { index, member ->
                MemberLeaderboardCard(
                    rank = index + 1,
                    member = member,
                    onEdit = { onEditMember(member) },
                    onEditRole = { onEditMemberRole(member) },
                    onPickPhoto = {
                        pendingPhotoMemberId = member.id
                        memberPhotoPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                        )
                    },
                    onConnectWhatsApp = { onConnectWhatsApp(member) },
                    onMessageWhatsApp = {
                        val ok = WhatsAppHelper.openWhatsAppChat(context, member.whatsappNumber)
                        if (!ok) {
                            onToast("Could not open WhatsApp on this device.")
                        }
                    },
                )
            }
        }

        item { Spacer(modifier = Modifier.height(84.dp)) }
    }
}

@Composable
private fun LeaderboardPodiumCard(topMembers: List<CommitteeMemberEntity>) {
    val ext = UnitTheme.extended
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.EmojiEvents,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Top Active Committee",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Bottom,
            ) {
                val ordered = listOfNotNull(
                    topMembers.getOrNull(1)?.let { 2 to it },
                    topMembers.getOrNull(0)?.let { 1 to it },
                    topMembers.getOrNull(2)?.let { 3 to it },
                )
                ordered.forEach { (rank, member) ->
                    val rankColor = when (rank) {
                        1 -> MaterialTheme.colorScheme.secondary
                        2 -> ext.silverRank
                        else -> ext.bronzeRank
                    }
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(if (rank == 1) 1.5.dp else 1.dp, rankColor.copy(alpha = 0.6f)),
                        modifier = Modifier.weight(1f),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(
                                    vertical = if (rank == 1) 14.dp else 10.dp,
                                    horizontal = 8.dp,
                                ),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .background(rankColor.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = "#$rank",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = rankColor,
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            MemberAvatar(
                                name = member.name,
                                photoPath = member.photoPath,
                                isCabinet = member.committeeRole.isCabinet,
                                size = if (rank == 1) 48.dp else 40.dp,
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = member.name,
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center,
                            )
                            Text(
                                text = "${member.points} pts",
                                style = MaterialTheme.typography.labelSmall,
                                color = rankColor,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MemberLeaderboardCard(
    rank: Int,
    member: CommitteeMemberEntity,
    onEdit: () -> Unit,
    onEditRole: () -> Unit,
    onPickPhoto: () -> Unit,
    onConnectWhatsApp: () -> Unit,
    onMessageWhatsApp: () -> Unit,
) {
    val ext = UnitTheme.extended
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            1.dp,
            if (member.committeeRole.isCabinet) {
                MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f)
            } else {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
            },
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("member_card_${member.id}"),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "$rank",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.width(24.dp),
                )
                MemberAvatar(
                    name = member.name,
                    photoPath = member.photoPath,
                    isCabinet = member.committeeRole.isCabinet,
                    size = 48.dp,
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable { onPickPhoto() }
                        .testTag("member_avatar_${member.id}"),
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = member.name,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RoleBadge(
                            role = member.committeeRole,
                            customLabel = member.customRoleLabel,
                            onClick = onEditRole,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("edit_role_badge_${member.id}"),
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
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = "pts",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(
                    onClick = onPickPhoto,
                    modifier = Modifier.testTag("member_photo_button_${member.id}"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AddAPhoto,
                        contentDescription = "Update ${member.name} photo",
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
                IconButton(onClick = onEdit) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = "Edit ${member.name}",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    WhatsAppBadge(connected = member.hasWhatsApp)
                    if (member.hasWhatsApp) {
                        Text(
                            text = member.whatsappNumber,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                if (member.hasWhatsApp) {
                    OutlinedButton(
                        onClick = onMessageWhatsApp,
                        modifier = Modifier.testTag("whatsapp_chat_button_${member.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PhoneAndroid,
                            contentDescription = null,
                            tint = ext.whatsapp,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Chat", color = ext.whatsapp)
                    }
                } else {
                    OutlinedButton(
                        onClick = onConnectWhatsApp,
                        modifier = Modifier.testTag("whatsapp_connect_button_${member.id}"),
                    ) {
                        Text("Connect WA")
                    }
                }
            }
        }
    }
}
