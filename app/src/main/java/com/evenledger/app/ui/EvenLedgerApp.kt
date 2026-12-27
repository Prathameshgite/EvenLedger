package com.evenledger.app.ui

import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.windowsizeclass.WindowHeightSizeClass
import androidx.compose.material3.windowsizeclass.WindowSizeClass
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.evenledger.app.AppContainer
import com.evenledger.app.domain.model.GroupLedgerSummary
import com.evenledger.app.ui.screens.AddExpenseScreen
import com.evenledger.app.ui.screens.GroupDetailScreen
import com.evenledger.app.ui.screens.GroupEditorDialog
import com.evenledger.app.ui.screens.GroupsScreen
import com.evenledger.app.ui.screens.SettingsScreen
import com.evenledger.app.ui.theme.AmbientGlassBackdrop
import com.evenledger.app.ui.theme.AnimatedBrandIntro
import com.evenledger.app.ui.theme.EvenLedgerTheme
import com.evenledger.app.ui.theme.LocalGlassTokens
import com.evenledger.app.ui.viewmodel.AddExpenseViewModel
import com.evenledger.app.ui.viewmodel.EvenLedgerViewModelFactory
import com.evenledger.app.ui.viewmodel.GroupDetailViewModel
import com.evenledger.app.ui.viewmodel.HomeViewModel
import com.evenledger.app.ui.viewmodel.SettingsViewModel

private object Routes {
    const val HOME = "home"
    const val SETTINGS = "settings"
    const val GROUP_DETAIL = "group/{groupId}"
    const val ADD_EXPENSE = "expense/{groupId}?expenseId={expenseId}"

    fun groupDetail(groupId: Long) = "group/$groupId"
    fun addExpense(groupId: Long, expenseId: Long? = null): String {
        return if (expenseId == null) "expense/$groupId"
        else "expense/$groupId?expenseId=$expenseId"
    }
}

private enum class TopDestination(val route: String, val label: String) {
    GROUPS(Routes.HOME, "Groups"),
    SETTINGS(Routes.SETTINGS, "Settings")
}

