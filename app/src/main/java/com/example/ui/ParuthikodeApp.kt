package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.EventNote
import androidx.compose.material.icons.outlined.Leaderboard
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.EventNote
import androidx.compose.material.icons.rounded.Leaderboard
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.CommitteeMemberEntity
import com.example.data.CommitteeRole
import com.example.data.FinanceEntryEntity
import com.example.data.MinutesEntity
import com.example.data.TransactionType
import com.example.data.UnitEventEntity
import com.example.ui.components.AddEditEventDialog
import com.example.ui.components.AddEditFinanceDialog
import com.example.ui.components.AddEditMemberDialog
import com.example.ui.components.CabinetUnlockDialog
import com.example.ui.components.CompleteEventMinutesSheet
import com.example.ui.components.EditAccountRoleDialog
import com.example.ui.components.MinutesEditorSheet
import com.example.ui.components.QuickEditMemberRoleDialog
import com.example.ui.components.QuickWhatsAppConnectDialog
import com.example.ui.components.ScheduleEventSheet
import com.example.ui.components.WhatsAppDispatchSheet
import com.example.ui.screens.AccountsScreen
import com.example.ui.screens.BoardScreen
import com.example.ui.screens.EventsScreen
import com.example.ui.screens.LoginScreen
import com.example.ui.screens.MinutesScreen
import com.example.ui.screens.PublicViewScreen
import com.example.ui.screens.TeamScreen
import kotlinx.coroutines.flow.collectLatest

private data class NavDestination(
    val tab: UnitTab,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
)

private val Destinations = listOf(
    NavDestination(UnitTab.BOARD, R.string.nav_board, Icons.Rounded.Dashboard, Icons.Outlined.Dashboard),
    NavDestination(UnitTab.EVENTS, R.string.nav_events, Icons.Rounded.EventNote, Icons.Outlined.EventNote),
    NavDestination(UnitTab.TEAM, R.string.nav_team, Icons.Rounded.Leaderboard, Icons.Outlined.Leaderboard),
    NavDestination(UnitTab.ACCOUNTS, R.string.nav_accounts, Icons.Rounded.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet),
    NavDestination(UnitTab.MINUTES, R.string.nav_minutes, Icons.Rounded.Description, Icons.Outlined.Description),
)

