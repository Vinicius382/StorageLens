package com.example.ui.viewmodel

import android.app.Application
import androidx.compose.runtime.Immutable
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.media.RamThumbnailCache
import com.example.data.scanner.AppStorageScanner
import com.example.data.scanner.PermissionChecker
import com.example.data.scanner.StorageScanner
import com.example.domain.model.AppStorageEntry
import com.example.domain.model.DiskScanResult
import com.example.domain.model.FileCategory
import com.example.domain.model.FolderNode
import com.example.domain.model.InspectableItem
import com.example.domain.model.ScanProgress
import com.example.domain.model.VolumeStorageInfo
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class MainTab {
    DASHBOARD,
    FOLDERS,
    CATEGORIES,
    TOOLS
}

enum class ToolModule {
    LARGEST,
    DUPLICATES,
    RECENTS_EMPTY,
    APPS
}

enum class ViewMode {
    DETAILED_LIST,
    COMPACT_LIST,
    GRID,
    TREEMAP
}

enum class SortOption {
    SIZE_DESC,
    SIZE_ASC,
    NAME_ASC,
    DATE_DESC,
    FILE_COUNT_DESC
}

enum class GlobalSearchScope {
    ALL,
    FOLDERS,
    FILES
}

enum class LargestFilter(val minBytes: Long, val limitCount: Int?) {
    TOP_100(minBytes = 0L, limitCount = 100),
    OVER_50_MB(minBytes = 50L * 1024L * 1024L, limitCount = null),
    OVER_100_MB(minBytes = 100L * 1024L * 1024L, limitCount = null)
}

enum class RecentsEmptySubTab {
    RECENTS,
    EMPTY_ITEMS
}

enum class RecentWindow(val days: Int) {
    DAYS_7(7),
    DAYS_30(30)
}

enum class ScanStatus {
    IDLE,
    SCANNING,
    COMPLETED,
    CANCELLED
}

@Immutable
data class DiskInspectorUiState(
    val hasStoragePermission: Boolean = false,
    val hasUsageStatsPermission: Boolean = false,
    val selectedTab: MainTab = MainTab.DASHBOARD,
    val selectedToolModule: ToolModule = ToolModule.LARGEST,
    val viewMode: ViewMode = ViewMode.DETAILED_LIST,
    val sortOption: SortOption = SortOption.SIZE_DESC,
    val hideHiddenFiles: Boolean = true,
    val isGlobalSearchOpen: Boolean = false,
    val globalSearchQuery: String = "",
    val globalSearchScope: GlobalSearchScope = GlobalSearchScope.ALL,
    val scanStatus: ScanStatus = ScanStatus.IDLE,
    val scanProgress: ScanProgress = ScanProgress(),
    val volumePreview: VolumeStorageInfo = VolumeStorageInfo("/storage/emulated/0", 0L, 0L, 0L),
    val scanResult: DiskScanResult? = null,
    val folderBreadcrumbPaths: List<String> = emptyList(),
    val selectedCategory: FileCategory? = null,
    val selectedOtherExtension: String? = null,
    val categorySearchQuery: String = "",
    val largestFilter: LargestFilter = LargestFilter.TOP_100,
    val recentsEmptySubTab: RecentsEmptySubTab = RecentsEmptySubTab.RECENTS,
    val recentWindow: RecentWindow = RecentWindow.DAYS_7,
    val appStorageEntries: List<AppStorageEntry> = emptyList(),
    val isLoadingApps: Boolean = false,
    val selectedInspectableItem: InspectableItem? = null
)

class DiskInspectorViewModel(application: Application) : AndroidViewModel(application) {

    private val storageScanner = StorageScanner()
    private val appStorageScanner = AppStorageScanner()
    val thumbnailCache = RamThumbnailCache()

    private val _uiState = MutableStateFlow(
        DiskInspectorUiState(
            hasStoragePermission = PermissionChecker.hasAllFilesAccess(),
            hasUsageStatsPermission = PermissionChecker.hasUsageStatsAccess(application),
            volumePreview = storageScanner.readVolumeStorageInfo()
        )
    )
    val uiState: StateFlow<DiskInspectorUiState> = _uiState.asStateFlow()

    private var scanJob: Job? = null
    private var appStatsJob: Job? = null

    init {
        if (_uiState.value.hasStoragePermission) {
            startScan()
        }
        if (_uiState.value.hasUsageStatsPermission) {
            refreshAppStorageStats()
        }
    }

    override fun onCleared() {
        super.onCleared()
        thumbnailCache.clear()
    }

