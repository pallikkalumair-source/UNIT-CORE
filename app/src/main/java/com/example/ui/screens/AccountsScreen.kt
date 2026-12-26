package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.FinanceEntryEntity
import com.example.data.TransactionType
import com.example.ui.UnitUiState
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.IncomeExpenseComparisonChart
import com.example.ui.theme.UnitTheme
import com.example.util.WhatsAppHelper

private enum class AccountsFilter(val label: String) {
    ALL("All"),
    INCOME("Income"),
    EXPENSE("Expense"),
}

@Composable
fun AccountsScreen(
    uiState: UnitUiState,
    onUnlockCabinetClick: () -> Unit,
    onAddTransaction: (TransactionType) -> Unit,
    onEditTransaction: (FinanceEntryEntity) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val ext = UnitTheme.extended
    var filter by remember { mutableStateOf(AccountsFilter.ALL) }

    val filteredEntries = remember(uiState.financeEntries, filter) {
        when (filter) {
            AccountsFilter.ALL -> uiState.financeEntries
            AccountsFilter.INCOME -> uiState.financeEntries.filter { it.transactionType == TransactionType.INCOME }
            AccountsFilter.EXPENSE -> uiState.financeEntries.filter { it.transactionType == TransactionType.EXPENSE }
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.accounts_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = stringResource(R.string.accounts_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(
                    onClick = {
                        val summary = WhatsAppHelper.buildFinanceSummaryMessage(
                            totalIncome = uiState.totalIncome,
                            totalExpense = uiState.totalExpense,
                            balance = uiState.netBalance,
                            entries = uiState.financeEntries,
                        )
                        WhatsAppHelper.shareMessage(context, summary, "Share Accounts Summary")
                    },
                    modifier = Modifier.testTag("share_accounts_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Share,
                        contentDescription = "Share accounts summary via WhatsApp",
                        tint = ext.whatsapp,
                    )
                }
            }
        }

        // Balance Hero Summary Card
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 2.dp,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Column {
                        Text(
                            text = stringResource(R.string.balance_label),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = WhatsAppHelper.formatCurrency(uiState.netBalance),
                            style = MaterialTheme.typography.displayMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (uiState.netBalance >= 0) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                ext.expense
                            },
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = ext.incomeContainer.copy(alpha = 0.85f),
                            modifier = Modifier.weight(1f),
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Rounded.ArrowDownward,
                                        contentDescription = null,
                                        tint = ext.income,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "Income",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ext.income,
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = WhatsAppHelper.formatCurrency(uiState.totalIncome),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = ext.income,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = ext.expenseContainer.copy(alpha = 0.85f),
                            modifier = Modifier.weight(1f),
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Rounded.ArrowUpward,
                                        contentDescription = null,
                                        tint = ext.expense,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "Expense",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ext.expense,
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = WhatsAppHelper.formatCurrency(uiState.totalExpense),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = ext.expense,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }

                    IncomeExpenseComparisonChart(
                        totalIncome = uiState.totalIncome,
                        totalExpense = uiState.totalExpense,
                    )
                }
            }
        }

        // Cabinet Control Banner (STRICT access control)
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = if (uiState.isCabinetUnlocked) {
                    MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.75f)
                } else {
                    MaterialTheme.colorScheme.surfaceContainerLow
                },
                border = BorderStroke(
                    1.dp,
                    if (uiState.isCabinetUnlocked) {
                        MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f)
                    } else {
                        MaterialTheme.colorScheme.outlineVariant
                    },
                ),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = if (uiState.isCabinetUnlocked) {
                                Icons.Rounded.LockOpen
                            } else {
                                Icons.Rounded.Lock
                            },
                            contentDescription = null,
                            tint = if (uiState.isCabinetUnlocked) {
                                MaterialTheme.colorScheme.secondary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (uiState.isCabinetUnlocked) {
                                    "Cabinet Unlocked • ${uiState.activeCabinetRole?.label}"
                                } else {
                                    "Cabinet Board Only Control"
                                },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = if (uiState.isCabinetUnlocked) {
                                    "You can add, edit, or delete income & expense records."
                                } else {
                                    stringResource(R.string.cabinet_only_notice)
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    if (uiState.isCabinetUnlocked) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Button(
                                onClick = { onAddTransaction(TransactionType.INCOME) },
                                colors = ButtonDefaults.buttonColors(containerColor = ext.income),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("add_income_button"),
                            ) {
                                Text("+ Income")
                            }
                            Button(
                                onClick = { onAddTransaction(TransactionType.EXPENSE) },
                                colors = ButtonDefaults.buttonColors(containerColor = ext.expense),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("add_expense_button"),
                            ) {
                                Text("+ Expense")
                            }
                        }
                    } else {
                        OutlinedButton(
                            onClick = onUnlockCabinetClick,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("accounts_unlock_cabinet_button"),
                        ) {
                            Text("Unlock as President / Secretary / Treasurer")
                        }
                    }
                }
            }
        }

        // Filter Chips
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                AccountsFilter.entries.forEach { item ->
                    FilterChip(
                        selected = filter == item,
                        onClick = { filter = item },
                        label = { Text(item.label, maxLines = 1) },
                    )
                }
            }
        }

        if (filteredEntries.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.AccountBalanceWallet,
                    title = "No Transactions Recorded",
                    subtitle = if (uiState.isCabinetUnlocked) {
                        "Tap + Income or + Expense above to record your first entry."
                    } else {
                        "Unlock Cabinet Board to record income and expense entries."
                    },
                )
            }
        } else {
            items(filteredEntries, key = { it.id }) { entry ->
                FinanceEntryCard(
                    entry = entry,
                    canEdit = uiState.isCabinetUnlocked,
                    onClick = {
                        if (uiState.isCabinetUnlocked) {
                            onEditTransaction(entry)
                        } else {
                            onUnlockCabinetClick()
                        }
                    },
                )
            }
        }

        item { Spacer(modifier = Modifier.height(84.dp)) }
    }
}

@Composable
private fun FinanceEntryCard(
    entry: FinanceEntryEntity,
    canEdit: Boolean,
    onClick: () -> Unit,
) {
    val ext = UnitTheme.extended
    val isIncome = entry.transactionType == TransactionType.INCOME
    val accentColor = if (isIncome) ext.income else ext.expense
    val containerColor = if (isIncome) ext.incomeContainer else ext.expenseContainer

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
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
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(containerColor),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (isIncome) Icons.Rounded.ArrowDownward else Icons.Rounded.ArrowUpward,
                    contentDescription = entry.transactionType.label,
                    tint = accentColor,
                    modifier = Modifier.size(20.dp),
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = entry.title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${entry.category} • ${entry.dateText}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = buildString {
                        append("By ${entry.recorderRole.label}")
                        if (entry.recordedByName.isNotBlank() && entry.recordedByName != entry.recorderRole.label) {
                            append(" (${entry.recordedByName})")
                        }
                        if (!canEdit) append(" • Read-only")
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = (if (isIncome) "+" else "-") + WhatsAppHelper.formatCurrency(entry.amount),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = accentColor,
            )
        }
    }
}
