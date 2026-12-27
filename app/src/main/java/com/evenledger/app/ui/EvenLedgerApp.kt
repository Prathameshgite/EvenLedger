package com.evenledger.app.ui

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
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
import com.evenledger.app.ui.theme.LiquidGlassSegmentedBar
import com.evenledger.app.ui.theme.LiquidSegmentItem
import com.evenledger.app.ui.theme.LocalGlassTokens
import com.evenledger.app.ui.theme.ModalBlurBackdropContainer
import com.evenledger.app.ui.viewmodel.AddExpenseViewModel
import com.evenledger.app.ui.viewmodel.EvenLedgerViewModelFactory
import com.evenledger.app.ui.viewmodel.GroupDetailViewModel
import com.evenledger.app.ui.viewmodel.HomeViewModel
import com.evenledger.app.ui.viewmodel.SettingsViewModel
import kotlinx.coroutines.launch

private object Routes {
    const val HOME = "home"
    const val GROUP_DETAIL = "group/{groupId}"
    const val ADD_EXPENSE = "expense/{groupId}?expenseId={expenseId}"

    fun groupDetail(groupId: Long) = "group/$groupId"
    fun addExpense(groupId: Long, expenseId: Long? = null): String {
        return if (expenseId == null) "expense/$groupId"
        else "expense/$groupId?expenseId=$expenseId"
    }
}

private enum class TopDestination(val label: String) {
    GROUPS("Groups"),
    SETTINGS("Settings")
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
        val coroutineScope = rememberCoroutineScope()
        val pagerState = rememberPagerState(initialPage = 0, pageCount = { TopDestination.entries.size })
        val pagerPosition = (pagerState.currentPage + pagerState.currentPageOffsetFraction).coerceIn(0f, 1f)

        val showNavigationRail = windowSizeClass.widthSizeClass != WindowWidthSizeClass.Compact
        val isDualPane = windowSizeClass.widthSizeClass == WindowWidthSizeClass.Expanded &&
            windowSizeClass.heightSizeClass != WindowHeightSizeClass.Compact
        val showChromeNav = currentRoute == Routes.HOME || currentRoute == null

        var showNewGroupDialog by rememberSaveable { mutableStateOf(false) }
        var editingGroupSummary by remember { mutableStateOf<GroupLedgerSummary?>(null) }
        var showBrandIntro by rememberSaveable { mutableStateOf(true) }
        var detailModalOpen by remember { mutableStateOf(false) }
        var settingsModalOpen by remember { mutableStateOf(false) }