    fun refreshPermissionsOnResume() {
        val context = getApplication<Application>()
        val storageGranted = PermissionChecker.hasAllFilesAccess()
        val usageGranted = PermissionChecker.hasUsageStatsAccess(context)
        val previous = _uiState.value

        _uiState.update { state ->
            state.copy(
                hasStoragePermission = storageGranted,
                hasUsageStatsPermission = usageGranted,
                volumePreview = storageScanner.readVolumeStorageInfo()
            )
        }

        if (storageGranted && previous.scanStatus == ScanStatus.IDLE && previous.scanResult == null) {
            startScan()
        }
        if (usageGranted && (!previous.hasUsageStatsPermission || previous.appStorageEntries.isEmpty())) {
            refreshAppStorageStats()
        } else if (!usageGranted && previous.appStorageEntries.isNotEmpty()) {
            _uiState.update { it.copy(appStorageEntries = emptyList(), isLoadingApps = false) }
        }
    }

    fun startScan() {
        if (!PermissionChecker.hasAllFilesAccess()) {
            _uiState.update { it.copy(hasStoragePermission = false) }
            return
        }

        scanJob?.cancel()
        thumbnailCache.clear()
        val volumeInfo = storageScanner.readVolumeStorageInfo()
        _uiState.update { state ->
            state.copy(
                hasStoragePermission = true,
                scanStatus = ScanStatus.SCANNING,
                scanProgress = ScanProgress(currentFolderPath = volumeInfo.rootPath),
                volumePreview = volumeInfo
            )
        }

        scanJob = viewModelScope.launch {
            try {
                val result = storageScanner.scanPrimaryStorage { progress ->
                    _uiState.update { state ->
                        state.copy(scanProgress = progress)
                    }
                }
                _uiState.update { state ->
                    state.copy(
                        scanStatus = ScanStatus.COMPLETED,
                        scanResult = result,
                        volumePreview = result.volumeInfo,
                        folderBreadcrumbPaths = listOf(result.rootFolder.fullPath)
                    )
                }
            } catch (_: CancellationException) {
                _uiState.update { state ->
                    state.copy(scanStatus = ScanStatus.CANCELLED)
                }
            }
        }
    }

    fun cancelScan() {
        scanJob?.cancel()
        scanJob = null
        _uiState.update { state ->
            if (state.scanStatus == ScanStatus.SCANNING) {
                state.copy(scanStatus = ScanStatus.CANCELLED)
            } else {
                state
            }
        }
    }

    fun refreshAppStorageStats() {
        val context = getApplication<Application>()
        if (!PermissionChecker.hasUsageStatsAccess(context)) {
            _uiState.update { it.copy(hasUsageStatsPermission = false, isLoadingApps = false) }
            return
        }

        appStatsJob?.cancel()
        _uiState.update { it.copy(hasUsageStatsPermission = true, isLoadingApps = true) }
        appStatsJob = viewModelScope.launch {
            try {
                val entries = appStorageScanner.loadAppStorageUsage(context)
                _uiState.update { it.copy(appStorageEntries = entries, isLoadingApps = false) }
            } catch (_: CancellationException) {
                _uiState.update { it.copy(isLoadingApps = false) }
            }
        }
    }

    fun selectViewMode(mode: ViewMode) {
        _uiState.update { it.copy(viewMode = mode) }
    }

    fun selectSortOption(option: SortOption) {
        _uiState.update { it.copy(sortOption = option) }
    }

    fun toggleHideHiddenFiles() {
        _uiState.update { it.copy(hideHiddenFiles = !it.hideHiddenFiles) }
    }

    fun setHideHiddenFiles(hide: Boolean) {
        _uiState.update { it.copy(hideHiddenFiles = hide) }
    }

    fun openGlobalSearch() {
        _uiState.update { it.copy(isGlobalSearchOpen = true) }
    }

    fun closeGlobalSearch() {
        _uiState.update {
            it.copy(
                isGlobalSearchOpen = false,
                globalSearchQuery = ""
            )
        }
    }

    fun updateGlobalSearchQuery(query: String) {
        _uiState.update { it.copy(globalSearchQuery = query) }
    }

    fun selectGlobalSearchScope(scope: GlobalSearchScope) {
        _uiState.update { it.copy(globalSearchScope = scope) }
    }

    fun selectTab(tab: MainTab) {
        _uiState.update { state ->
            state.copy(selectedTab = tab)
        }
        if (tab == MainTab.TOOLS &&
            _uiState.value.selectedToolModule == ToolModule.APPS &&
            _uiState.value.hasUsageStatsPermission &&
            _uiState.value.appStorageEntries.isEmpty() &&
            !_uiState.value.isLoadingApps
        ) {
            refreshAppStorageStats()
        }
    }

    fun openModuleFromDashboard(tab: MainTab, toolModule: ToolModule? = null) {
        _uiState.update { state ->
            state.copy(
                selectedTab = tab,
                selectedToolModule = toolModule ?: state.selectedToolModule,
                selectedCategory = if (tab == MainTab.CATEGORIES) null else state.selectedCategory,
                selectedOtherExtension = if (tab == MainTab.CATEGORIES) null else state.selectedOtherExtension,
                categorySearchQuery = if (tab == MainTab.CATEGORIES) "" else state.categorySearchQuery
            )
        }
        if (tab == MainTab.TOOLS &&
            toolModule == ToolModule.APPS &&
            _uiState.value.hasUsageStatsPermission &&
            _uiState.value.appStorageEntries.isEmpty() &&
            !_uiState.value.isLoadingApps
        ) {
            refreshAppStorageStats()
        }
    }

