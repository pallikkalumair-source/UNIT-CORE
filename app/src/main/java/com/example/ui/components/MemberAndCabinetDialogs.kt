package com.example.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddAPhoto
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.CommitteeMemberEntity
import com.example.data.CommitteeRole
import com.example.data.PRESET_TEAMS
import com.example.util.MemberPhotoStorage
import kotlinx.coroutines.launch

@Composable
fun AddEditMemberDialog(
    existingMember: CommitteeMemberEntity?,
    initialRole: CommitteeRole = CommitteeRole.MEMBER,
    onSave: (name: String, whatsapp: String, photoPath: String, team: String, role: CommitteeRole, customRoleLabel: String) -> Unit,
    onDelete: (() -> Unit)? = null,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var name by remember(existingMember) { mutableStateOf(existingMember?.name ?: "") }
    var whatsapp by remember(existingMember) { mutableStateOf(existingMember?.whatsappNumber ?: "") }
    var photoPath by remember(existingMember) { mutableStateOf(existingMember?.photoPath ?: "") }
    var isSavingPhoto by remember { mutableStateOf(false) }
    var teamName by remember(existingMember) {
        mutableStateOf(existingMember?.teamName ?: if (initialRole.isCabinet) "Executive" else "General")
    }
    var selectedRole by remember(existingMember, initialRole) {
        mutableStateOf(existingMember?.committeeRole ?: initialRole)
    }
    var customRoleLabel by remember(existingMember) {
        mutableStateOf(existingMember?.customRoleLabel ?: "")
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri: Uri? ->
        if (uri != null) {
            isSavingPhoto = true
            scope.launch {
                val savedPath = MemberPhotoStorage.savePhotoFromUri(context, uri)
                if (savedPath != null) {
                    // Clean up previous unsaved temporary pick if different from existing saved photo
                    if (photoPath.isNotBlank() && photoPath != existingMember?.photoPath) {
                        MemberPhotoStorage.deletePhotoIfExists(photoPath)
                    }
                    photoPath = savedPath
                }
                isSavingPhoto = false
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (existingMember == null) "Add Committee Member" else "Edit Member",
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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    MemberAvatar(
                        name = name.ifBlank { selectedRole.label },
                        photoPath = photoPath,
                        isCabinet = selectedRole.isCabinet,
                        size = 64.dp,
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                )
                            }
                            .testTag("member_photo_avatar"),
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        OutlinedButton(
                            onClick = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                )
                            },
                            enabled = !isSavingPhoto,
                            modifier = Modifier.testTag("pick_member_photo_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AddAPhoto,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = when {
                                    isSavingPhoto -> "Saving..."
                                    photoPath.isNotBlank() -> "Change Photo"
                                    else -> "Add Photo"
                                },
                            )
                        }
                        if (photoPath.isNotBlank()) {
                            TextButton(
                                onClick = {
                                    if (photoPath != existingMember?.photoPath) {
                                        MemberPhotoStorage.deletePhotoIfExists(photoPath)
                                    }
                                    photoPath = ""
                                },
                                modifier = Modifier.testTag("remove_member_photo_button"),
                            ) {
                                Text(
                                    text = "Remove Photo",
                                    color = MaterialTheme.colorScheme.error,
                                )
                            }
                        }
                    }
                }
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Full Name *") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("member_name_input"),
                )
                OutlinedTextField(
                    value = whatsapp,
                    onValueChange = { whatsapp = it },
                    label = { Text("WhatsApp Number") },
                    placeholder = { Text("e.g. 9876543210 or +91...") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.PhoneAndroid,
                            contentDescription = null,
                        )
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    supportingText = { Text("Used for direct WhatsApp event messages") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("member_whatsapp_input"),
                )
                Text(
                    text = "Committee Role",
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
                            onClick = {
                                selectedRole = role
                                if (role.isCabinet && teamName == "General") {
                                    teamName = "Executive"
                                }
                            },
                            label = { Text(role.label) },
                            modifier = Modifier.testTag("role_chip_${role.name.lowercase()}"),
                        )
                    }
                }
                if (selectedRole.isCabinet) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
                    ) {
                        Text(
                            text = "Cabinet Board holds only President, Secretary & Treasurer. Assigning this role replaces any previous holder.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(10.dp),
                        )
                    }
                }
                Text(
                    text = "Committee Wing / Role Title",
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
                    supportingText = { Text("Leave blank to use \"${selectedRole.label}\"") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("member_custom_role_input"),
                )
                Text(
                    text = "Team / Wing",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    PRESET_TEAMS.forEach { preset ->
                        FilterChip(
                            selected = teamName == preset,
                            onClick = { teamName = preset },
                            label = { Text(preset) },
                        )
                    }
                }
                OutlinedTextField(
                    value = teamName,
                    onValueChange = { teamName = it },
                    label = { Text("Custom Team Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (onDelete != null && existingMember != null) {
                    TextButton(
                        onClick = onDelete,
                        colors = ButtonDefaults.textButtonColors(
                            contentColor = MaterialTheme.colorScheme.error,
                        ),
                    ) {
                        Text("Remove Member")
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(name, whatsapp, photoPath, teamName, selectedRole, customRoleLabel) },
                enabled = name.isNotBlank() && !isSavingPhoto,
                modifier = Modifier.testTag("save_member_button"),
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = {
                if (photoPath.isNotBlank() && photoPath != existingMember?.photoPath) {
                    MemberPhotoStorage.deletePhotoIfExists(photoPath)
                }
                onDismiss()
            }) {
                Text("Cancel")
            }
        },
    )
}

