package com.example

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.LockConfig
import com.example.ui.MainViewModel
import com.example.ui.Screen
import com.example.ui.components.FirstLaunchSecurityDialog
import com.example.ui.screens.AppDetailScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.ApplockifyTheme

class MainActivity : FragmentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val snackbarHostState = remember { SnackbarHostState() }

            LaunchedEffect(uiState.statusMessage) {
                uiState.statusMessage?.let { msg ->
                    snackbarHostState.showSnackbar(
                        message = msg,
                        duration = SnackbarDuration.Short
                    )
                    viewModel.clearStatusMessage()
                }
            }

            ApplockifyTheme(
                themeMode = uiState.themeMode,
                palette = uiState.themePalette
            ) {
                Scaffold(
                    snackbarHost = {
                        SnackbarHost(
                            hostState = snackbarHostState,
                            modifier = Modifier.navigationBarsPadding()
                        )
                    },
                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                    modifier = Modifier.fillMaxSize()
                ) { _ ->
                    AnimatedContent(
                        targetState = uiState.currentScreen,
                        transitionSpec = {
                            if (targetState is Screen.AppDetails || targetState is Screen.Settings) {
                                slideInHorizontally { width -> width } togetherWith
                                        slideOutHorizontally { width -> -width }
                            } else {
                                slideInHorizontally { width -> -width } togetherWith
                                        slideOutHorizontally { width -> width }
                            }
                        },
                        modifier = Modifier.fillMaxSize(),
                        label = "ScreenTransition"
                    ) { screen ->
                        when (screen) {
                            is Screen.Home -> {
                                HomeScreen(
                                    uiState = uiState,
                                    onSearchQueryChanged = { viewModel.setSearchQuery(it) },
                                    onFilterSelected = { viewModel.setSelectedFilter(it) },
                                    onSortOrderSelected = { viewModel.setSortOrder(it) },
                                    onToggleAppLock = { viewModel.toggleAppLock(it) },
                                    onAppClicked = { viewModel.openAppDetails(it) },
                                    onAppLongClicked = { viewModel.enterSelectionMode(it.packageName) },
                                    onToggleSelection = { viewModel.toggleSelection(it) },
                                    onSelectAll = { viewModel.selectAll() },
                                    onUnselectAll = { viewModel.unselectAll() },
                                    onLockSelected = { viewModel.lockSelectedApps() },
                                    onUnlockSelected = { viewModel.unlockSelectedApps() },
                                    onOpenSettings = { viewModel.openSettings() },
                                    onRefreshApps = { viewModel.refreshApps() },
                                    onSetupRequirementClicked = { viewModel.openMissingRequirementSettings() }
                                )
                            }
                            is Screen.AppDetails -> {
                                val selectedApp = uiState.selectedAppForDetails
                                if (selectedApp != null) {
                                    AppDetailScreen(
                                        app = selectedApp,
                                        isSetupComplete = uiState.isSetupComplete,
                                        onBackClicked = { viewModel.navigateBack() },
                                        onSaveConfig = { config: LockConfig ->
                                            viewModel.updateLockConfig(selectedApp.packageName, config)
                                        },
                                        onMissingSetupClicked = { viewModel.openMissingRequirementSettings() },
                                        onShowMessage = { viewModel.showStatusMessage(it) }
                                    )
                                } else {
                                    viewModel.navigateBack()
                                }
                            }
                            is Screen.Settings -> {
                                SettingsScreen(
                                    uiState = uiState,
                                    onBackClicked = { viewModel.navigateBack() },
                                    onSelectThemeMode = { viewModel.setThemeMode(it) },
                                    onSelectThemePalette = { viewModel.setThemePalette(it) },
                                    onRefreshPermissions = { viewModel.refreshSecurityAndPermissions() }
                                )
                            }
                        }
                    }

                    if (!uiState.isFirstLaunchCompleted) {
                        FirstLaunchSecurityDialog(
                            isDeviceSecure = uiState.isDeviceSecure,
                            permissionStatus = uiState.permissionStatus,
                            onDismiss = { viewModel.completeFirstLaunch() }
                        )
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshSecurityAndPermissions()
    }
}
