package com.evenledger.app.ui.screens

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.CurrencyExchange
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Handshake
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.TableChart
import androidx.compose.material.icons.outlined.Unarchive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil3.compose.AsyncImage
import com.evenledger.app.domain.format.MoneyFormatter
import com.evenledger.app.domain.model.CurrencyCatalog
import com.evenledger.app.domain.model.DebtTransfer
import com.evenledger.app.domain.model.Expense
import com.evenledger.app.domain.model.ExpenseCategory
import com.evenledger.app.domain.model.GroupLedgerSummary
import com.evenledger.app.domain.model.Member
import com.evenledger.app.domain.model.Settlement
import com.evenledger.app.ui.components.CategoryBreakdownChart
import com.evenledger.app.ui.components.CurrencyPickerSheet
import com.evenledger.app.ui.components.EmptyStateCard
import com.evenledger.app.ui.components.GlassFilterPill
import com.evenledger.app.ui.components.GlassSearchBar
import com.evenledger.app.ui.components.GroupIconBadge
import com.evenledger.app.ui.components.MemberAvatar
import com.evenledger.app.ui.components.NetBalanceBadge
import com.evenledger.app.ui.components.categoryIcon
import com.evenledger.app.ui.theme.GlassCard
import com.evenledger.app.ui.theme.GlassGradientButton
import com.evenledger.app.ui.theme.LocalGlassTokens
import com.evenledger.app.ui.theme.LocalLedgerColors
import com.evenledger.app.ui.theme.tabular
import com.evenledger.app.ui.viewmodel.GroupDetailTab
import com.evenledger.app.ui.viewmodel.GroupDetailUiState
import java.io.File
import java.time.LocalDate
import java.time.format.DateTimeFormatter

