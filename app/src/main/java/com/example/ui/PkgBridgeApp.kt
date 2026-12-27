package com.example.ui

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeveloperBoard
import androidx.compose.material.icons.filled.FolderCopy
import androidx.compose.material.icons.filled.Gamepad
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.outlined.DeveloperBoard
import androidx.compose.material.icons.outlined.FolderCopy
import androidx.compose.material.icons.outlined.Gamepad
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ui.screens.BridgeScreen
import com.example.ui.screens.ControlsScreen
import com.example.ui.screens.GamePlayScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.PackageDetailScreen
import com.example.ui.screens.PlayMenuScreen
import com.example.ui.screens.SaveDataScreen
import com.example.ui.state.MainViewModel
import com.example.ui.theme.CobaltContainer
import com.example.ui.theme.CobaltPrimaryBright
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.SurfaceDark

object AppRoutes {
    const val LIBRARY = "library"
    const val CONTROLS = "controls"
    const val SAVEDATA = "savedata"
    const val BRIDGE = "bridge"
    const val DETAIL = "package_detail"
    const val PLAY_MENU = "play_menu"
    const val PLAY = "game_play"
}

private data class NavTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val mainTabs = listOf(
    NavTab(AppRoutes.LIBRARY, "Biblioteca", Icons.Filled.FolderCopy, Icons.Outlined.FolderCopy, "nav_library"),
    NavTab(AppRoutes.CONTROLS, "Controles", Icons.Filled.Gamepad, Icons.Outlined.Gamepad, "nav_controls"),
    NavTab(AppRoutes.SAVEDATA, "Save Data", Icons.Filled.Save, Icons.Outlined.Save, "nav_savedata"),
    NavTab(AppRoutes.BRIDGE, "Ponte", Icons.Filled.DeveloperBoard, Icons.Outlined.DeveloperBoard, "nav_bridge")
)