@Composable
fun ParuthikodeApp(viewModel: UnitViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val dispatchPair by viewModel.lastScheduledDispatch.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    // Modal Dialog / Sheet states
    var showCabinetDialog by remember { mutableStateOf(false) }

    var showMemberDialog by remember { mutableStateOf(false) }
    var editingMember by remember { mutableStateOf<CommitteeMemberEntity?>(null) }
    var initialMemberRole by remember { mutableStateOf(CommitteeRole.MEMBER) }
    var editingRoleMember by remember { mutableStateOf<CommitteeMemberEntity?>(null) }
    var showEditAccountRoleDialog by remember { mutableStateOf(false) }
    var quickWhatsAppMember by remember { mutableStateOf<CommitteeMemberEntity?>(null) }

    var showEventDialog by remember { mutableStateOf(false) }
    var editingEvent by remember { mutableStateOf<UnitEventEntity?>(null) }
    var schedulingEvent by remember { mutableStateOf<UnitEventEntity?>(null) }
    var completingEvent by remember { mutableStateOf<UnitEventEntity?>(null) }
    var manualDispatchPair by remember { mutableStateOf<Pair<UnitEventEntity, List<CommitteeMemberEntity>>?>(null) }

    var showFinanceDialog by remember { mutableStateOf(false) }
    var editingFinanceEntry by remember { mutableStateOf<FinanceEntryEntity?>(null) }
    var initialFinanceType by remember { mutableStateOf(TransactionType.INCOME) }

    var showMinutesSheet by remember { mutableStateOf(false) }
    var editingMinutes by remember { mutableStateOf<MinutesEntity?>(null) }

    LaunchedEffect(Unit) {
        viewModel.messages.collectLatest { msg ->
            when (msg) {
                is UiMessage.Toast -> snackbarHostState.showSnackbar(msg.text)
            }
        }
    }

    var showLoginScreen by remember { mutableStateOf(false) }

    LaunchedEffect(uiState.currentUser) {
        if (uiState.currentUser != null) {
            showLoginScreen = false
        }
    }

    if (uiState.isLoading) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            CircularProgressIndicator()
        }
        return
    }

    if (uiState.currentUser == null) {
        if (showLoginScreen) {
            LoginScreen(
                hasExistingUsers = uiState.hasRegisteredUsers,
                onSignIn = { username, password, onError ->
                    viewModel.signIn(username, password, onError)
                },
                onCreateAccount = { fullName, username, password, role, onError ->
                    viewModel.createAccount(fullName, username, password, role, onError)
                },
                onBackToPublic = { showLoginScreen = false },
            )
        } else {
            Box(modifier = Modifier.fillMaxSize()) {
                PublicViewScreen(
                    uiState = uiState,
                    onLoginClick = { showLoginScreen = true },
                    onToast = { viewModel.emitMessage(it) },
                )
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier.align(Alignment.BottomCenter),
                )
            }
        }
        return
    }

    // Back handler returns to Board tab from secondary tabs
    BackHandler(enabled = uiState.activeTab != UnitTab.BOARD) {
        viewModel.selectTab(UnitTab.BOARD)
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            containerColor = MaterialTheme.colorScheme.background,
            floatingActionButton = {
                when (uiState.activeTab) {
                    UnitTab.EVENTS -> FloatingActionButton(
                        onClick = {
                            editingEvent = null
                            showEventDialog = true
                        },
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.testTag("fab_add_event"),
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "Add upcoming event")
                    }

                    UnitTab.TEAM -> FloatingActionButton(
                        onClick = {
                            editingMember = null
                            initialMemberRole = CommitteeRole.MEMBER
                            showMemberDialog = true
                        },
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.testTag("fab_add_member"),
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "Add committee member")
                    }

                    UnitTab.ACCOUNTS -> if (uiState.isCabinetUnlocked) {
                        FloatingActionButton(
                            onClick = {
                                editingFinanceEntry = null
                                initialFinanceType = TransactionType.INCOME
                                showFinanceDialog = true
                            },
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.testTag("fab_add_finance"),
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "Add income or expense")
                        }
                    }

                    UnitTab.MINUTES -> FloatingActionButton(
                        onClick = {
                            editingMinutes = null
                            showMinutesSheet = true
                        },
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.testTag("fab_add_minutes"),
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "Add meeting minutes")
                    }

                    UnitTab.BOARD -> Unit
                }
            },
            bottomBar = {
                if (!useNavRail) {
                    NavigationBar {
                        Destinations.forEach { dest ->
                            val selected = uiState.activeTab == dest.tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(dest.tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes),
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(dest.labelRes),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                },
                                modifier = Modifier.testTag("nav_${dest.tab.name.lowercase()}"),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useNavRail) {
                    NavigationRail(modifier = Modifier.fillMaxHeight()) {
                        Destinations.forEach { dest ->
                            val selected = uiState.activeTab == dest.tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(dest.tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes),
                                    )
                                },
                                label = { Text(stringResource(dest.labelRes)) },
                                modifier = Modifier.testTag("rail_${dest.tab.name.lowercase()}"),
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    Crossfade(
                        targetState = uiState.activeTab,
                        label = "tab_crossfade",
                        modifier = Modifier
                            .fillMaxHeight()
                            .widthIn(max = 720.dp),
                    ) { tab ->
                        when (tab) {
                            UnitTab.BOARD -> BoardScreen(
                                uiState = uiState,
                                onNavigateTab = { viewModel.selectTab(it) },
                                onCabinetLockClick = { showCabinetDialog = true },
                                onAssignCabinetRole = { role, existing ->
                                    editingMember = existing
                                    initialMemberRole = role
                                    showMemberDialog = true
                                },
                                onUpdateMemberPhoto = { memberId, path ->
                                    viewModel.updateMemberPhoto(memberId, path)
                                },
                                onScheduleEvent = { event -> schedulingEvent = event },
                                onCompleteEvent = { event -> completingEvent = event },
                                onOpenMinutes = { minute ->
                                    editingMinutes = minute
                                    showMinutesSheet = true
                                },
                                onAddUpcomingEvent = {
                                    editingEvent = null
                                    showEventDialog = true
                                },
                                onEditAccountRole = { showEditAccountRoleDialog = true },
                                onSignOut = { viewModel.signOut() },
                                onToast = { viewModel.emitMessage(it) },
                            )

                            UnitTab.EVENTS -> EventsScreen(
                                uiState = uiState,
                                onAddEvent = {
                                    editingEvent = null
                                    showEventDialog = true
                                },
                                onEditEvent = { event ->
                                    editingEvent = event
                                    showEventDialog = true
                                },
                                onScheduleEvent = { event -> schedulingEvent = event },
                                onNotifyTeam = { event, members ->
                                    manualDispatchPair = event to members
                                },
                                onCompleteEvent = { event -> completingEvent = event },
                                onViewMinutesTab = { viewModel.selectTab(UnitTab.MINUTES) },
                            )

                            UnitTab.TEAM -> TeamScreen(
                                uiState = uiState,
                                onAddMember = {
                                    editingMember = null
                                    initialMemberRole = CommitteeRole.MEMBER
                                    showMemberDialog = true
                                },
                                onEditMember = { member ->
                                    editingMember = member
                                    initialMemberRole = member.committeeRole
                                    showMemberDialog = true
                                },
                                onEditMemberRole = { member ->
                                    editingRoleMember = member
                                },
                                onUpdateMemberPhoto = { memberId, path ->
                                    viewModel.updateMemberPhoto(memberId, path)
                                },
                                onConnectWhatsApp = { member -> quickWhatsAppMember = member },
                                onToast = { viewModel.emitMessage(it) },
                            )

                            UnitTab.ACCOUNTS -> AccountsScreen(
                                uiState = uiState,
                                onUnlockCabinetClick = { showCabinetDialog = true },
                                onAddTransaction = { type ->
                                    editingFinanceEntry = null
                                    initialFinanceType = type
                                    showFinanceDialog = true
                                },
                                onEditTransaction = { entry ->
                                    editingFinanceEntry = entry
                                    initialFinanceType = entry.transactionType
                                    showFinanceDialog = true
                                },
                            )

                            UnitTab.MINUTES -> MinutesScreen(
                                uiState = uiState,
                                onAddStandaloneMinutes = {
                                    editingMinutes = null
                                    showMinutesSheet = true
                                },
                                onOpenMinutes = { minute ->
                                    editingMinutes = minute
                                    showMinutesSheet = true
                                },
                            )
                        }
                    }
                }
            }
        }
    }

    // Active Modals & Sheets
    if (showCabinetDialog) {
        CabinetUnlockDialog(
            pinConfigured = uiState.settings.pinConfigured,
            activeRole = uiState.activeCabinetRole,
            onUnlock = { role, pin, isNew, onResult ->
                viewModel.unlockCabinet(role, pin, isNew, onResult)
            },
            onChangePin = { oldPin, newPin, onResult ->
                viewModel.changeCabinetPin(oldPin, newPin, onResult)
            },
            onLock = { viewModel.lockCabinet() },
            onDismiss = { showCabinetDialog = false },
        )
    }

    if (showMemberDialog) {
        AddEditMemberDialog(
            existingMember = editingMember,
            initialRole = initialMemberRole,
            onSave = { name, whatsapp, photoPath, team, role, customRoleLabel ->
                viewModel.saveMember(
                    existingId = editingMember?.id,
                    name = name,
                    whatsappNumber = whatsapp,
                    photoPath = photoPath,
                    teamName = team,
                    role = role,
                    customRoleLabel = customRoleLabel,
                )
                showMemberDialog = false
            },
            onDelete = editingMember?.let { member ->
                {
                    viewModel.deleteMember(member.id)
                    showMemberDialog = false
                }
            },
            onDismiss = { showMemberDialog = false },
        )
    }

    editingRoleMember?.let { member ->
        QuickEditMemberRoleDialog(
            member = member,
            onSave = { role, customRoleLabel ->
                viewModel.updateMemberRole(member.id, role, customRoleLabel)
                editingRoleMember = null
            },
            onDismiss = { editingRoleMember = null },
        )
    }

    if (showEditAccountRoleDialog) {
        uiState.currentUser?.let { user ->
            EditAccountRoleDialog(
                user = user,
                onSave = { fullName, role, customRoleLabel ->
                    viewModel.updateCurrentUserProfile(fullName, role, customRoleLabel)
                    showEditAccountRoleDialog = false
                },
                onDismiss = { showEditAccountRoleDialog = false },
            )
        }
    }

    quickWhatsAppMember?.let { member ->
        QuickWhatsAppConnectDialog(
            member = member,
            onSave = { phone ->
                viewModel.updateMemberWhatsApp(member.id, phone)
                quickWhatsAppMember = null
            },
            onDismiss = { quickWhatsAppMember = null },
        )
    }

    if (showEventDialog) {
        AddEditEventDialog(
            existingEvent = editingEvent,
            onSave = { title, desc, date, time, venue ->
                viewModel.saveEvent(editingEvent?.id, title, desc, date, time, venue)
                showEventDialog = false
            },
            onDelete = editingEvent?.let { event ->
                {
                    viewModel.deleteEvent(event.id)
                    showEventDialog = false
                }
            },
            onDismiss = { showEventDialog = false },
        )
    }

    schedulingEvent?.let { event ->
        ScheduleEventSheet(
            event = event,
            allMembers = uiState.members,
            onSchedule = { team, memberIds ->
                viewModel.scheduleEvent(event.id, team, memberIds, openDispatchSheetAfter = true)
                schedulingEvent = null
            },
            onDismiss = { schedulingEvent = null },
        )
    }

    val activeDispatch = dispatchPair ?: manualDispatchPair
    activeDispatch?.let { (event, members) ->
        WhatsAppDispatchSheet(
            event = event,
            assignedMembers = members,
            onToast = { viewModel.emitMessage(it) },
            onDismiss = {
                viewModel.dismissDispatchSheet()
                manualDispatchPair = null
            },
        )
    }

    completingEvent?.let { event ->
        CompleteEventMinutesSheet(
            event = event,
            allMembers = uiState.members,
            onComplete = { summary, decisions, attendanceRequired, presentIds ->
                viewModel.completeEventAndRecordMinutes(
                    eventId = event.id,
                    summaryNotes = summary,
                    decisions = decisions,
                    attendanceRequired = attendanceRequired,
                    presentMemberIds = presentIds,
                )
                completingEvent = null
            },
            onDismiss = { completingEvent = null },
        )
    }

    if (showFinanceDialog) {
        AddEditFinanceDialog(
            existingEntry = editingFinanceEntry,
            initialType = initialFinanceType,
            onSave = { title, type, category, amount, dateText, notes ->
                viewModel.saveFinanceEntry(
                    existingId = editingFinanceEntry?.id,
                    title = title,
                    type = type,
                    category = category,
                    amount = amount,
                    dateText = dateText,
                    notes = notes,
                )
            },
            onDelete = editingFinanceEntry?.let { entry ->
                {
                    viewModel.deleteFinanceEntry(entry.id)
                    showFinanceDialog = false
                }
            },
            onDismiss = { showFinanceDialog = false },
        )
    }

    if (showMinutesSheet) {
        MinutesEditorSheet(
            existing = editingMinutes,
            allMembers = uiState.members,
            onSave = { title, dateText, venue, team, summary, decisions, attReq, presentIds ->
                val current = editingMinutes
                if (current == null) {
                    viewModel.saveStandaloneMinutes(
                        title = title,
                        dateText = dateText,
                        venue = venue,
                        teamSummary = team,
                        summaryNotes = summary,
                        decisions = decisions,
                        attendanceRequired = attReq,
                        presentMemberIds = presentIds,
                    )
                } else {
                    viewModel.updateMinutes(
                        current.copy(
                            title = title,
                            dateText = dateText,
                            venue = venue,
                            teamSummary = team,
                            summaryNotes = summary,
                            decisions = decisions,
                            attendanceRequired = attReq,
                            presentMemberIdsCsv = presentIds.sorted().joinToString(","),
                        ),
                    )
                }
                showMinutesSheet = false
            },
            onDelete = editingMinutes?.let { minute ->
                {
                    viewModel.deleteMinutes(minute.id)
                    showMinutesSheet = false
                }
            },
            onDismiss = { showMinutesSheet = false },
        )
    }
}