private val shortDateFormatter = DateTimeFormatter.ofPattern("dd MMM yyyy")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GroupDetailScreen(
    uiState: GroupDetailUiState,
    showBackNavigation: Boolean,
    onNavigateBack: () -> Unit,
    onSelectTab: (GroupDetailTab) -> Unit,
    onSearchChange: (String) -> Unit,
    onCategoryFilterChange: (ExpenseCategory?) -> Unit,
    onToggleSimplifyDebts: (Boolean) -> Unit,
    onOpenAddExpense: (Long) -> Unit,
    onOpenEditExpense: (groupId: Long, expenseId: Long) -> Unit,
    onDeleteExpense: (Long) -> Unit,
    onRecordSettlement: (fromId: Long, toId: Long, amountBaseMinor: Long, dateEpochDay: Long, note: String) -> Unit,
    onDeleteSettlement: (Long) -> Unit,
    onSaveFxRate: (currencyCode: String, rawRate: String) -> Unit,
    onEditGroup: (GroupLedgerSummary) -> Unit,
    onArchiveGroup: (groupId: Long, archived: Boolean) -> Unit,
    onDeleteGroup: (Long) -> Unit,
    onExportCsv: (android.content.Context, android.net.Uri) -> Unit,
    onExportPdf: (android.content.Context, android.net.Uri) -> Unit,
    onShareSummaryText: () -> String?,
    onClearStatusMessage: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.statusMessage) {
        val msg = uiState.statusMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            onClearStatusMessage()
        }
    }

    var showOverflowMenu by remember { mutableStateOf(false) }
    var inspectedExpense by remember { mutableStateOf<Expense?>(null) }
    var settlePrefill by remember { mutableStateOf<DebtTransfer?>(null) }
    var showCustomSettleDialog by remember { mutableStateOf(false) }
    var showDeleteGroupConfirm by remember { mutableStateOf(false) }
    var fxEditTarget by remember { mutableStateOf<Pair<String, String>?>(null) }
    var showAddFxCurrencyPicker by remember { mutableStateOf(false) }

    val csvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) onExportCsv(context, uri)
    }

    val pdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri != null) onExportPdf(context, uri)
    }

    val summary = uiState.summary

    Scaffold(
        modifier = modifier,
        containerColor = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onBackground,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                navigationIcon = {
                    if (showBackNavigation) {
                        IconButton(onClick = onNavigateBack) {
                            Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
                        }
                    }
                },
                title = {
                    if (summary != null) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            GroupIconBadge(icon = summary.group.icon, size = 36.dp)
                            Column {
                                Text(
                                    text = summary.group.name,
                                    style = MaterialTheme.typography.titleLarge,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${summary.members.count { !it.isArchived }} members • ${summary.group.baseCurrencyCode}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    } else {
                        Text("Group Ledger")
                    }
                },
                actions = {
                    if (summary != null) {
                        IconButton(onClick = { onEditGroup(summary) }) {
                            Icon(Icons.Outlined.Edit, contentDescription = "Edit group")
                        }
                        Box {
                            IconButton(onClick = { showOverflowMenu = true }) {
                                Icon(Icons.Outlined.MoreVert, contentDescription = "More options")
                            }
                            DropdownMenu(
                                expanded = showOverflowMenu,
                                onDismissRequest = { showOverflowMenu = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Share Text Summary") },
                                    leadingIcon = { Icon(Icons.Outlined.Share, contentDescription = null) },
                                    onClick = {
                                        showOverflowMenu = false
                                        val text = onShareSummaryText()
                                        if (text != null) {
                                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                                type = "text/plain"
                                                putExtra(Intent.EXTRA_TEXT, text)
                                            }
                                            context.startActivity(Intent.createChooser(sendIntent, "Share Group Summary"))
                                        }
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Export PDF Report") },
                                    leadingIcon = { Icon(Icons.Outlined.PictureAsPdf, contentDescription = null) },
                                    onClick = {
                                        showOverflowMenu = false
                                        val safeName = summary.group.name.replace(Regex("[^A-Za-z0-9_-]"), "_")
                                        pdfLauncher.launch("${safeName}_EvenLedger_Report.pdf")
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Export CSV Ledger") },
                                    leadingIcon = { Icon(Icons.Outlined.TableChart, contentDescription = null) },
                                    onClick = {
                                        showOverflowMenu = false
                                        val safeName = summary.group.name.replace(Regex("[^A-Za-z0-9_-]"), "_")
                                        csvLauncher.launch("${safeName}_EvenLedger.csv")
                                    }
                                )
                                HorizontalDivider()
                                DropdownMenuItem(
                                    text = {
                                        Text(if (summary.group.isArchived) "Unarchive Group" else "Archive Group")
                                    },
                                    leadingIcon = {
                                        Icon(
                                            if (summary.group.isArchived) Icons.Outlined.Unarchive else Icons.Outlined.Archive,
                                            contentDescription = null
                                        )
                                    },
                                    onClick = {
                                        showOverflowMenu = false
                                        onArchiveGroup(summary.group.id, !summary.group.isArchived)
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Delete Group", color = MaterialTheme.colorScheme.error) },
                                    leadingIcon = {
                                        Icon(
                                            Icons.Outlined.Delete,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    },
                                    onClick = {
                                        showOverflowMenu = false
                                        showDeleteGroupConfirm = true
                                    }
                                )
                            }
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent
                )
            )
        },
        floatingActionButton = {
            if (summary != null) {
                GlassGradientButton(
                    onClick = { onOpenAddExpense(summary.group.id) },
                    modifier = Modifier.semantics { contentDescription = "Add Expense" }
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text("Add Expense", maxLines = 1)
                    }
                }
            }
        }
    ) { innerPadding ->
        when {
            uiState.isLoading -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }

            summary == null -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    EmptyStateCard(
                        icon = Icons.AutoMirrored.Outlined.ReceiptLong,
                        title = "Select a group",
                        subtitle = "Choose a group from the left panel or create a new shared ledger."
                    )
                }
            }

            else -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    GroupSummaryBanner(summary = summary)

                    val tokens = LocalGlassTokens.current
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp)
                            .clip(RoundedCornerShape(50))
                            .background(tokens.secondaryChipFill)
                            .border(1.dp, tokens.secondaryChipBorder, RoundedCornerShape(50))
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        GroupDetailTab.entries.forEach { tab ->
                            val selected = uiState.selectedTab == tab
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(50))
                                    .then(
                                        if (selected) Modifier
                                            .background(
                                                Brush.verticalGradient(
                                                    listOf(
                                                        MaterialTheme.colorScheme.primaryContainer.copy(
                                                            alpha = if (tokens.isDark) 0.85f else 0.94f
                                                        ),
                                                        MaterialTheme.colorScheme.primaryContainer.copy(
                                                            alpha = if (tokens.isDark) 0.65f else 0.78f
                                                        )
                                                    )
                                                )
                                            )
                                            .border(
                                                1.dp,
                                                MaterialTheme.colorScheme.primary.copy(alpha = 0.55f),
                                                RoundedCornerShape(50)
                                            )
                                        else Modifier
                                    )
                                    .clickable { onSelectTab(tab) }
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = tab.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    AnimatedContent(
                        targetState = uiState.selectedTab,
                        label = "groupTabTransition",
                        modifier = Modifier.weight(1f)
                    ) { activeTab ->
                        when (activeTab) {
                            GroupDetailTab.EXPENSES -> ExpensesTabContent(
                                summary = summary,
                                filteredExpenses = uiState.filteredExpenses,
                                searchQuery = uiState.searchQuery,
                                categoryFilter = uiState.selectedCategoryFilter,
                                onSearchChange = onSearchChange,
                                onCategoryFilterChange = onCategoryFilterChange,
                                onAddExpense = { onOpenAddExpense(summary.group.id) },
                                onClickExpense = { inspectedExpense = it }
                            )

                            GroupDetailTab.BALANCES -> BalancesTabContent(
                                summary = summary,
                                onToggleSimplifyDebts = onToggleSimplifyDebts,
                                onSettleTransfer = { transfer -> settlePrefill = transfer },
                                onOpenCustomSettle = { showCustomSettleDialog = true },
                                onDeleteSettlement = onDeleteSettlement
                            )

                            GroupDetailTab.INSIGHTS -> InsightsAndFxTabContent(
                                summary = summary,
                                onEditFx = { code, currentRate -> fxEditTarget = code to currentRate },
                                onAddFxCurrency = { showAddFxCurrencyPicker = true }
                            )
                        }
                    }
                }
            }
        }
    }

    if (inspectedExpense != null && summary != null) {
        ExpenseDetailDialog(
            expense = inspectedExpense!!,
            summary = summary,
            onDismiss = { inspectedExpense = null },
            onEdit = {
                val expId = inspectedExpense!!.id
                inspectedExpense = null
                onOpenEditExpense(summary.group.id, expId)
            },
            onDelete = {
                val expId = inspectedExpense!!.id
                inspectedExpense = null
                onDeleteExpense(expId)
            }
        )
    }

    if ((settlePrefill != null || showCustomSettleDialog) && summary != null) {
        SettleUpDialog(
            summary = summary,
            prefill = settlePrefill,
            onDismiss = {
                settlePrefill = null
                showCustomSettleDialog = false
            },
            onConfirm = { fromId, toId, amountMinor, note ->
                onRecordSettlement(fromId, toId, amountMinor, LocalDate.now().toEpochDay(), note)
                settlePrefill = null
                showCustomSettleDialog = false
            }
        )
    }

    if (fxEditTarget != null && summary != null) {
        EditFxRateDialog(
            baseCurrencyCode = summary.group.baseCurrencyCode,
            foreignCurrencyCode = fxEditTarget!!.first,
            initialRate = fxEditTarget!!.second,
            onDismiss = { fxEditTarget = null },
            onSave = { code, rate ->
                onSaveFxRate(code, rate)
                fxEditTarget = null
            }
        )
    }

    if (showAddFxCurrencyPicker && summary != null) {
        CurrencyPickerSheet(
            selectedCode = summary.group.baseCurrencyCode,
            onSelect = { spec ->
                if (!spec.code.equals(summary.group.baseCurrencyCode, ignoreCase = true)) {
                    val existing = summary.fxRates.firstOrNull { it.currencyCode == spec.code }
                    val initial = existing?.let { MoneyFormatter.formatFxRate(it.rateToBaseScaled) } ?: "1.00"
                    fxEditTarget = spec.code to initial
                }
            },
            onDismiss = { showAddFxCurrencyPicker = false }
        )
    }

    if (showDeleteGroupConfirm && summary != null) {
        AlertDialog(
            onDismissRequest = { showDeleteGroupConfirm = false },
            title = { Text("Delete '${summary.group.name}'?") },
            text = { Text("This permanently deletes all expenses, settlements, and attached receipt images in this group.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteGroupConfirm = false
                        onDeleteGroup(summary.group.id)
                    }
                ) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteGroupConfirm = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun GroupSummaryBanner(summary: GroupLedgerSummary) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        GlassCard(
            modifier = Modifier.weight(1f),
            shape = RoundedCornerShape(18.dp),
            elevated = true
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    text = "Total Group Spend",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = MoneyFormatter.formatMinor(
                        summary.totalGroupSpendBaseMinor,
                        summary.group.baseCurrencyCode
                    ),
                    style = MaterialTheme.typography.titleLarge.tabular(),
                    fontWeight = FontWeight.Bold
                )
            }
        }
        NetBalanceBadge(
            netMinor = summary.selfNetBalanceBaseMinor,
            currencyCode = summary.group.baseCurrencyCode
        )
    }
}

