package com.promyth74.armax.navigation

import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.promyth74.armax.core.theme.TacticalAmber
import com.promyth74.armax.core.theme.TacticalCyan
import com.promyth74.armax.core.theme.TacticalGreen
import com.promyth74.armax.data.ArmaxSettings
import com.promyth74.armax.data.SettingsRepository
import com.promyth74.armax.ui.ArmaxHomeScreen
import com.promyth74.armax.ui.armory.ArmoryScreen
import com.promyth74.armax.ui.common.TacticalModulePlaceholder
import com.promyth74.armax.ui.lobby.LobbyScreen
import com.promyth74.armax.ui.settings.SettingsScreen
import com.promyth74.armax.ui.splash.SplashLoadingScreen
import com.promyth74.armax.ui.studio.CustomAssetsScreen
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable

/**
 * Type-safe navigation routes modeled after `android/camera-samples` `CatalogApp.kt`.
 */
sealed interface ArmaxRoute {
    @Serializable
    data object Splash : ArmaxRoute

    @Serializable
    data object Lobby : ArmaxRoute

    @Serializable
    data object SoloArena : ArmaxRoute

    @Serializable
    data object HostLan : ArmaxRoute

    @Serializable
    data object JoinLan : ArmaxRoute

    @Serializable
    data object Armory : ArmaxRoute

    @Serializable
    data object CustomAssets : ArmaxRoute

    @Serializable
    data object HudEditor : ArmaxRoute

    @Serializable
    data object Settings : ArmaxRoute
}

@Composable
fun ArmaxNavHost() {
    val context = LocalContext.current
    val navController = rememberNavController()
    val repository = remember(context) { SettingsRepository(context) }
    val settings by repository.settingsFlow.collectAsStateWithLifecycle(initialValue = ArmaxSettings())
    val scope = rememberCoroutineScope()

    NavHost(
        navController = navController,
        startDestination = ArmaxRoute.Splash,
        enterTransition = { fadeIn() },
        exitTransition = { fadeOut() },
    ) {
        composable<ArmaxRoute.Splash> {
            SplashLoadingScreen(
                onFinished = {
                    navController.navigate(ArmaxRoute.Lobby) {
                        popUpTo(ArmaxRoute.Splash) { inclusive = true }
                    }
                },
            )
        }

        composable<ArmaxRoute.Lobby> {
            LobbyScreen(
                settings = settings,
                onSelectWeapon = { weaponId ->
                    scope.launch { repository.update { it.copy(selectedWeaponId = weaponId) } }
                },
                onSelectMode = { mode ->
                    scope.launch { repository.update { it.copy(selectedGameMode = mode) } }
                },
                onSelectRule = { rule ->
                    scope.launch { repository.update { it.copy(customMatchRule = rule) } }
                },
                onPlaySolo = { navController.navigate(ArmaxRoute.SoloArena) },
                onHostLan = { navController.navigate(ArmaxRoute.HostLan) },
                onJoinLan = { navController.navigate(ArmaxRoute.JoinLan) },
                onOpenArmory = { navController.navigate(ArmaxRoute.Armory) },
                onOpenCustomAssets = { navController.navigate(ArmaxRoute.CustomAssets) },
                onOpenHudEditor = { navController.navigate(ArmaxRoute.HudEditor) },
                onOpenSettings = { navController.navigate(ArmaxRoute.Settings) },
            )
        }

        composable<ArmaxRoute.SoloArena> {
            ArmaxHomeScreen(
                settings = settings,
                onSelectWeapon = { weaponId ->
                    scope.launch { repository.update { it.copy(selectedWeaponId = weaponId) } }
                },
                onBack = { navController.popBackStack() },
            )
        }

        composable<ArmaxRoute.HostLan> {
            TacticalModulePlaceholder(
                title = "HOST LAN (QR)",
                phaseLabel = "PHASE 5 MODULE",
                description = "Creates an offline Wi-Fi / Hotspot lobby and displays a scannable QR code with local IP, port, and match rules.",
                accent = TacticalCyan,
                onBack = { navController.popBackStack() },
            )
        }

        composable<ArmaxRoute.JoinLan> {
            TacticalModulePlaceholder(
                title = "JOIN LAN (SCAN QR)",
                phaseLabel = "PHASE 5 MODULE",
                description = "Scans a host QR code or listens via local UDP/mDNS discovery to join an offline LAN match with zero internet.",
                accent = TacticalGreen,
                onBack = { navController.popBackStack() },
            )
        }

        composable<ArmaxRoute.Armory> {
            ArmoryScreen(
                selectedWeaponId = settings.selectedWeaponId,
                selectedSkinId = settings.selectedSkinId,
                onSelectWeapon = { weaponId ->
                    scope.launch { repository.update { it.copy(selectedWeaponId = weaponId) } }
                },
                onSelectSkin = { skinId ->
                    scope.launch { repository.update { it.copy(selectedSkinId = skinId) } }
                },
                onBack = { navController.popBackStack() },
            )
        }

        composable<ArmaxRoute.CustomAssets> {
            CustomAssetsScreen(onBack = { navController.popBackStack() })
        }

        composable<ArmaxRoute.HudEditor> {
            TacticalModulePlaceholder(
                title = "HUD EDITOR",
                phaseLabel = "UPCOMING MODULE",
                description = "Drag, resize, and tune opacity for fire, reload, crouch, and gyro controls saved directly to your local DataStore profile.",
                accent = TacticalAmber,
                onBack = { navController.popBackStack() },
            )
        }

        composable<ArmaxRoute.Settings> {
            SettingsScreen(
                settings = settings,
                onUpdate = { transform -> scope.launch { repository.update(transform) } },
                onReset = { scope.launch { repository.resetDefaults() } },
                onBack = { navController.popBackStack() },
            )
        }
    }
}