    fun selectToolModule(module: ToolModule) {
        _uiState.update { it.copy(selectedToolModule = module) }
        if (module == ToolModule.APPS &&
            _uiState.value.hasUsageStatsPermission &&
            _uiState.value.appStorageEntries.isEmpty() &&
            !_uiState.value.isLoadingApps
        ) {
            refreshAppStorageStats()
        }
    }

    fun navigateIntoFolder(folder: FolderNode) {
        _uiState.update { state ->
            val currentStack = state.folderBreadcrumbPaths
            if (currentStack.lastOrNull() == folder.fullPath) {
                state
            } else {
                state.copy(folderBreadcrumbPaths = currentStack + folder.fullPath)
            }
        }
    }

    fun jumpToFolderFromSearch(targetFolder: FolderNode) {
        val result = _uiState.value.scanResult ?: return
        val pathStack = buildBreadcrumbPathStack(result.rootFolder, targetFolder.fullPath)
        _uiState.update { state ->
            state.copy(
                isGlobalSearchOpen = false,
                globalSearchQuery = "",
                selectedTab = MainTab.FOLDERS,
                folderBreadcrumbPaths = pathStack
            )
        }
    }

    private fun buildBreadcrumbPathStack(root: FolderNode, targetFullPath: String): List<String> {
        if (root.fullPath == targetFullPath) return listOf(root.fullPath)
        val result = mutableListOf<String>()
        fun dfs(node: FolderNode): Boolean {
            result.add(node.fullPath)
            if (node.fullPath == targetFullPath) return true
            for (child in node.childrenFolders) {
                if (targetFullPath == child.fullPath || targetFullPath.startsWith("${child.fullPath}/")) {
                    if (dfs(child)) return true
                }
            }
            result.removeAt(result.lastIndex)
            return false
        }
        return if (dfs(root)) result else listOf(root.fullPath)
    }

    fun navigateToBreadcrumbIndex(index: Int) {
        _uiState.update { state ->
            val stack = state.folderBreadcrumbPaths
            if (index in stack.indices) {
                state.copy(folderBreadcrumbPaths = stack.subList(0, index + 1))
            } else {
                state
            }
        }
    }

    fun navigateUpFolder(): Boolean {
        val stack = _uiState.value.folderBreadcrumbPaths
        if (stack.size <= 1) return false
        _uiState.update { state ->
            state.copy(folderBreadcrumbPaths = state.folderBreadcrumbPaths.dropLast(1))
        }
        return true
    }

    fun resolveCurrentFolder(result: DiskScanResult, breadcrumbPaths: List<String>): FolderNode {
        var current = result.rootFolder
        if (breadcrumbPaths.size <= 1) return current
        for (i in 1 until breadcrumbPaths.size) {
            val targetPath = breadcrumbPaths[i]
            val next = current.childrenFolders.firstOrNull { it.fullPath == targetPath }
            if (next != null) {
                current = next
            } else {
                break
            }
        }
        return current
    }

    fun resolveBreadcrumbNodes(result: DiskScanResult, breadcrumbPaths: List<String>): List<FolderNode> {
        val nodes = mutableListOf(result.rootFolder)
        var current = result.rootFolder
        for (i in 1 until breadcrumbPaths.size) {
            val targetPath = breadcrumbPaths[i]
            val next = current.childrenFolders.firstOrNull { it.fullPath == targetPath }
            if (next != null) {
                nodes.add(next)
                current = next
            } else {
                break
            }
        }
        return nodes
    }

    fun selectCategory(category: FileCategory?) {
        _uiState.update { state ->
            state.copy(
                selectedCategory = category,
                selectedOtherExtension = null,
                categorySearchQuery = ""
            )
        }
    }

    fun selectOtherExtension(extensionKey: String?) {
        _uiState.update { state ->
            val next = if (state.selectedOtherExtension == extensionKey) null else extensionKey
            state.copy(selectedOtherExtension = next)
        }
    }

    fun updateCategorySearch(query: String) {
        _uiState.update { it.copy(categorySearchQuery = query) }
    }

    fun selectLargestFilter(filter: LargestFilter) {
        _uiState.update { it.copy(largestFilter = filter) }
    }

    fun selectRecentsEmptySubTab(subTab: RecentsEmptySubTab) {
        _uiState.update { it.copy(recentsEmptySubTab = subTab) }
    }

    fun selectRecentWindow(window: RecentWindow) {
        _uiState.update { it.copy(recentWindow = window) }
    }

    fun inspectItem(item: InspectableItem) {
        _uiState.update { it.copy(selectedInspectableItem = item) }
    }

    fun dismissInspectableItem() {
        _uiState.update { it.copy(selectedInspectableItem = null) }
    }
}