@Composable
private fun ExpensesTabContent(
    summary: GroupLedgerSummary,
    filteredExpenses: List<Expense>,
    searchQuery: String,
    categoryFilter: ExpenseCategory?,
    onSearchChange: (String) -> Unit,
    onCategoryFilterChange: (ExpenseCategory?) -> Unit,
    onAddExpense: () -> Unit,
    onClickExpense: (Expense) -> Unit
) {
    val memberById = remember(summary.members) { summary.members.associateBy { it.id } }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (summary.expenses.isNotEmpty()) {
            item(key = "expense_search") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    GlassSearchBar(
                        query = searchQuery,
                        placeholder = "Search expenses or notes...",
                        onQueryChange = onSearchChange
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        GlassFilterPill(
                            text = "All",
                            selected = categoryFilter == null,
                            onClick = { onCategoryFilterChange(null) }
                        )
                        ExpenseCategory.entries.forEach { cat ->
                            GlassFilterPill(
                                text = cat.label,
                                selected = categoryFilter == cat,
                                onClick = {
                                    onCategoryFilterChange(if (categoryFilter == cat) null else cat)
                                }
                            )
                        }
                    }
                }
            }
        }

        if (summary.expenses.isEmpty()) {
            item(key = "no_expenses") {
                EmptyStateCard(
                    icon = Icons.AutoMirrored.Outlined.ReceiptLong,
                    title = "No expenses yet",
                    subtitle = "Log your first bill, ticket, or shared grocery run. Split equally, by exact amounts, percentages, shares, or itemized dishes.",
                    primaryAction = {
                        Button(onClick = onAddExpense) {
                            Icon(Icons.Outlined.Add, contentDescription = null)
                            Spacer(modifier = Modifier.size(6.dp))
                            Text("Add Expense")
                        }
                    }
                )
            }
        } else if (filteredExpenses.isEmpty()) {
            item(key = "no_matching_expenses") {
                EmptyStateCard(
                    icon = Icons.Outlined.Search,
                    title = "No matching expenses",
                    subtitle = "Adjust your search or category filter.",
                    primaryAction = {
                        OutlinedButton(onClick = {
                            onSearchChange("")
                            onCategoryFilterChange(null)
                        }) {
                            Text("Reset Filters")
                        }
                    }
                )
            }
        } else {
            items(filteredExpenses, key = { it.id }) { expense ->
                ExpenseCard(
                    expense = expense,
                    baseCurrencyCode = summary.group.baseCurrencyCode,
                    memberById = memberById,
                    onClick = { onClickExpense(expense) }
                )
            }
        }
    }
}

