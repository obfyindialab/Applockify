package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.preferences.AppLockPreferences
import com.example.data.repository.AppRepository
import com.example.model.AppFilter
import com.example.model.AppInfo
import com.example.model.AppSortOrder
import com.example.model.LockConfig
import com.example.model.ThemeMode
import com.example.model.ThemePalette
import com.example.security.BiometricStatus
import com.example.security.PermissionManager
import com.example.security.PermissionStatus
import com.example.security.SecurityManager
import com.example.security.SetupRequirement
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed class Screen {
    data object Home : Screen()
    data class AppDetails(val packageName: String) : Screen()
    data object Settings : Screen()
}

data class MainUiState(
    val currentScreen: Screen = Screen.Home,
    val allApps: List<AppInfo> = emptyList(),
    val filteredApps: List<AppInfo> = emptyList(),
    val isLoadingApps: Boolean = true,
    val searchQuery: String = "",
    val selectedFilter: AppFilter = AppFilter.ALL,
    val sortOrder: AppSortOrder = AppSortOrder.NAME_ASC,
    val isSelectionMode: Boolean = false,
    val selectedPackages: Set<String> = emptySet(),
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val themePalette: ThemePalette = ThemePalette.BLUE_GRAY,
    val isDeviceSecure: Boolean = false,
    val biometricStatus: BiometricStatus = BiometricStatus.UNAVAILABLE,
    val permissionStatus: PermissionStatus = PermissionStatus(
        hasAccessibility = false,
        hasOverlay = false
    ),
    val isFirstLaunchCompleted: Boolean = true,
    val statusMessage: String? = null,
    val selectedAppForDetails: AppInfo? = null
) {
    val missingRequirement: SetupRequirement?
        get() = if (!isDeviceSecure) {
            SetupRequirement.DEVICE_SCREEN_LOCK
        } else if (!permissionStatus.hasAccessibility) {
            SetupRequirement.ACCESSIBILITY_SERVICE
        } else if (!permissionStatus.hasOverlay) {
            SetupRequirement.OVERLAY_PERMISSION
        } else {
            null
        }

    val isSetupComplete: Boolean
        get() = missingRequirement == null
}

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = AppRepository(application)
    private val preferences = AppLockPreferences(application)

    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    init {
        loadPreferences()
        refreshSecurityAndPermissions()
        refreshApps()
        observeApps()
    }

    private fun loadPreferences() {
        viewModelScope.launch {
            preferences.themeMode.collectLatest { mode ->
                _uiState.update { it.copy(themeMode = mode) }
            }
        }
        viewModelScope.launch {
            preferences.themePalette.collectLatest { palette ->
                _uiState.update { it.copy(themePalette = palette) }
            }
        }
        viewModelScope.launch {
            preferences.isFirstLaunchCompleted.collectLatest { completed ->
                _uiState.update { it.copy(isFirstLaunchCompleted = completed) }
            }
        }
    }

    fun refreshSecurityAndPermissions() {
        val app = getApplication<Application>()
        val isSecure = SecurityManager.isDeviceSecure(app)
        val bioStatus = SecurityManager.getBiometricStatus(app)
        val permStatus = PermissionManager.getOverallStatus(app)

        _uiState.update {
            it.copy(
                isDeviceSecure = isSecure,
                biometricStatus = bioStatus,
                permissionStatus = permStatus
            )
        }
    }

    private fun observeApps() {
        viewModelScope.launch {
            repository.getAppsFlow().collectLatest { apps ->
                _uiState.update { state ->
                    val filtered = applyFilterAndSort(apps, state.searchQuery, state.selectedFilter, state.sortOrder)
                    val currentScreen = state.currentScreen
                    val updatedSelectedDetails = if (currentScreen is Screen.AppDetails) {
                        apps.find { it.packageName == currentScreen.packageName }
                    } else null

                    state.copy(
                        allApps = apps,
                        filteredApps = filtered,
                        isLoadingApps = false,
                        selectedAppForDetails = updatedSelectedDetails ?: state.selectedAppForDetails
                    )
                }
            }
        }
    }

    private fun applyFilterAndSort(
        apps: List<AppInfo>,
        query: String,
        filter: AppFilter,
        sort: AppSortOrder
    ): List<AppInfo> {
        val queryClean = query.trim().lowercase()
        return apps
            .filter { app ->
                val matchesQuery = queryClean.isEmpty() ||
                        app.appName.lowercase().contains(queryClean) ||
                        app.packageName.lowercase().contains(queryClean)

                val matchesFilter = when (filter) {
                    AppFilter.ALL -> true
                    AppFilter.LOCKED -> app.isLocked
                    AppFilter.UNLOCKED -> !app.isLocked
                    AppFilter.USER -> !app.isSystemApp
                    AppFilter.SYSTEM -> app.isSystemApp
                }
                matchesQuery && matchesFilter
            }
            .sortedWith { a, b ->
                when (sort) {
                    AppSortOrder.NAME_ASC -> a.appName.compareTo(b.appName, ignoreCase = true)
                    AppSortOrder.NAME_DESC -> b.appName.compareTo(a.appName, ignoreCase = true)
                    AppSortOrder.LOCKED_FIRST -> {
                        val cmp = b.isLocked.compareTo(a.isLocked)
                        if (cmp != 0) cmp else a.appName.compareTo(b.appName, ignoreCase = true)
                    }
                    AppSortOrder.PACKAGE_NAME -> a.packageName.compareTo(b.packageName, ignoreCase = true)
                }
            }
    }

    fun setSearchQuery(query: String) {
        _uiState.update { state ->
            state.copy(
                searchQuery = query,
                filteredApps = applyFilterAndSort(state.allApps, query, state.selectedFilter, state.sortOrder)
            )
        }
    }

    fun setSelectedFilter(filter: AppFilter) {
        _uiState.update { state ->
            state.copy(
                selectedFilter = filter,
                filteredApps = applyFilterAndSort(state.allApps, state.searchQuery, filter, state.sortOrder)
            )
        }
    }

    fun setSortOrder(order: AppSortOrder) {
        _uiState.update { state ->
            state.copy(
                sortOrder = order,
                filteredApps = applyFilterAndSort(state.allApps, state.searchQuery, state.selectedFilter, order)
            )
        }
    }

    fun toggleAppLock(packageName: String) {
        viewModelScope.launch {
            val app = _uiState.value.allApps.find { it.packageName == packageName } ?: return@launch
            val willLock = !app.isLocked

            // Rule 1: Switch must remain locked until setup is complete
            if (willLock) {
                val missing = _uiState.value.missingRequirement
                if (missing != null) {
                    showStatusMessage(missing.description)
                    PermissionManager.openSettingsForRequirement(getApplication(), missing)
                    return@launch
                }
            }

            repository.setAppLock(packageName, willLock)
            val msg = if (willLock) "${app.appName} protected" else "${app.appName} unprotected"
            showStatusMessage(msg)
        }
    }

    fun updateLockConfig(packageName: String, config: LockConfig) {
        viewModelScope.launch {
            if (config.isLocked) {
                val missing = _uiState.value.missingRequirement
                if (missing != null) {
                    showStatusMessage(missing.description)
                    PermissionManager.openSettingsForRequirement(getApplication(), missing)
                    return@launch
                }
            }

            repository.updateLockConfig(packageName, config)
            val app = _uiState.value.allApps.find { it.packageName == packageName }
            _uiState.update { state ->
                state.copy(
                    selectedAppForDetails = app?.copy(lockConfig = config)
                )
            }
            showStatusMessage("Settings saved for ${app?.appName ?: "app"}")
        }
    }

    fun openMissingRequirementSettings() {
        val missing = _uiState.value.missingRequirement ?: return
        PermissionManager.openSettingsForRequirement(getApplication(), missing)
    }

    fun toggleSelection(packageName: String) {
        _uiState.update { state ->
            val set = state.selectedPackages.toMutableSet()
            if (set.contains(packageName)) {
                set.remove(packageName)
            } else {
                set.add(packageName)
            }
            state.copy(
                selectedPackages = set,
                isSelectionMode = set.isNotEmpty()
            )
        }
    }

    fun enterSelectionMode(packageName: String) {
        _uiState.update { state ->
            state.copy(
                isSelectionMode = true,
                selectedPackages = setOf(packageName)
            )
        }
    }

    fun selectAll() {
        _uiState.update { state ->
            val allVisible = state.filteredApps.map { it.packageName }.toSet()
            state.copy(
                isSelectionMode = true,
                selectedPackages = allVisible
            )
        }
    }

    fun unselectAll() {
        _uiState.update { state ->
            state.copy(
                isSelectionMode = false,
                selectedPackages = emptySet()
            )
        }
    }

    fun lockSelectedApps() {
        val selected = _uiState.value.selectedPackages.toList()
        if (selected.isEmpty()) return

        val missing = _uiState.value.missingRequirement
        if (missing != null) {
            showStatusMessage(missing.description)
            PermissionManager.openSettingsForRequirement(getApplication(), missing)
            return
        }

        viewModelScope.launch {
            repository.setMultipleAppsLock(selected, true)
            showStatusMessage("Locked ${selected.size} applications")
            unselectAll()
        }
    }

    fun unlockSelectedApps() {
        val selected = _uiState.value.selectedPackages.toList()
        if (selected.isEmpty()) return
        viewModelScope.launch {
            repository.setMultipleAppsLock(selected, false)
            showStatusMessage("Unlocked ${selected.size} applications")
            unselectAll()
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            preferences.setThemeMode(mode)
        }
    }

    fun setThemePalette(palette: ThemePalette) {
        viewModelScope.launch {
            preferences.setThemePalette(palette)
            showStatusMessage("Theme updated: ${palette.label}")
        }
    }

    fun completeFirstLaunch() {
        viewModelScope.launch {
            preferences.setFirstLaunchCompleted(true)
        }
    }

    fun openAppDetails(appInfo: AppInfo) {
        _uiState.update {
            it.copy(
                currentScreen = Screen.AppDetails(appInfo.packageName),
                selectedAppForDetails = appInfo
            )
        }
    }

    fun openSettings() {
        refreshSecurityAndPermissions()
        _uiState.update { it.copy(currentScreen = Screen.Settings) }
    }

    fun navigateBack(): Boolean {
        return if (_uiState.value.currentScreen != Screen.Home) {
            _uiState.update {
                it.copy(
                    currentScreen = Screen.Home,
                    selectedAppForDetails = null
                )
            }
            true
        } else if (_uiState.value.isSelectionMode) {
            unselectAll()
            true
        } else {
            false
        }
    }

    fun refreshApps() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingApps = true) }
            try {
                repository.refreshInstalledApps()
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                _uiState.update { it.copy(isLoadingApps = false) }
                showStatusMessage("Applications refreshed")
            }
        }
    }

    fun showStatusMessage(message: String) {
        _uiState.update { it.copy(statusMessage = message) }
    }

    fun clearStatusMessage() {
        _uiState.update { it.copy(statusMessage = null) }
    }
}
