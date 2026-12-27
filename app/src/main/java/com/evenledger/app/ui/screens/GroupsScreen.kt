package com.evenledger.app.ui.screens

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.evenledger.app.domain.format.MoneyFormatter
import com.evenledger.app.domain.model.GroupOverview
import com.evenledger.app.ui.components.BudgetProgressBar
import com.evenledger.app.ui.components.EmptyStateCard
import com.evenledger.app.ui.components.GlassFilterPill
import com.evenledger.app.ui.components.GlassSearchBar
import com.evenledger.app.ui.components.GroupIconBadge
import com.evenledger.app.ui.components.NetBalanceBadge
import com.evenledger.app.ui.theme.GlassCard
import com.evenledger.app.ui.theme.GlassGradientButton
import com.evenledger.app.ui.theme.LocalGlassTokens
import com.evenledger.app.ui.theme.LocalLedgerColors
import com.evenledger.app.ui.theme.tabular
import com.evenledger.app.ui.viewmodel.HomeUiState

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun GroupsScreen(
    uiState: HomeUiState,
    isDualPane: Boolean,
    onSearchChange: (String) -> Unit,
    onToggleArchived: (Boolean) -> Unit,
    onTogglePinGroup: (Long, Boolean) -> Unit,
    onSelectGroup: (Long) -> Unit,
    onOpenNewGroup: () -> Unit,
    onLoadSampleData: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalGlassTokens.current

    Scaffold(
        modifier = modifier,
        containerColor = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onBackground,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "EvenLedger",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Offline shared ledgers",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                },
                actions = {
                    GlassCard(
                        shape = RoundedCornerShape(50),
                        elevation = 2.dp,
                        modifier = Modifier.padding(end = 12.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(LocalLedgerColors.current.owedToYou)
                            )
                            Icon(
                                imageVector = Icons.Outlined.Shield,
                                contentDescription = "Offline private mode",
                                modifier = Modifier.size(14.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "On-Device",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent
                )
            )
        },
        floatingActionButton = {
            if (uiState.groups.isNotEmpty()) {
                GlassGradientButton(
                    onClick = onOpenNewGroup,
                    modifier = Modifier.semantics { contentDescription = "New Group" }
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text("New Group", maxLines = 1)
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

            else -> {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (uiState.groups.isNotEmpty()) {
                        item(key = "hero_summary") {
                            OverallBalanceHero(groups = uiState.groups)
                        }

                        item(key = "search_filters") {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                GlassSearchBar(
                                    query = uiState.searchQuery,
                                    placeholder = "Search groups...",
                                    onQueryChange = onSearchChange
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    val activeCount = uiState.groups.count { !it.group.isArchived }
                                    val archivedCount = uiState.groups.count { it.group.isArchived }
                                    GlassFilterPill(
                                        text = "Active ($activeCount)",
                                        selected = !uiState.showArchived,
                                        onClick = { onToggleArchived(false) }
                                    )
                                    GlassFilterPill(
                                        text = "Archived ($archivedCount)",
                                        selected = uiState.showArchived,
                                        onClick = { onToggleArchived(true) },
                                        leadingIcon = Icons.Outlined.Archive
                                    )
                                }
                            }
                        }
                    }

                    if (uiState.groups.isEmpty()) {
                        item(key = "empty_first_run") {
                            Spacer(modifier = Modifier.height(10.dp))
                            EmptyStateCard(
                                icon = Icons.Outlined.Groups,
                                title = "Split fairly, stay offline",
                                subtitle = "Create a group for a trip, flat, dinner, or event. No accounts, no ads, and zero limits.",
                                primaryAction = {
                                    GlassGradientButton(onClick = onOpenNewGroup) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Text("Create Group", maxLines = 1)
                                        }
                                    }
                                },
                                secondaryAction = {
                                    OutlinedButton(
                                        onClick = onLoadSampleData,
                                        shape = RoundedCornerShape(50),
                                        modifier = Modifier.background(tokens.secondaryChipFill, RoundedCornerShape(50))
                                    ) {
                                        Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.size(6.dp))
                                        Text("Sample Trip", maxLines = 1)
                                    }
                                }
                            )

                            Spacer(modifier = Modifier.height(14.dp))
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf("Zero Permissions", "₹ INR & 25+ Currencies", "100% Free Forever").forEach { tag ->
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(50))
                                            .background(tokens.secondaryChipFill)
                                            .border(1.dp, tokens.secondaryChipBorder, RoundedCornerShape(50))
                                            .padding(horizontal = 12.dp, vertical = 6.dp)
                                    ) {
                                        Text(
                                            text = tag,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    } else if (uiState.filteredGroups.isEmpty()) {
                        item(key = "empty_filtered") {
                            EmptyStateCard(
                                icon = Icons.Outlined.Search,
                                title = if (uiState.showArchived) "No archived groups" else "No matching groups",
                                subtitle = if (uiState.searchQuery.isNotBlank()) {
                                    "Try clearing your search filter to see all groups."
                                } else {
                                    "Groups you archive will appear here safely for future reference."
                                },
                                primaryAction = if (uiState.searchQuery.isNotBlank()) {
                                    {
                                        OutlinedButton(onClick = { onSearchChange("") }, shape = RoundedCornerShape(50)) {
                                            Text("Clear Filter")
                                        }
                                    }
                                } else null
                            )
                        }
                    } else {
                        items(uiState.filteredGroups, key = { it.group.id }) { overview ->
                            GroupOverviewCard(
                                overview = overview,
                                isSelected = isDualPane && uiState.selectedGroupId == overview.group.id,
                                onTogglePin = { onTogglePinGroup(overview.group.id, !overview.group.isPinned) },
                                onClick = { onSelectGroup(overview.group.id) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OverallBalanceHero(groups: List<GroupOverview>) {
    val activeGroups = groups.filter { !it.group.isArchived }
    val groupedByCurrency = activeGroups.groupBy { it.group.baseCurrencyCode }
    val ledgerColors = LocalLedgerColors.current
    val tokens = LocalGlassTokens.current

    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(),
        shape = RoundedCornerShape(26.dp),
        elevated = true
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Net Balance",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(tokens.secondaryChipFill)
                        .border(1.dp, tokens.secondaryChipBorder, RoundedCornerShape(50))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "${activeGroups.size} active",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
            }

            if (groupedByCurrency.isEmpty()) {
                Text(
                    text = "No active groups right now.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                groupedByCurrency.forEach { (currency, list) ->
                    val owedToYou = list.filter { it.selfNetBalanceBaseMinor > 0L }
                        .sumOf { it.selfNetBalanceBaseMinor }
                    val youOwe = list.filter { it.selfNetBalanceBaseMinor < 0L }
                        .sumOf { -it.selfNetBalanceBaseMinor }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(18.dp))
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            ledgerColors.owedToYouContainer.copy(alpha = 0.90f),
                                            ledgerColors.owedToYouContainer.copy(alpha = 0.60f)
                                        )
                                    )
                                )
                                .border(1.dp, tokens.borderBrush, RoundedCornerShape(18.dp))
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(
                                    text = "Owed to you ($currency)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ledgerColors.owedToYou
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = MoneyFormatter.formatMinor(owedToYou, currency),
                                    style = MaterialTheme.typography.titleLarge.tabular(),
                                    fontWeight = FontWeight.Bold,
                                    color = ledgerColors.owedToYou
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(18.dp))
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            ledgerColors.youOweContainer.copy(alpha = 0.90f),
                                            ledgerColors.youOweContainer.copy(alpha = 0.60f)
                                        )
                                    )
                                )
                                .border(1.dp, tokens.borderBrush, RoundedCornerShape(18.dp))
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(
                                    text = "You owe ($currency)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ledgerColors.youOwe
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = MoneyFormatter.formatMinor(youOwe, currency),
                                    style = MaterialTheme.typography.titleLarge.tabular(),
                                    fontWeight = FontWeight.Bold,
                                    color = ledgerColors.youOwe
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
private fun GroupOverviewCard(
    overview: GroupOverview,
    isSelected: Boolean,
    onTogglePin: () -> Unit,
    onClick: () -> Unit
) {
    val budget = overview.group.budgetBaseMinor
    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(),
        shape = RoundedCornerShape(22.dp),
        selected = isSelected,
        onClick = onClick
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                GroupIconBadge(icon = overview.group.icon, size = 44.dp)

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = overview.group.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (overview.group.isPinned && overview.group.isArchived) {
                            Icon(
                                imageVector = Icons.Rounded.PushPin,
                                contentDescription = "Pinned group",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                    val expenseLabel = if (overview.expenseCount == 1) "1 exp." else "${overview.expenseCount} exp."
                    Text(
                        text = "${overview.memberCount}p • $expenseLabel • ${
                            MoneyFormatter.formatMinor(
                                overview.totalSpendBaseMinor,
                                overview.group.baseCurrencyCode
                            )
                        }",
                        style = MaterialTheme.typography.bodySmall.tabular(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    NetBalanceBadge(
                        netMinor = overview.selfNetBalanceBaseMinor,
                        currencyCode = overview.group.baseCurrencyCode
                    )
                    if (!overview.group.isArchived) {
                        IconButton(
                            onClick = onTogglePin,
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(
                                imageVector = if (overview.group.isPinned) Icons.Rounded.PushPin else Icons.Outlined.PushPin,
                                contentDescription = if (overview.group.isPinned) "Unpin group" else "Pin group",
                                tint = if (overview.group.isPinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            if (budget != null && budget > 0L) {
                BudgetProgressBar(
                    spentMinor = overview.totalSpendBaseMinor,
                    budgetMinor = budget,
                    currencyCode = overview.group.baseCurrencyCode,
                    compact = true
                )
            }
        }
    }
}