        val isAnyModalOpen = showNewGroupDialog ||
            editingGroupSummary != null ||
            detailModalOpen ||
            settingsModalOpen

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
                enterTransition = { slideInHorizontally(tween(240)) { it / 6 } + fadeIn(tween(220)) },
                exitTransition = { slideOutHorizontally(tween(200)) { -it / 12 } + fadeOut(tween(180)) },
                popEnterTransition = { slideInHorizontally(tween(220)) { -it / 12 } + fadeIn(tween(200)) },
                popExitTransition = { slideOutHorizontally(tween(220)) { it / 6 } + fadeOut(tween(180)) }
            ) {
                composable(Routes.HOME) {
                    HorizontalPager(
                        state = pagerState,
                        modifier = Modifier.fillMaxSize(),
                        key = { TopDestination.entries[it].name }
                    ) { page ->
                        if (page == 0) {
                            if (isDualPane) {
                                Row(modifier = Modifier.fillMaxSize()) {
                                    GroupsScreen(
                                        uiState = homeState,
                                        isDualPane = true,
                                        onSearchChange = homeViewModel::onSearchQueryChange,
                                        onToggleArchived = homeViewModel::onToggleShowArchived,
                                        onTogglePinGroup = homeViewModel::setGroupPinned,
                                        onSelectGroup = { id ->
                                            homeViewModel.selectGroup(id)
                                            groupDetailViewModel.setGroupId(id)
                                        },
                                        onOpenNewGroup = { showNewGroupDialog = true },
                                        onLoadSampleData = homeViewModel::seedSampleGroups,
                                        modifier = Modifier
                                            .width(332.dp)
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
                                        onUndoDeleteExpense = groupDetailViewModel::undoDeleteExpense,
                                        onFinalizePendingDelete = groupDetailViewModel::finalizePendingDeleteCleanup,
                                        onDuplicateExpense = groupDetailViewModel::duplicateExpense,
                                        onAddTemplate = groupDetailViewModel::addTemplate,
                                        onDeleteTemplate = groupDetailViewModel::deleteTemplate,
                                        onApplyTemplate = groupDetailViewModel::applyTemplate,
                                        onUndoCreatedExpense = groupDetailViewModel::undoCreatedExpense,
                                        onClearUndoCreatedExpense = groupDetailViewModel::clearUndoTemplateExpense,
                                        onTogglePinGroup = groupDetailViewModel::setGroupPinned,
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
                                        onModalVisibilityChange = { detailModalOpen = it },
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
                                    onTogglePinGroup = homeViewModel::setGroupPinned,
                                    onSelectGroup = { id ->
                                        homeViewModel.selectGroup(id)
                                        groupDetailViewModel.setGroupId(id)
                                        navController.navigate(Routes.groupDetail(id))
                                    },
                                    onOpenNewGroup = { showNewGroupDialog = true },
                                    onLoadSampleData = homeViewModel::seedSampleGroups
                                )
                            }
                        } else {
                            SettingsScreen(
                                uiState = settingsState,
                                onSetThemeMode = settingsViewModel::setThemeMode,
                                onSetDynamicColor = settingsViewModel::setUseDynamicColor,
                                onSetDefaultCurrency = settingsViewModel::setDefaultCurrency,
                                onExportJsonBackup = settingsViewModel::exportBackupToUri,
                                onRestoreJsonBackup = settingsViewModel::restoreBackupFromUri,
                                onClearMessage = settingsViewModel::clearStatusMessage,
                                onModalVisibilityChange = { settingsModalOpen = it }
                            )
                        }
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
                        onUndoDeleteExpense = groupDetailViewModel::undoDeleteExpense,
                        onFinalizePendingDelete = groupDetailViewModel::finalizePendingDeleteCleanup,
                        onDuplicateExpense = groupDetailViewModel::duplicateExpense,
                        onAddTemplate = groupDetailViewModel::addTemplate,
                        onDeleteTemplate = groupDetailViewModel::deleteTemplate,
                        onApplyTemplate = groupDetailViewModel::applyTemplate,
                        onUndoCreatedExpense = groupDetailViewModel::undoCreatedExpense,
                        onClearUndoCreatedExpense = groupDetailViewModel::clearUndoTemplateExpense,
                        onTogglePinGroup = groupDetailViewModel::setGroupPinned,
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
                        onClearStatusMessage = groupDetailViewModel::clearStatusMessage,
                        onModalVisibilityChange = { detailModalOpen = it }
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
                    ModalBlurBackdropContainer(isBlurred = isAnyModalOpen) {
                        AmbientGlassBackdrop(
                            modifier = Modifier.fillMaxSize(),
                            parallaxFraction = if (showChromeNav) pagerPosition else 0f
                        )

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
                                        TopDestination.entries.forEachIndexed { index, dest ->
                                            val selected = pagerState.currentPage == index
                                            NavigationRailItem(
                                                selected = selected,
                                                onClick = {
                                                    coroutineScope.launch {
                                                        pagerState.animateScrollToPage(
                                                            index,
                                                            animationSpec = spring(
                                                                dampingRatio = 0.80f,
                                                                stiffness = 360f
                                                            )
                                                        )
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
                                            positionFraction = pagerPosition,
                                            selectedIndex = pagerState.currentPage,
                                            onSelectPage = { index ->
                                                coroutineScope.launch {
                                                    pagerState.animateScrollToPage(
                                                        index,
                                                        animationSpec = spring(
                                                            dampingRatio = 0.80f,
                                                            stiffness = 360f
                                                        )
                                                    )
                                                }
                                            },
                                            onDragDeltaPx = { deltaPx, innerWidthPx ->
                                                val pageSize = pagerState.layoutInfo.pageSize.toFloat()
                                                if (pageSize > 0f && innerWidthPx > 0f) {
                                                    val fractionDelta = deltaPx / (innerWidthPx / 2f)
                                                    val current = (pagerState.currentPage + pagerState.currentPageOffsetFraction)
                                                    val clampedTarget = (current + fractionDelta).coerceIn(0f, 1f)
                                                    pagerState.dispatchRawDelta((clampedTarget - current) * pageSize)
                                                }
                                            },
                                            onDragEnd = { velocityPxPerSec ->
                                                val targetPage = when {
                                                    velocityPxPerSec > 450f -> 1
                                                    velocityPxPerSec < -450f -> 0
                                                    pagerPosition >= 0.5f -> 1
                                                    else -> 0
                                                }
                                                coroutineScope.launch {
                                                    pagerState.animateScrollToPage(
                                                        targetPage,
                                                        animationSpec = spring(
                                                            dampingRatio = 0.80f,
                                                            stiffness = 360f
                                                        )
                                                    )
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
                    }

                    if (showNewGroupDialog) {
                        GroupEditorDialog(
                            defaultCurrencyCode = homeState.defaultCurrencyCode,
                            onDismiss = { showNewGroupDialog = false },
                            onSave = { name, icon, currency, members, budgetBaseMinor, isPinned ->
                                showNewGroupDialog = false
                                homeViewModel.createGroup(
                                    name = name,
                                    icon = icon,
                                    baseCurrencyCode = currency,
                                    members = members,
                                    budgetBaseMinor = budgetBaseMinor,
                                    isPinned = isPinned
                                ) { newId ->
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
                            onSave = { name, icon, currency, members, budgetBaseMinor, isPinned ->
                                editingGroupSummary = null
                                homeViewModel.updateGroup(
                                    groupId = editTarget.group.id,
                                    name = name,
                                    icon = icon,
                                    baseCurrencyCode = currency,
                                    members = members,
                                    budgetBaseMinor = budgetBaseMinor,
                                    isPinned = isPinned
                                )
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
    positionFraction: Float,
    selectedIndex: Int,
    onSelectPage: (Int) -> Unit,
    onDragDeltaPx: (deltaPx: Float, containerWidthPx: Float) -> Unit,
    onDragEnd: (velocityPxPerSec: Float) -> Unit
) {
    val dockItems = remember(selectedIndex) {
        TopDestination.entries.mapIndexed { idx, dest ->
            val icon = when (dest) {
                TopDestination.GROUPS -> if (selectedIndex == idx) Icons.Rounded.Groups else Icons.Outlined.Groups
                TopDestination.SETTINGS -> if (selectedIndex == idx) Icons.Rounded.Settings else Icons.Outlined.Settings
            }
            LiquidSegmentItem(label = dest.label, icon = icon, contentDescription = dest.label)
        }
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 32.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        LiquidGlassSegmentedBar(
            items = dockItems,
            selectedIndex = selectedIndex,
            positionFraction = positionFraction,
            onSelect = onSelectPage,
            isDock = true,
            onDragDeltaPx = onDragDeltaPx,
            onDragEnd = onDragEnd,
            modifier = Modifier
                .widthIn(max = 320.dp)
                .fillMaxWidth()
        )
    }
}
