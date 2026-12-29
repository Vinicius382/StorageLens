package com.example

import android.content.ClipData
import android.content.ClipboardManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.scanner.PermissionChecker
import com.example.domain.util.AppLanguage
import com.example.domain.util.AppLanguageManager
import com.example.ui.components.ItemDetailsBottomSheet
import com.example.ui.screens.CategoriesScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.FolderExplorerScreen
import com.example.ui.screens.GlobalSearchScreen
import com.example.ui.screens.PermissionGateScreen
import com.example.ui.screens.ToolsScreen
import com.example.ui.theme.InspetorDeDiscoTheme
import com.example.ui.viewmodel.DiskInspectorViewModel
import com.example.ui.viewmodel.MainTab
import com.example.ui.viewmodel.ScanStatus
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            InspetorDeDiscoTheme {
                InspetorDeDiscoApp()
            }
        }
    }
}

private data class NavDestination(
    val tab: MainTab,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val primaryDestinations = listOf(
    NavDestination(
        tab = MainTab.DASHBOARD,
        labelRes = R.string.nav_home,
        selectedIcon = Icons.Filled.Dashboard,
        unselectedIcon = Icons.Outlined.Dashboard,
        testTag = "nav_item_home"
    ),
    NavDestination(
        tab = MainTab.FOLDERS,
        labelRes = R.string.nav_folders,
        selectedIcon = Icons.Filled.Folder,
        unselectedIcon = Icons.Outlined.Folder,
        testTag = "nav_item_folders"
    ),
    NavDestination(
        tab = MainTab.CATEGORIES,
        labelRes = R.string.nav_categories,
        selectedIcon = Icons.Filled.Category,
        unselectedIcon = Icons.Outlined.Category,
        testTag = "nav_item_categories"
    ),
    NavDestination(
        tab = MainTab.TOOLS,
        labelRes = R.string.nav_tools,
        selectedIcon = Icons.Filled.Analytics,
        unselectedIcon = Icons.Outlined.Analytics,
        testTag = "nav_item_tools"
    )
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InspetorDeDiscoApp(
    viewModel: DiskInspectorViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val copiedMessage = stringResource(R.string.snackbar_path_copied)
    val clipboardLabel = stringResource(R.string.clipboard_label_item_path)

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.refreshPermissionsOnResume()
    }

    // Return to Dashboard on Back press from secondary tabs (when search and nested views are closed)
    BackHandler(
        enabled = uiState.hasStoragePermission &&
            !uiState.isGlobalSearchOpen &&
            uiState.selectedTab != MainTab.DASHBOARD &&
            !(uiState.selectedTab == MainTab.FOLDERS && uiState.folderBreadcrumbPaths.size > 1) &&
            !(uiState.selectedTab == MainTab.CATEGORIES && uiState.selectedCategory != null)
    ) {
        viewModel.selectTab(MainTab.DASHBOARD)
    }

    fun copyPathToClipboard(path: String) {
        val clipboard = context.getSystemService(ClipboardManager::class.java)
        clipboard?.setPrimaryClip(ClipData.newPlainText(clipboardLabel, path))
        viewModel.dismissInspectableItem()
        coroutineScope.launch {
            snackbarHostState.showSnackbar(copiedMessage)
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 700.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                if (!uiState.isGlobalSearchOpen) {
                    TopAppBar(
                        title = {
                            Text(
                                text = when {
                                    !uiState.hasStoragePermission -> stringResource(R.string.app_name)
                                    uiState.selectedTab == MainTab.DASHBOARD -> stringResource(R.string.app_name)
                                    uiState.selectedTab == MainTab.FOLDERS -> stringResource(R.string.nav_folders)
                                    uiState.selectedTab == MainTab.CATEGORIES -> stringResource(R.string.nav_categories)
                                    else -> stringResource(R.string.nav_tools)
                                },
                                style = MaterialTheme.typography.titleLarge
                            )
                        },
                        actions = {
                            if (uiState.hasStoragePermission) {
                                IconButton(
                                    onClick = viewModel::openGlobalSearch,
                                    modifier = Modifier.testTag("global_search_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Search,
                                        contentDescription = stringResource(R.string.global_search_action),
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { viewModel.startScan() },
                                    enabled = uiState.scanStatus != ScanStatus.SCANNING,
                                    modifier = Modifier.testTag("rescan_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Refresh,
                                        contentDescription = stringResource(R.string.action_rescan),
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                            LanguageSwitcherAction()
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.background,
                            scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            titleContentColor = MaterialTheme.colorScheme.onBackground,
                            actionIconContentColor = MaterialTheme.colorScheme.onBackground
                        )
                    )
                }
            },
            bottomBar = {
                if (uiState.hasStoragePermission && !uiState.isGlobalSearchOpen && !useNavigationRail) {
                    Column {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            tonalElevation = 0.dp
                        ) {
                            primaryDestinations.forEach { dest ->
                                val selected = uiState.selectedTab == dest.tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { viewModel.selectTab(dest.tab) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = stringResource(dest.labelRes)
                                        )
                                    },
                                    label = { Text(text = stringResource(dest.labelRes)) },
                                    modifier = Modifier.testTag(dest.testTag)
                                )
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            when {
                !uiState.hasStoragePermission -> {
                    PermissionGateScreen(
                        onGrantPermissionClick = {
                            runCatching {
                                context.startActivity(PermissionChecker.buildAllFilesAccessIntent(context))
                            }
                        },
                        modifier = Modifier.padding(innerPadding)
                    )
                }

                uiState.isGlobalSearchOpen -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        GlobalSearchScreen(
                            scanResult = uiState.scanResult,
                            query = uiState.globalSearchQuery,
                            scope = uiState.globalSearchScope,
                            hideHiddenFiles = uiState.hideHiddenFiles,
                            onQueryChange = viewModel::updateGlobalSearchQuery,
                            onScopeChange = viewModel::selectGlobalSearchScope,
                            onToggleHideHidden = viewModel::toggleHideHiddenFiles,
                            onClose = viewModel::closeGlobalSearch,
                            onOpenFolder = viewModel::jumpToFolderFromSearch,
                            onInspectItem = viewModel::inspectItem,
                            modifier = Modifier
                                .fillMaxSize()
                                .widthIn(max = 840.dp)
                        )
                    }
                }

                else -> {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        if (useNavigationRail) {
                            NavigationRail(
                                containerColor = MaterialTheme.colorScheme.surface,
                                modifier = Modifier.fillMaxHeight()
                            ) {
                                primaryDestinations.forEach { dest ->
                                    val selected = uiState.selectedTab == dest.tab
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = { viewModel.selectTab(dest.tab) },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                contentDescription = stringResource(dest.labelRes)
                                            )
                                        },
                                        label = { Text(text = stringResource(dest.labelRes)) },
                                        modifier = Modifier.testTag(dest.testTag)
                                    )
                                }
                            }
                            VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            contentAlignment = Alignment.TopCenter
                        ) {
                            val contentModifier = Modifier
                                .fillMaxSize()
                                .widthIn(max = 840.dp)

                            when (uiState.selectedTab) {
                                MainTab.DASHBOARD -> DashboardScreen(
                                    uiState = uiState,
                                    onCancelScan = viewModel::cancelScan,
                                    onOpenModule = viewModel::openModuleFromDashboard,
                                    modifier = contentModifier
                                )

                                MainTab.FOLDERS -> {
                                    val scanResult = uiState.scanResult
                                    val breadcrumbNodes = remember(scanResult, uiState.folderBreadcrumbPaths) {
                                        if (scanResult != null) {
                                            viewModel.resolveBreadcrumbNodes(scanResult, uiState.folderBreadcrumbPaths)
                                        } else {
                                            emptyList()
                                        }
                                    }
                                    val currentFolder = remember(scanResult, uiState.folderBreadcrumbPaths) {
                                        if (scanResult != null) {
                                            viewModel.resolveCurrentFolder(scanResult, uiState.folderBreadcrumbPaths)
                                        } else {
                                            null
                                        }
                                    }
                                    FolderExplorerScreen(
                                        scanResult = scanResult,
                                        breadcrumbNodes = breadcrumbNodes,
                                        currentFolder = currentFolder,
                                        viewMode = uiState.viewMode,
                                        sortOption = uiState.sortOption,
                                        hideHiddenFiles = uiState.hideHiddenFiles,
                                        thumbnailCache = viewModel.thumbnailCache,
                                        onSelectViewMode = viewModel::selectViewMode,
                                        onSelectSortOption = viewModel::selectSortOption,
                                        onToggleHideHidden = viewModel::toggleHideHiddenFiles,
                                        onNavigateIntoFolder = viewModel::navigateIntoFolder,
                                        onBreadcrumbClick = viewModel::navigateToBreadcrumbIndex,
                                        onNavigateUp = viewModel::navigateUpFolder,
                                        onInspectItem = viewModel::inspectItem,
                                        modifier = contentModifier
                                    )
                                }

                                MainTab.CATEGORIES -> CategoriesScreen(
                                    scanResult = uiState.scanResult,
                                    selectedCategory = uiState.selectedCategory,
                                    selectedOtherExtension = uiState.selectedOtherExtension,
                                    searchQuery = uiState.categorySearchQuery,
                                    viewMode = uiState.viewMode,
                                    sortOption = uiState.sortOption,
                                    hideHiddenFiles = uiState.hideHiddenFiles,
                                    thumbnailCache = viewModel.thumbnailCache,
                                    onSelectViewMode = viewModel::selectViewMode,
                                    onSelectSortOption = viewModel::selectSortOption,
                                    onToggleHideHidden = viewModel::toggleHideHiddenFiles,
                                    onSelectCategory = viewModel::selectCategory,
                                    onSelectOtherExtension = viewModel::selectOtherExtension,
                                    onSearchQueryChange = viewModel::updateCategorySearch,
                                    onInspectItem = viewModel::inspectItem,
                                    modifier = contentModifier
                                )

                                MainTab.TOOLS -> ToolsScreen(
                                    uiState = uiState,
                                    thumbnailCache = viewModel.thumbnailCache,
                                    onSelectToolModule = viewModel::selectToolModule,
                                    onSelectViewMode = viewModel::selectViewMode,
                                    onSelectSortOption = viewModel::selectSortOption,
                                    onToggleHideHidden = viewModel::toggleHideHiddenFiles,
                                    onSelectLargestFilter = viewModel::selectLargestFilter,
                                    onSelectRecentsEmptySubTab = viewModel::selectRecentsEmptySubTab,
                                    onSelectRecentWindow = viewModel::selectRecentWindow,
                                    onGrantUsageAccessClick = {
                                        runCatching {
                                            context.startActivity(PermissionChecker.buildUsageAccessIntent(context))
                                        }
                                    },
                                    onRefreshAppsClick = viewModel::refreshAppStorageStats,
                                    onInspectItem = viewModel::inspectItem,
                                    modifier = contentModifier
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    val inspectableItem = uiState.selectedInspectableItem
    if (inspectableItem != null) {
        ItemDetailsBottomSheet(
            item = inspectableItem,
            onDismiss = viewModel::dismissInspectableItem,
            onCopyPath = ::copyPathToClipboard
        )
    }
}

@Composable
private fun LanguageSwitcherAction() {
    val context = LocalContext.current
    var menuExpanded by remember { mutableStateOf(false) }
    val activeLanguage = remember(menuExpanded) {
        AppLanguageManager.getCurrentLanguage(context)
    }

    Box {
        IconButton(
            onClick = { menuExpanded = true },
            modifier = Modifier.testTag("language_switcher_button")
        ) {
            Icon(
                imageVector = Icons.Outlined.Language,
                contentDescription = stringResource(R.string.language_action),
                modifier = Modifier.size(22.dp)
            )
        }
        DropdownMenu(
            expanded = menuExpanded,
            onDismissRequest = { menuExpanded = false }
        ) {
            LanguageOptionItem(
                label = stringResource(R.string.language_system),
                selected = activeLanguage == AppLanguage.SYSTEM,
                testTag = "language_option_system",
                onClick = {
                    menuExpanded = false
                    AppLanguageManager.setLanguage(context, AppLanguage.SYSTEM)
                }
            )
            LanguageOptionItem(
                label = stringResource(R.string.language_pt_br),
                selected = activeLanguage == AppLanguage.PORTUGUESE,
                testTag = "language_option_pt_br",
                onClick = {
                    menuExpanded = false
                    AppLanguageManager.setLanguage(context, AppLanguage.PORTUGUESE)
                }
            )
            LanguageOptionItem(
                label = stringResource(R.string.language_en),
                selected = activeLanguage == AppLanguage.ENGLISH,
                testTag = "language_option_en",
                onClick = {
                    menuExpanded = false
                    AppLanguageManager.setLanguage(context, AppLanguage.ENGLISH)
                }
            )
        }
    }
}

@Composable
private fun LanguageOptionItem(
    label: String,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    DropdownMenuItem(
        text = { Text(text = label) },
        trailingIcon = if (selected) {
            {
                Icon(
                    imageVector = Icons.Outlined.Check,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
            }
        } else {
            null
        },
        onClick = onClick,
        modifier = Modifier.testTag(testTag)
    )
}
