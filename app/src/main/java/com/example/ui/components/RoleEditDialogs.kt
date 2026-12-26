package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.COMMITTEE_ROLE_PRESETS
import com.example.data.CommitteeMemberEntity
import com.example.data.CommitteeRole
import com.example.data.LocalUserEntity

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CommitteeRolePresetChips(
    selectedLabel: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        COMMITTEE_ROLE_PRESETS.forEach { preset ->
            val isSelected = selectedLabel.trim().equals(preset, ignoreCase = true)
            FilterChip(
                selected = isSelected,
                onClick = {
                    onSelect(if (isSelected) "" else preset)
                },
                label = { Text(preset, maxLines = 1) },
                modifier = Modifier.testTag(
                    "committee_role_preset_${preset.lowercase().replace(Regex("[^a-z0-9]+"), "_")}",
                ),
            )
        }
    }
}

@Composable
fun QuickEditMemberRoleDialog(
    member: CommitteeMemberEntity,
    onSave: (role: CommitteeRole, customRoleLabel: String) -> Unit,
    onDismiss: () -> Unit,
) {
    var selectedRole by remember(member) { mutableStateOf(member.committeeRole) }
    var customRoleLabel by remember(member) { mutableStateOf(member.customRoleLabel) }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Rounded.Badge,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurface,
            )
        },
        title = {
            Text(
                text = "Edit Role",
                style = MaterialTheme.typography.titleLarge,
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = "Update ${member.name}'s committee role or seat.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = "Committee Role",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                CommitteeRolePresetChips(
                    selectedLabel = customRoleLabel,
                    onSelect = { customRoleLabel = it },
                )
                OutlinedTextField(
                    value = customRoleLabel,
                    onValueChange = { customRoleLabel = it },
                    label = { Text("Custom Role Title (Optional)") },
                    placeholder = { Text("e.g. Q&D, WEFI, PR") },
                    supportingText = { Text("Leave blank to display \"${selectedRole.label}\"") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("quick_custom_role_input"),
                )
                Text(
                    text = "Cabinet / Core Role",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    CommitteeRole.entries.forEach { role ->
                        FilterChip(
                            selected = selectedRole == role,
                            onClick = { selectedRole = role },
                            label = { Text(role.label, maxLines = 1) },
                            modifier = Modifier.testTag("quick_role_chip_${role.name.lowercase()}"),
                        )
                    }
                }
                if (selectedRole.isCabinet) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Text(
                            text = "Cabinet Board holds one holder each for President, Secretary, and Treasurer. Assigning this replaces the previous holder.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(10.dp),
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(selectedRole, customRoleLabel.trim()) },
                modifier = Modifier.testTag("save_quick_role_button"),
            ) {
                Text("Save Role")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )
}

@Composable
fun EditAccountRoleDialog(
    user: LocalUserEntity,
    onSave: (fullName: String, role: CommitteeRole, customRoleLabel: String) -> Unit,
    onDismiss: () -> Unit,
) {
    var fullName by remember(user) { mutableStateOf(user.fullName) }
    var selectedRole by remember(user) { mutableStateOf(user.committeeRole) }
    var customRoleLabel by remember(user) { mutableStateOf(user.customRoleLabel) }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Rounded.Badge,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurface,
            )
        },
        title = {
            Text(
                text = "Edit Account & Role",
                style = MaterialTheme.typography.titleLarge,
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = "Signed in as @${user.username}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = fullName,
                    onValueChange = { fullName = it },
                    label = { Text("Display Name *") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("account_full_name_input"),
                )
                Text(
                    text = "Committee Role",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                CommitteeRolePresetChips(
                    selectedLabel = customRoleLabel,
                    onSelect = { customRoleLabel = it },
                )
                OutlinedTextField(
                    value = customRoleLabel,
                    onValueChange = { customRoleLabel = it },
                    label = { Text("Custom Role Title (Optional)") },
                    placeholder = { Text("e.g. Q&D, WEFI, PR") },
                    supportingText = { Text("Leave blank to display \"${selectedRole.label}\"") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("account_custom_role_input"),
                )
                Text(
                    text = "Cabinet / Core Role",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    CommitteeRole.entries.forEach { role ->
                        FilterChip(
                            selected = selectedRole == role,
                            onClick = { selectedRole = role },
                            label = { Text(role.label, maxLines = 1) },
                            modifier = Modifier.testTag("account_role_chip_${role.name.lowercase()}"),
                        )
                    }
                }
                if (selectedRole.isCabinet) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Text(
                            text = "Cabinet roles grant access to edit Income & Expense entries.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(10.dp),
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(fullName.trim(), selectedRole, customRoleLabel.trim()) },
                enabled = fullName.isNotBlank(),
                modifier = Modifier.testTag("save_account_role_button"),
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )
}