@Composable
fun PkgBridgeApp(viewModel: MainViewModel) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: AppRoutes.LIBRARY
    val showNavigationChrome = currentRoute != AppRoutes.DETAIL &&
        currentRoute != AppRoutes.PLAY_MENU &&
        currentRoute != AppRoutes.PLAY

    val allPackages by viewModel.allPackages.collectAsStateWithLifecycle()
    val filteredPackages by viewModel.filteredPackages.collectAsStateWithLifecycle()
    val scanProgress by viewModel.scanProgress.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val activeFilter by viewModel.activeFilter.collectAsStateWithLifecycle()
    val lastPkgFolderUri by viewModel.lastPkgFolderUri.collectAsStateWithLifecycle()
    val standaloneSfo by viewModel.standaloneSfoEntries.collectAsStateWithLifecycle()
    val selectedPackage by viewModel.selectedPackage.collectAsStateWithLifecycle()

    val inputConfig by viewModel.inputConfig.collectAsStateWithLifecycle()
    val capturingButton by viewModel.capturingButton.collectAsStateWithLifecycle()
    val lastCapturedKey by viewModel.lastCapturedKeyEvent.collectAsStateWithLifecycle()

    val saveDataInfo by viewModel.saveDataInfo.collectAsStateWithLifecycle()
    val bridgeModules by viewModel.bridgeModules.collectAsStateWithLifecycle()
    val bridgeLogs by viewModel.bridgeLogs.collectAsStateWithLifecycle()
    val lastLaunchReport by viewModel.lastLaunchReport.collectAsStateWithLifecycle()
    val isLaunching by viewModel.isLaunching.collectAsStateWithLifecycle()
    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()
    val pressedGameButtons by viewModel.pressedGameButtons.collectAsStateWithLifecycle()
    val lastGameInputLabel by viewModel.lastGameInputLabel.collectAsStateWithLifecycle()
    val videoSurfaceStatus by viewModel.videoSurfaceStatus.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(statusMessage) {
        val msg = statusMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearStatusMessage()
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 840.dp && showNavigationChrome

        Scaffold(
            containerColor = ObsidianBackground,
            contentWindowInsets = if (currentRoute == AppRoutes.PLAY) WindowInsets(0, 0, 0, 0) else WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (showNavigationChrome && !useRail) {
                    NavigationBar(containerColor = SurfaceDark) {
                        mainTabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(tab.route) {
                                        popUpTo(AppRoutes.LIBRARY) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label, maxLines = 1) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = CobaltPrimaryBright,
                                    selectedTextColor = Color.White,
                                    indicatorColor = CobaltContainer
                                ),
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = SurfaceDark,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        mainTabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(tab.route) {
                                        popUpTo(AppRoutes.LIBRARY) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = CobaltPrimaryBright,
                                    selectedTextColor = Color.White,
                                    indicatorColor = CobaltContainer
                                ),
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = AppRoutes.LIBRARY,
                    modifier = Modifier.weight(1f)
                ) {
                    composable(AppRoutes.LIBRARY) {
                        LibraryScreen(
                            packages = filteredPackages,
                            totalCount = allPackages.size,
                            validCount = allPackages.count { it.isValidHeader },
                            saveSlotCount = saveDataInfo.slots.size,
                            scanProgress = scanProgress,
                            searchQuery = searchQuery,
                            activeFilter = activeFilter,
                            hasLastFolder = !lastPkgFolderUri.isNullOrBlank(),
                            standaloneSfoEntries = standaloneSfo,
                            onSearchChange = viewModel::setSearchQuery,
                            onFilterChange = viewModel::setFilter,
                            onFolderPicked = viewModel::onFolderSelected,
                            onSinglePkgPicked = viewModel::onSinglePkgSelected,
                            onStandaloneSfoPicked = viewModel::onStandaloneSfoSelected,
                            onClearStandaloneSfo = viewModel::clearStandaloneSfo,
                            onRescanLastFolder = viewModel::rescanLastFolder,
                            onPackageClick = { pkg ->
                                viewModel.selectPackage(pkg.uriString)
                                navController.navigate(AppRoutes.DETAIL)
                            },
                            onPlayPackage = { pkg ->
                                viewModel.selectPackage(pkg.uriString)
                                navController.navigate(AppRoutes.PLAY_MENU)
                            },
                            onClearLibrary = viewModel::clearLibrary
                        )
                    }

                    composable(AppRoutes.DETAIL) {
                        val pkg = selectedPackage
                        if (pkg == null) {
                            LaunchedEffect(Unit) { navController.popBackStack() }
                        } else {
                            PackageDetailScreen(
                                pkg = pkg,
                                isLaunching = isLaunching,
                                onBack = { navController.popBackStack() },
                                onPlayGame = {
                                    viewModel.selectPackage(it.uriString)
                                    navController.navigate(AppRoutes.PLAY_MENU)
                                },
                                onLaunchBridge = viewModel::prepareAndLaunchBridge,
                                onUpdateCoverArt = viewModel::updateCoverArt,
                                onCreateSaveSlot = viewModel::createSaveSlot,
                                onDeleteFromLibrary = viewModel::removePackage,
                                onOpenBridgeLogs = {
                                    navController.navigate(AppRoutes.BRIDGE) {
                                        popUpTo(AppRoutes.LIBRARY) { saveState = true }
                                        launchSingleTop = true
                                    }
                                }
                            )
                        }
                    }

                    composable(AppRoutes.PLAY_MENU) {
                        val pkg = selectedPackage
                        if (pkg == null) {
                            LaunchedEffect(Unit) { navController.popBackStack() }
                        } else {
                            PlayMenuScreen(
                                pkg = pkg,
                                inputConfig = inputConfig,
                                hasSaveSlot = saveDataInfo.slots.any {
                                    it.titleId.equals(pkg.titleId, ignoreCase = true)
                                },
                                onBack = { navController.popBackStack() },
                                onStartGame = {
                                    viewModel.startGameSession(pkg)
                                    navController.navigate(AppRoutes.PLAY)
                                },
                                onToggleTouchOverlay = viewModel::setTouchOverlayEnabled,
                                onToggleVibration = viewModel::setVibrationEnabled,
                                onOpenControls = {
                                    navController.navigate(AppRoutes.CONTROLS) {
                                        popUpTo(AppRoutes.LIBRARY) { saveState = true }
                                        launchSingleTop = true
                                    }
                                },
                                onOpenBridgeLogs = {
                                    navController.navigate(AppRoutes.BRIDGE) {
                                        popUpTo(AppRoutes.LIBRARY) { saveState = true }
                                        launchSingleTop = true
                                    }
                                }
                            )
                        }
                    }

                    composable(AppRoutes.PLAY) {
                        val pkg = selectedPackage
                        if (pkg == null) {
                            LaunchedEffect(Unit) {
                                viewModel.endGameSession()
                                navController.popBackStack()
                            }
                        } else {
                            GamePlayScreen(
                                pkg = pkg,
                                inputConfig = inputConfig,
                                pressedButtons = pressedGameButtons,
                                lastInputLabel = lastGameInputLabel,
                                surfaceStatus = videoSurfaceStatus,
                                onSurfaceCreated = viewModel::onVideoSurfaceCreated,
                                onSurfaceDestroyed = viewModel::onVideoSurfaceDestroyed,
                                onVirtualButtonChanged = viewModel::onVirtualButtonChanged,
                                onVirtualAnalogChanged = viewModel::onVirtualAnalogChanged,
                                onToggleTouchOverlay = {
                                    viewModel.setTouchOverlayEnabled(!inputConfig.touchOverlayEnabled)
                                },
                                onChangeTouchStyle = viewModel::setTouchStyle,
                                onOpenLogs = {
                                    viewModel.endGameSession()
                                    navController.navigate(AppRoutes.BRIDGE) {
                                        popUpTo(AppRoutes.LIBRARY) { saveState = true }
                                        launchSingleTop = true
                                    }
                                },
                                onExit = {
                                    viewModel.endGameSession()
                                    navController.popBackStack()
                                }
                            )
                        }
                    }

                    composable(AppRoutes.CONTROLS) {
                        ControlsScreen(
                            config = inputConfig,
                            capturingButton = capturingButton,
                            lastCapturedKey = lastCapturedKey,
                            onSelectProfile = viewModel::selectProfile,
                            onStartCapture = viewModel::startKeyCapture,
                            onCancelCapture = viewModel::cancelKeyCapture,
                            onAssignManualKey = viewModel::assignKeyManually,
                            onUpdateDeadzones = viewModel::updateDeadzones,
                            onVibrationChange = viewModel::setVibrationEnabled,
                            onTouchOverlayChange = viewModel::setTouchOverlayEnabled,
                            onTouchStyleChange = viewModel::setTouchStyle,
                            onTouchAppearanceChange = viewModel::updateTouchAppearance,
                            onResetDefaults = viewModel::resetControllerDefaults
                        )
                    }

                    composable(AppRoutes.SAVEDATA) {
                        SaveDataScreen(
                            saveDataInfo = saveDataInfo,
                            onRefresh = viewModel::refreshSaveData,
                            onLinkExternalFolder = viewModel::onExternalSaveFolderSelected,
                            onUnlinkExternalFolder = viewModel::unlinkExternalSaveFolder,
                            onCreateSlot = viewModel::createSaveSlot,
                            onDeleteSlot = viewModel::deleteSaveSlot,
                            onExportSlot = viewModel::exportSlotToDestination
                        )
                    }

                    composable(AppRoutes.BRIDGE) {
                        BridgeScreen(
                            modules = bridgeModules,
                            lastReport = lastLaunchReport,
                            logs = bridgeLogs,
                            onClearLogs = viewModel::clearBridgeLogs
                        )
                    }
                }
            }
        }
    }
}