@Composable
fun QuickWhatsAppConnectDialog(
    member: CommitteeMemberEntity,
    onSave: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var phone by remember(member) { mutableStateOf(member.whatsappNumber) }
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Rounded.PhoneAndroid,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
            )
        },
        title = {
            Text("Connect WhatsApp", style = MaterialTheme.typography.titleLarge)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Link ${member.name}'s WhatsApp number to send event assignments and reminders directly.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("WhatsApp Number") },
                    placeholder = { Text("10-digit number or +91...") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("quick_whatsapp_input"),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(phone) },
                modifier = Modifier.testTag("save_quick_whatsapp_button"),
            ) {
                Text("Connect")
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
fun CabinetUnlockDialog(
    pinConfigured: Boolean,
    activeRole: CommitteeRole?,
    onUnlock: (role: CommitteeRole, pin: String, isSettingNew: Boolean, onResult: (Boolean, String?) -> Unit) -> Unit,
    onChangePin: (oldPin: String, newPin: String, onResult: (Boolean, String?) -> Unit) -> Unit,
    onLock: () -> Unit,
    onDismiss: () -> Unit,
) {
    var selectedRole by remember { mutableStateOf(activeRole ?: CommitteeRole.TREASURER) }
    var pin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    var oldPin by remember { mutableStateOf("") }
    var newPin by remember { mutableStateOf("") }
    var showChangePinMode by remember { mutableStateOf(false) }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = if (activeRole != null) Icons.Rounded.LockOpen else Icons.Rounded.Security,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary,
            )
        },
        title = {
            Text(
                text = when {
                    showChangePinMode -> "Change Cabinet PIN"
                    activeRole != null -> "Cabinet Board Active"
                    !pinConfigured -> "Setup Cabinet PIN"
                    else -> "Unlock Cabinet Board"
                },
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
                when {
                    showChangePinMode -> {
                        OutlinedTextField(
                            value = oldPin,
                            onValueChange = { oldPin = it.filter { c -> c.isDigit() }.take(6) },
                            label = { Text("Current PIN") },
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = newPin,
                            onValueChange = { newPin = it.filter { c -> c.isDigit() }.take(6) },
                            label = { Text("New 4–6 Digit PIN") },
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }

                    activeRole != null -> {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f)),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.LockOpen,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.size(22.dp),
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = "Active as ${activeRole.label}",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Text(
                                        text = "You can control Income & Expense entries.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    )
                                }
                            }
                        }
                        OutlinedButton(
                            onClick = {
                                errorText = null
                                showChangePinMode = true
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text("Change Cabinet PIN")
                        }
                    }

                    else -> {
                        Text(
                            text = if (!pinConfigured) {
                                "Create a shared Cabinet PIN on this device. Only President, Secretary & Treasurer can control Income & Expense accounts."
                            } else {
                                "Select your Cabinet seat and enter the Cabinet PIN to manage Income & Expense accounts."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            CommitteeRole.cabinetRoles.forEach { role ->
                                FilterChip(
                                    selected = selectedRole == role,
                                    onClick = { selectedRole = role },
                                    label = { Text(role.label, maxLines = 1) },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                        OutlinedTextField(
                            value = pin,
                            onValueChange = {
                                pin = it.filter { c -> c.isDigit() }.take(6)
                                errorText = null
                            },
                            label = { Text(if (!pinConfigured) "Create 4–6 Digit PIN" else "Cabinet PIN") },
                            leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("cabinet_pin_input"),
                        )
                        if (!pinConfigured) {
                            OutlinedTextField(
                                value = confirmPin,
                                onValueChange = {
                                    confirmPin = it.filter { c -> c.isDigit() }.take(6)
                                    errorText = null
                                },
                                label = { Text("Confirm PIN") },
                                visualTransformation = PasswordVisualTransformation(),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("cabinet_pin_confirm_input"),
                            )
                        }
                    }
                }
                if (errorText != null) {
                    Text(
                        text = errorText!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        },
        confirmButton = {
            when {
                showChangePinMode -> {
                    Button(
                        onClick = {
                            onChangePin(oldPin, newPin) { ok, err ->
                                if (ok) {
                                    onDismiss()
                                } else {
                                    errorText = err
                                }
                            }
                        },
                    ) {
                        Text("Update PIN")
                    }
                }

                activeRole != null -> {
                    Button(
                        onClick = {
                            onLock()
                            onDismiss()
                        },
                        modifier = Modifier.testTag("cabinet_lock_button"),
                    ) {
                        Text("Lock Cabinet")
                    }
                }

                else -> {
                    Button(
                        onClick = {
                            if (!pinConfigured && pin != confirmPin) {
                                errorText = "PINs do not match."
                                return@Button
                            }
                            onUnlock(selectedRole, pin, !pinConfigured) { ok, err ->
                                if (ok) {
                                    onDismiss()
                                } else {
                                    errorText = err
                                }
                            }
                        },
                        modifier = Modifier.testTag("cabinet_unlock_submit_button"),
                    ) {
                        Text(if (!pinConfigured) "Set PIN & Unlock" else "Unlock")
                    }
                }
            }
        },
        dismissButton = {
            TextButton(onClick = {
                if (showChangePinMode) {
                    showChangePinMode = false
                    errorText = null
                } else {
                    onDismiss()
                }
            }) {
                Text(if (showChangePinMode) "Back" else "Close")
            }
        },
    )
}