@Composable
private fun ExpenseCard(
    expense: Expense,
    baseCurrencyCode: String,
    memberById: Map<Long, Member>,
    onClick: () -> Unit
) {
    val ledgerColors = LocalLedgerColors.current
    val dateLabel = remember(expense.expenseDateEpochDay) {
        LocalDate.ofEpochDay(expense.expenseDateEpochDay).format(shortDateFormatter)
    }
    val paidLabel = remember(expense.payers, memberById) {
        if (expense.payers.size == 1) {
            val name = memberById[expense.payers.first().memberId]?.name ?: "Someone"
            "Paid by $name"
        } else {
            "Paid by ${expense.payers.size} people"
        }
    }
    val selfMember = memberById.values.firstOrNull { it.isSelf }
    val selfDelta = if (selfMember != null) {
        val paid = expense.payers.firstOrNull { it.memberId == selfMember.id }?.paidBaseMinor ?: 0L
        val owed = expense.splits.firstOrNull { it.memberId == selfMember.id }?.owedBaseMinor ?: 0L
        paid - owed
    } else 0L

    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            val tokens = LocalGlassTokens.current
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.85f))
                    .border(1.dp, tokens.borderBrush, RoundedCornerShape(13.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = categoryIcon(expense.category),
                    contentDescription = expense.category.label,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(22.dp)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = expense.title,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (!expense.receiptPath.isNullOrBlank()) {
                        Icon(
                            imageVector = Icons.Outlined.Image,
                            contentDescription = "Receipt attached",
                            modifier = Modifier.size(15.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                Text(
                    text = "$dateLabel • $paidLabel • ${expense.splitMode.name.lowercase()}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = MoneyFormatter.formatMinor(expense.baseAmountMinor, baseCurrencyCode),
                    style = MaterialTheme.typography.titleMedium.tabular(),
                    fontWeight = FontWeight.Bold
                )
                if (!expense.currencyCode.equals(baseCurrencyCode, ignoreCase = true)) {
                    Text(
                        text = MoneyFormatter.formatMinor(expense.originalAmountMinor, expense.currencyCode),
                        style = MaterialTheme.typography.labelSmall.tabular(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else if (selfDelta != 0L) {
                    Text(
                        text = if (selfDelta > 0L) {
                            "lent ${MoneyFormatter.formatMinor(selfDelta, baseCurrencyCode)}"
                        } else {
                            "owed ${MoneyFormatter.formatMinor(-selfDelta, baseCurrencyCode)}"
                        },
                        style = MaterialTheme.typography.labelSmall.tabular(),
                        color = if (selfDelta > 0L) ledgerColors.owedToYou else ledgerColors.youOwe
                    )
                }
            }
        }
    }
}

@Composable
private fun BalancesTabContent(
    summary: GroupLedgerSummary,
    onToggleSimplifyDebts: (Boolean) -> Unit,
    onSettleTransfer: (DebtTransfer) -> Unit,
    onOpenCustomSettle: () -> Unit,
    onDeleteSettlement: (Long) -> Unit
) {
    val ledgerColors = LocalLedgerColors.current
    val baseCode = summary.group.baseCurrencyCode
    val transfers = if (summary.group.simplifyDebts) {
        summary.simplifiedTransfers
    } else {
        summary.directTransfers
    }
    val memberById = remember(summary.members) { summary.members.associateBy { it.id } }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "simplify_toggle") {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Simplify group debts",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = if (summary.group.simplifyDebts) {
                                "Minimizes total transfers across members"
                            } else {
                                "Showing direct pairwise debts"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = summary.group.simplifyDebts,
                        onCheckedChange = onToggleSimplifyDebts
                    )
                }
            }
        }

        item(key = "transfers_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Suggested Transfers",
                    style = MaterialTheme.typography.titleMedium
                )
                TextButton(onClick = onOpenCustomSettle) {
                    Icon(Icons.Outlined.Handshake, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.size(6.dp))
                    Text("Log Payment")
                }
            }
        }

        if (transfers.isEmpty()) {
            item(key = "all_settled") {
                EmptyStateCard(
                    icon = Icons.Outlined.CheckCircle,
                    title = "Everyone is settled up",
                    subtitle = "No transfers are needed in this group right now."
                )
            }
        } else {
            items(
                transfers,
                key = { "${it.fromMember.id}-${it.toMember.id}-${it.amountBaseMinor}" }
            ) { transfer ->
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    elevated = true
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        MemberAvatar(transfer.fromMember.name, transfer.fromMember.colorIndex, size = 34.dp)
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                            contentDescription = "owes",
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        MemberAvatar(transfer.toMember.name, transfer.toMember.colorIndex, size = 34.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${transfer.fromMember.name} → ${transfer.toMember.name}",
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = MoneyFormatter.formatMinor(transfer.amountBaseMinor, baseCode),
                                style = MaterialTheme.typography.titleMedium.tabular(),
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Button(onClick = { onSettleTransfer(transfer) }) {
                            Text("Settle")
                        }
                    }
                }
            }
        }

        item(key = "member_balances_header") {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Member Balances",
                style = MaterialTheme.typography.titleMedium
            )
        }

        items(summary.balances, key = { it.member.id }) { bal ->
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    MemberAvatar(bal.member.name, bal.member.colorIndex, size = 40.dp)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (bal.member.isSelf) "${bal.member.name} (You)" else bal.member.name,
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = "Paid ${MoneyFormatter.formatMinor(bal.totalPaidBaseMinor, baseCode)} • Share ${
                                MoneyFormatter.formatMinor(bal.totalOwedBaseMinor, baseCode)
                            }",
                            style = MaterialTheme.typography.bodySmall.tabular(),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    val color = when {
                        bal.netBalanceBaseMinor > 0L -> ledgerColors.owedToYou
                        bal.netBalanceBaseMinor < 0L -> ledgerColors.youOwe
                        else -> ledgerColors.settled
                    }
                    Text(
                        text = MoneyFormatter.formatMinor(bal.netBalanceBaseMinor, baseCode, showPlusSign = true),
                        style = MaterialTheme.typography.titleMedium.tabular(),
                        fontWeight = FontWeight.Bold,
                        color = color
                    )
                }
            }
        }

        if (summary.settlements.isNotEmpty()) {
            item(key = "settlements_header") {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Recorded Settlements (${summary.settlements.size})",
                    style = MaterialTheme.typography.titleMedium
                )
            }
            items(summary.settlements, key = { "settle_${it.id}" }) { settlement ->
                SettlementRowCard(
                    settlement = settlement,
                    baseCode = baseCode,
                    memberById = memberById,
                    onDelete = { onDeleteSettlement(settlement.id) }
                )
            }
        }
    }
}