@Composable
fun EvenLedgerApp(
    container: AppContainer,
    windowSizeClass: WindowSizeClass
) {
    val factory = remember(container) { EvenLedgerViewModelFactory(container) }
    val homeViewModel: HomeViewModel = viewModel(factory = factory)
    val groupDetailViewModel: GroupDetailViewModel = viewModel(factory = factory)
    val settingsViewModel: SettingsViewModel = viewModel(factory = factory)

    val homeState by homeViewModel.uiState.collectAsStateWithLifecycle()
    val detailState by groupDetailViewModel.uiState.collectAsStateWithLifecycle()
    val settingsState by settingsViewModel.uiState.collectAsStateWithLifecycle()

    EvenLedgerTheme(
        themeMode = settingsState.preferences.themeMode,
        useDynamicColor = settingsState.preferences.useDynamicColor
    ) {
        val navController = rememberNavController()
        val backStackEntry by navController.currentBackStackEntryAsState()
        val currentRoute = backStackEntry?.destination?.route

        val showNavigationRail = windowSizeClass.widthSizeClass != WindowWidthSizeClass.Compact
        val isDualPane = windowSizeClass.widthSizeClass == WindowWidthSizeClass.Expanded &&
            windowSizeClass.heightSizeClass != WindowHeightSizeClass.Compact
        val showChromeNav = currentRoute == Routes.HOME || currentRoute == Routes.SETTINGS

        var showNewGroupDialog by rememberSaveable { mutableStateOf(false) }
        var editingGroupSummary by remember { mutableStateOf<GroupLedgerSummary?>(null) }
        var showBrandIntro by rememberSaveable { mutableStateOf(true) }

        LaunchedEffect(isDualPane, homeState.selectedGroupId) {
            if (isDualPane) {
                groupDetailViewModel.setGroupId(homeState.selectedGroupId)
            }
        }

        val appShellContent: @Composable (Modifier) -> Unit = { contentModifier ->
            NavHost(
                navController = navController,
                startDestination = Routes.HOME,
                modifier = contentModifier,
                enterTransition = { fadeIn() },
                exitTransition = { fadeOut() }
            ) {
                composable(Routes.HOME) {
                    if (isDualPane) {
                        Row(modifier = Modifier.fillMaxSize()) {
                            GroupsScreen(
                                uiState = homeState,
                                isDualPane = true,
                                onSearchChange = homeViewModel::onSearchQueryChange,
                                onToggleArchived = homeViewModel::onToggleShowArchived,
                                onSelectGroup = { id ->
                                    homeViewModel.selectGroup(id)
                                    groupDetailViewModel.setGroupId(id)
                                },
                                onOpenNewGroup = { showNewGroupDialog = true },
                                onLoadSampleData = homeViewModel::seedSampleGroups,
                                modifier = Modifier
                                    .width(326.dp)
                                    .fillMaxHeight()
                            )
                            VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                            GroupDetailScreen(
                                uiState = detailState,
                                showBackNavigation = false,
                                onNavigateBack = {},
                                onSelectTab = groupDetailViewModel::selectTab,
                                onSearchChange = groupDetailViewModel::onSearchQueryChange,
                                onCategoryFilterChange = groupDetailViewModel::onCategoryFilterChange,
                                onToggleSimplifyDebts = groupDetailViewModel::toggleSimplifyDebts,
                                onOpenAddExpense = { gid ->
                                    navController.navigate(Routes.addExpense(gid))
                                },
                                onOpenEditExpense = { gid, eid ->
                                    navController.navigate(Routes.addExpense(gid, eid))
                                },
                                onDeleteExpense = groupDetailViewModel::deleteExpense,
                                onRecordSettlement = groupDetailViewModel::recordSettlement,
                                onDeleteSettlement = groupDetailViewModel::deleteSettlement,
                                onSaveFxRate = groupDetailViewModel::saveFxRate,
                                onEditGroup = { editingGroupSummary = it },
                                onArchiveGroup = homeViewModel::setGroupArchived,
                                onDeleteGroup = homeViewModel::deleteGroup,
                                onExportCsv = groupDetailViewModel::exportCsvToUri,
                                onExportPdf = groupDetailViewModel::exportPdfToUri,
                                onShareSummaryText = groupDetailViewModel::buildShareSummaryText,
                                onClearStatusMessage = groupDetailViewModel::clearStatusMessage,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                            )
                        }
                    } else {
                        GroupsScreen(
                            uiState = homeState,
                            isDualPane = false,
                            onSearchChange = homeViewModel::onSearchQueryChange,
                            onToggleArchived = homeViewModel::onToggleShowArchived,
                            onSelectGroup = { id ->
                                homeViewModel.selectGroup(id)
                                groupDetailViewModel.setGroupId(id)
                                navController.navigate(Routes.groupDetail(id))
                            },
                            onOpenNewGroup = { showNewGroupDialog = true },
                            onLoadSampleData = homeViewModel::seedSampleGroups
                        )
                    }
                }

                composable(
                    route = Routes.GROUP_DETAIL,
                    arguments = listOf(navArgument("groupId") { type = NavType.LongType })
                ) { entry ->
                    val groupId = entry.arguments?.getLong("groupId") ?: return@composable
                    LaunchedEffect(groupId) {
                        groupDetailViewModel.setGroupId(groupId)
                    }
                    GroupDetailScreen(
                        uiState = detailState,
                        showBackNavigation = true,
                        onNavigateBack = { navController.popBackStack() },
                        onSelectTab = groupDetailViewModel::selectTab,
                        onSearchChange = groupDetailViewModel::onSearchQueryChange,
                        onCategoryFilterChange = groupDetailViewModel::onCategoryFilterChange,
                        onToggleSimplifyDebts = groupDetailViewModel::toggleSimplifyDebts,
                        onOpenAddExpense = { gid ->
                            navController.navigate(Routes.addExpense(gid))
                        },
                        onOpenEditExpense = { gid, eid ->
                            navController.navigate(Routes.addExpense(gid, eid))
                        },
                        onDeleteExpense = groupDetailViewModel::deleteExpense,
                        onRecordSettlement = groupDetailViewModel::recordSettlement,
                        onDeleteSettlement = groupDetailViewModel::deleteSettlement,
                        onSaveFxRate = groupDetailViewModel::saveFxRate,
                        onEditGroup = { editingGroupSummary = it },
                        onArchiveGroup = homeViewModel::setGroupArchived,
                        onDeleteGroup = { gid ->
                            homeViewModel.deleteGroup(gid)
                            navController.popBackStack()
                        },
                        onExportCsv = groupDetailViewModel::exportCsvToUri,
                        onExportPdf = groupDetailViewModel::exportPdfToUri,
                        onShareSummaryText = groupDetailViewModel::buildShareSummaryText,
                        onClearStatusMessage = groupDetailViewModel::clearStatusMessage
                    )
                }

                composable(
                    route = Routes.ADD_EXPENSE,
                    arguments = listOf(
                        navArgument("groupId") { type = NavType.LongType },
                        navArgument("expenseId") {
                            type = NavType.StringType
                            nullable = true
                            defaultValue = null
                        }
                    )
                ) { entry ->
                    val groupId = entry.arguments?.getLong("groupId") ?: return@composable
                    val expenseId = entry.arguments?.getString("expenseId")?.toLongOrNull()
                    val addExpenseViewModel: AddExpenseViewModel = viewModel(factory = factory)
                    LaunchedEffect(groupId, expenseId) {
                        addExpenseViewModel.load(groupId, expenseId)
                    }
                    val addState by addExpenseViewModel.uiState.collectAsStateWithLifecycle()
                    AddExpenseScreen(
                        uiState = addState,
                        widthSizeClass = windowSizeClass.widthSizeClass,
                        viewModel = addExpenseViewModel,
                        onNavigateBack = { navController.popBackStack() },
                        onSaved = { navController.popBackStack() }
                    )
                }

                composable(Routes.SETTINGS) {
                    SettingsScreen(
                        uiState = settingsState,
                        onSetThemeMode = settingsViewModel::setThemeMode,
                        onSetDynamicColor = settingsViewModel::setUseDynamicColor,
                        onSetDefaultCurrency = settingsViewModel::setDefaultCurrency,
                        onExportJsonBackup = settingsViewModel::exportBackupToUri,
                        onRestoreJsonBackup = settingsViewModel::restoreBackupFromUri,
                        onClearMessage = settingsViewModel::clearStatusMessage
                    )
                }
            }
        }

        Crossfade(
            targetState = showBrandIntro,
            animationSpec = tween(durationMillis = 320),
            label = "brandIntroCrossfade"
        ) { introVisible ->
            if (introVisible) {
                AnimatedBrandIntro(onFinished = { showBrandIntro = false })
            } else {
                Box(modifier = Modifier.fillMaxSize()) {
                    AmbientGlassBackdrop(modifier = Modifier.fillMaxSize())

                    if (showNavigationRail) {
                        val tokens = LocalGlassTokens.current
                        Row(modifier = Modifier.fillMaxSize()) {
                            if (showChromeNav) {
                                NavigationRail(
                                    containerColor = Color.Transparent,
                                    modifier = Modifier
                                        .background(tokens.dockFill)
                                        .statusBarsPadding()
                                        .navigationBarsPadding()
                                ) {
                                    Spacer(modifier = Modifier.size(12.dp))
                                    TopDestination.entries.forEach { dest ->
                                        val selected = currentRoute == dest.route
                                        NavigationRailItem(
                                            selected = selected,
                                            onClick = {
                                                if (!selected) {
                                                    navController.navigate(dest.route) {
                                                        popUpTo(Routes.HOME) { saveState = true }
                                                        launchSingleTop = true
                                                        restoreState = true
                                                    }
                                                }
                                            },
                                            icon = {
                                                Icon(
                                                    imageVector = when (dest) {
                                                        TopDestination.GROUPS ->
                                                            if (selected) Icons.Rounded.Groups else Icons.Outlined.Groups
                                                        TopDestination.SETTINGS ->
                                                            if (selected) Icons.Rounded.Settings else Icons.Outlined.Settings
                                                    },
                                                    contentDescription = dest.label
                                                )
                                            },
                                            label = { Text(dest.label) }
                                        )
                                    }
                                }
                                VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                            }
                            Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                                appShellContent(Modifier.fillMaxSize())
                            }
                        }
                    } else {
                        Scaffold(
                            containerColor = Color.Transparent,
                            contentColor = MaterialTheme.colorScheme.onBackground,
                            contentWindowInsets = WindowInsets(0, 0, 0, 0),
                            bottomBar = {
                                if (showChromeNav) {
                                    GlassBottomDock(
                                        currentRoute = currentRoute,
                                        onNavigate = { destRoute ->
                                            if (currentRoute != destRoute) {
                                                navController.navigate(destRoute) {
                                                    popUpTo(Routes.HOME) { saveState = true }
                                                    launchSingleTop = true
                                                    restoreState = true
                                                }
                                            }
                                        }
                                    )
                                }
                            }
                        ) { innerPadding ->
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(bottom = if (showChromeNav) innerPadding.calculateBottomPadding() else 0.dp)
                            ) {
                                appShellContent(Modifier.fillMaxSize())
                            }
                        }
                    }

                    if (showNewGroupDialog) {
                        GroupEditorDialog(
                            defaultCurrencyCode = homeState.defaultCurrencyCode,
                            onDismiss = { showNewGroupDialog = false },
                            onSave = { name, icon, currency, members ->
                                showNewGroupDialog = false
                                homeViewModel.createGroup(name, icon, currency, members) { newId ->
                                    groupDetailViewModel.setGroupId(newId)
                                    if (!isDualPane) {
                                        navController.navigate(Routes.groupDetail(newId))
                                    }
                                }
                            }
                        )
                    }

                    if (editingGroupSummary != null) {
                        val editTarget = editingGroupSummary!!
                        GroupEditorDialog(
                            initialGroup = editTarget.group,
                            initialMembers = editTarget.members,
                            defaultCurrencyCode = editTarget.group.baseCurrencyCode,
                            onDismiss = { editingGroupSummary = null },
                            onSave = { name, icon, currency, members ->
                                editingGroupSummary = null
                                homeViewModel.updateGroup(editTarget.group.id, name, icon, currency, members)
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GlassBottomDock(
    currentRoute: String?,
    onNavigate: (String) -> Unit
) {
    val tokens = LocalGlassTokens.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 36.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .widthIn(max = 340.dp)
                .fillMaxWidth()
                .shadow(
                    elevation = 14.dp,
                    shape = RoundedCornerShape(32.dp),
                    ambientColor = tokens.shadowTint,
                    spotColor = tokens.shadowTint
                )
                .clip(RoundedCornerShape(32.dp))
                .background(tokens.dockFill, RoundedCornerShape(32.dp))
                .border(1.1.dp, tokens.borderBrush, RoundedCornerShape(32.dp))
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TopDestination.entries.forEach { dest ->
                val selected = currentRoute == dest.route
                val pillColor by animateColorAsState(
                    targetValue = if (selected) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (tokens.isDark) 0.85f else 0.92f)
                    } else Color.Transparent,
                    label = "dockPillColor"
                )
                val contentColor = if (selected) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(26.dp))
                        .background(pillColor)
                        .then(
                            if (selected) Modifier.border(
                                1.dp,
                                tokens.topSheenColor.copy(alpha = if (tokens.isDark) 0.25f else 0.7f),
                                RoundedCornerShape(26.dp)
                            ) else Modifier
                        )
                        .clickable { onNavigate(dest.route) }
                        .padding(vertical = 10.dp, horizontal = 12.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = when (dest) {
                            TopDestination.GROUPS ->
                                if (selected) Icons.Rounded.Groups else Icons.Outlined.Groups
                            TopDestination.SETTINGS ->
                                if (selected) Icons.Rounded.Settings else Icons.Outlined.Settings
                        },
                        contentDescription = dest.label,
                        tint = contentColor,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = dest.label,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = contentColor,
                        maxLines = 1
                    )
                }
            }
        }
    }
}