@Composable
private fun SettlementRowCard(
    settlement: Settlement,
    baseCode: String,
    memberById: Map<Long, Member>,
    onDelete: () -> Unit
) {
    val fromName = memberById[settlement.fromMemberId]?.name ?: "Member"
    val toName = memberById[settlement.toMemberId]?.name ?: "Member"
    val dateStr = LocalDate.ofEpochDay(settlement.settledDateEpochDay).format(shortDateFormatter)

    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "$fromName paid $toName",
                    style = MaterialTheme.typography.titleSmall
                )
                Text(
                    text = buildString {
                        append(dateStr)
                        if (settlement.note.isNotBlank()) append(" • ${settlement.note}")
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = MoneyFormatter.formatMinor(settlement.amountBaseMinor, baseCode),
                    style = MaterialTheme.typography.titleSmall.tabular(),
                    fontWeight = FontWeight.Bold
                )
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Outlined.Delete,
                        contentDescription = "Remove settlement",
                        modifier = Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun InsightsAndFxTabContent(
    summary: GroupLedgerSummary,
    onEditFx: (currencyCode: String, currentRate: String) -> Unit,
    onAddFxCurrency: () -> Unit
) {
    val baseCode = summary.group.baseCurrencyCode
    val maxMemberSpend = remember(summary.balances) {
        summary.balances.maxOfOrNull { maxOf(it.totalPaidBaseMinor, it.totalOwedBaseMinor) }?.coerceAtLeast(1L) ?: 1L
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (summary.categorySpendBaseMinor.isNotEmpty()) {
            item(key = "cat_chart") {
                CategoryBreakdownChart(
                    categoryTotals = summary.categorySpendBaseMinor,
                    currencyCode = baseCode
                )
            }
        } else {
            item(key = "no_chart") {
                EmptyStateCard(
                    icon = Icons.Outlined.Description,
                    title = "No spending insights yet",
                    subtitle = "Add expenses to see category breakdowns and paid-vs-fair-share comparisons."
                )
            }
        }

        if (summary.expenses.isNotEmpty()) {
            item(key = "member_comparison") {
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    elevated = true
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(
                            text = "Paid vs. Fair Share",
                            style = MaterialTheme.typography.titleMedium
                        )
                        summary.balances.forEach { bal ->
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = bal.member.name,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium
                                    )
                                    Text(
                                        text = "Paid ${MoneyFormatter.formatMinor(bal.totalPaidBaseMinor, baseCode)} / Share ${
                                            MoneyFormatter.formatMinor(bal.totalOwedBaseMinor, baseCode)
                                        }",
                                        style = MaterialTheme.typography.labelSmall.tabular(),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { (bal.totalPaidBaseMinor.toFloat() / maxMemberSpend.toFloat()).coerceIn(0f, 1f) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(4.dp)),
                                    color = MaterialTheme.colorScheme.primary,
                                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                    gapSize = 0.dp,
                                    drawStopIndicator = {}
                                )
                                LinearProgressIndicator(
                                    progress = { (bal.totalOwedBaseMinor.toFloat() / maxMemberSpend.toFloat()).coerceIn(0f, 1f) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(4.dp)),
                                    color = MaterialTheme.colorScheme.tertiary,
                                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                    gapSize = 0.dp,
                                    drawStopIndicator = {}
                                )
                            }
                        }
                    }
                }
            }
        }

        item(key = "fx_rates_card") {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Offline Exchange Rates",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "Saved locally for trips in other currencies (base: $baseCode).",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        OutlinedButton(onClick = onAddFxCurrency, shape = RoundedCornerShape(50)) {
                            Icon(Icons.Outlined.CurrencyExchange, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.size(6.dp))
                            Text("Add Rate")
                        }
                    }

                    if (summary.fxRates.isEmpty()) {
                        Text(
                            text = "No foreign currency rates saved yet. Any foreign-currency expense automatically stores its rate here.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        summary.fxRates.forEach { fx ->
                            val rateText = MoneyFormatter.formatFxRate(fx.rateToBaseScaled)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onEditFx(fx.currencyCode, rateText) }
                                    .padding(vertical = 8.dp, horizontal = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "1 ${fx.currencyCode} = $rateText $baseCode",
                                    style = MaterialTheme.typography.bodyMedium.tabular(),
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = "Edit",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ExpenseDetailDialog(
    expense: Expense,
    summary: GroupLedgerSummary,
    onDismiss: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val memberById = remember(summary.members) { summary.members.associateBy { it.id } }
    val baseCode = summary.group.baseCurrencyCode
    var confirmDelete by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .padding(16.dp)
                .widthIn(max = 520.dp)
                .fillMaxWidth(),
            shape = RoundedCornerShape(26.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLowest
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = expense.category.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = expense.title,
                            style = MaterialTheme.typography.headlineSmall
                        )
                        Text(
                            text = LocalDate.ofEpochDay(expense.expenseDateEpochDay).format(shortDateFormatter),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = MoneyFormatter.formatMinor(expense.baseAmountMinor, baseCode),
                            style = MaterialTheme.typography.headlineSmall.tabular(),
                            fontWeight = FontWeight.Bold
                        )
                        if (!expense.currencyCode.equals(baseCode, ignoreCase = true)) {
                            Text(
                                text = "${MoneyFormatter.formatMinor(expense.originalAmountMinor, expense.currencyCode)} @ ${
                                    MoneyFormatter.formatFxRate(expense.fxRateToBaseScaled)
                                }",
                                style = MaterialTheme.typography.labelSmall.tabular(),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                HorizontalDivider()

                Text("Paid by", style = MaterialTheme.typography.labelLarge)
                expense.payers.forEach { payer ->
                    val name = memberById[payer.memberId]?.name ?: "Member"
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(name, style = MaterialTheme.typography.bodyMedium)
                        Text(
                            MoneyFormatter.formatMinor(payer.paidBaseMinor, baseCode),
                            style = MaterialTheme.typography.bodyMedium.tabular(),
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Text("Split breakdown (${expense.splitMode.name.lowercase()})", style = MaterialTheme.typography.labelLarge)
                expense.splits.forEach { split ->
                    val name = memberById[split.memberId]?.name ?: "Member"
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(name, style = MaterialTheme.typography.bodyMedium)
                        Text(
                            MoneyFormatter.formatMinor(split.owedBaseMinor, baseCode),
                            style = MaterialTheme.typography.bodyMedium.tabular()
                        )
                    }
                }

                if (expense.itemizedRows.isNotEmpty()) {
                    Text("Itemized lines", style = MaterialTheme.typography.labelLarge)
                    expense.itemizedRows.forEach { row ->
                        val names = row.participantMemberIds.mapNotNull { memberById[it]?.name }.joinToString(", ")
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(row.label, style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    names,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                MoneyFormatter.formatMinor(row.amountMinor, expense.currencyCode),
                                style = MaterialTheme.typography.bodyMedium.tabular()
                            )
                        }
                    }
                }

                if (expense.notes.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = expense.notes,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                if (!expense.receiptPath.isNullOrBlank()) {
                    val file = remember(expense.receiptPath) { File(expense.receiptPath) }
                    if (file.exists()) {
                        AsyncImage(
                            model = file,
                            contentDescription = "Receipt photo for ${expense.title}",
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(220.dp)
                                .clip(RoundedCornerShape(16.dp)),
                            contentScale = ContentScale.Crop
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    TextButton(onClick = { confirmDelete = true }) {
                        Icon(Icons.Outlined.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                        Spacer(modifier = Modifier.size(6.dp))
                        Text("Delete", color = MaterialTheme.colorScheme.error)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = onDismiss) {
                            Text("Close")
                        }
                        Button(onClick = onEdit) {
                            Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.size(6.dp))
                            Text("Edit")
                        }
                    }
                }
            }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete expense?") },
            text = { Text("Remove '${expense.title}' from this group's ledger?") },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    onDelete()
                }) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun SettleUpDialog(
    summary: GroupLedgerSummary,
    prefill: DebtTransfer?,
    onDismiss: () -> Unit,
    onConfirm: (fromId: Long, toId: Long, amountBaseMinor: Long, note: String) -> Unit
) {
    val activeMembers = remember(summary.members) { summary.members.filter { !it.isArchived } }
    val baseSpec = remember(summary.group.baseCurrencyCode) { CurrencyCatalog.of(summary.group.baseCurrencyCode) }

    var fromMember by remember {
        mutableStateOf(prefill?.fromMember ?: activeMembers.firstOrNull())
    }
    var toMember by remember {
        mutableStateOf(
            prefill?.toMember ?: activeMembers.firstOrNull { it.id != fromMember?.id } ?: activeMembers.firstOrNull()
        )
    }
    var amountInput by remember {
        mutableStateOf(
            prefill?.let { MoneyFormatter.minorToEditableDecimal(it.amountBaseMinor, baseSpec.minorDigits) }.orEmpty()
        )
    }
    var note by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Record Settlement") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Paid by", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    activeMembers.forEach { m ->
                        FilterChip(
                            selected = fromMember?.id == m.id,
                            onClick = {
                                fromMember = m
                                error = null
                            },
                            label = { Text(m.name) }
                        )
                    }
                }

                Text("Paid to", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    activeMembers.forEach { m ->
                        FilterChip(
                            selected = toMember?.id == m.id,
                            onClick = {
                                toMember = m
                                error = null
                            },
                            label = { Text(m.name) }
                        )
                    }
                }

                OutlinedTextField(
                    value = amountInput,
                    onValueChange = {
                        amountInput = it
                        error = null
                    },
                    label = { Text("Amount (${baseSpec.code})") },
                    prefix = { Text(baseSpec.symbol) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Note (optional)") },
                    placeholder = { Text("e.g., Cash, UPI, Bank transfer") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                if (error != null) {
                    Text(error!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val from = fromMember
                    val to = toMember
                    if (from == null || to == null || from.id == to.id) {
                        error = "Choose two different members."
                        return@Button
                    }
                    val parsed = MoneyFormatter.parseDecimalToMinor(amountInput, baseSpec.minorDigits)
                    if (parsed == null || parsed <= 0L) {
                        error = "Enter a valid positive settlement amount."
                        return@Button
                    }
                    onConfirm(from.id, to.id, parsed, note)
                }
            ) {
                Text("Save Payment")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun EditFxRateDialog(
    baseCurrencyCode: String,
    foreignCurrencyCode: String,
    initialRate: String,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit
) {
    var rateText by remember(foreignCurrencyCode) { mutableStateOf(initialRate) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Exchange Rate: $foreignCurrencyCode") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Set how many $baseCurrencyCode equal 1 $foreignCurrencyCode:",
                    style = MaterialTheme.typography.bodyMedium
                )
                OutlinedTextField(
                    value = rateText,
                    onValueChange = {
                        rateText = it
                        error = null
                    },
                    label = { Text("1 $foreignCurrencyCode in $baseCurrencyCode") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (error != null) {
                    Text(error!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (MoneyFormatter.parseFxRateScaled(rateText) == null) {
                        error = "Enter a positive rate."
                    } else {
                        onSave(foreignCurrencyCode, rateText)
                    }
                }
            ) {
                Text("Save Rate")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
