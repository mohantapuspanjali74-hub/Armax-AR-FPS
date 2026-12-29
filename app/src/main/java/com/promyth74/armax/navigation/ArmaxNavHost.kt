package com.promyth74.armax.navigation

import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.promyth74.armax.assets.BgmSlot
import com.promyth74.armax.assets.SfxEvent
import com.promyth74.armax.audio.ArmaxAudioEngine
import com.promyth74.armax.data.ArmaxSettings
import com.promyth74.armax.data.SettingsRepository
import com.promyth74.armax.hud.HudLayoutPresets
import com.promyth74.armax.ui.ArmaxHomeScreen
import com.promyth74.armax.ui.armory.ArmoryScreen
import com.promyth74.armax.ui.hud.CustomHudEditorScreen
import com.promyth74.armax.ui.lan.HostLanScreen
import com.promyth74.armax.ui.lan.JoinLanScreen
import com.promyth74.armax.ui.lobby.LobbyScreen
import com.promyth74.armax.ui.settings.SettingsScreen
import com.promyth74.armax.ui.splash.SplashLoadingScreen
import com.promyth74.armax.ui.studio.CustomAssetStudioScreen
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
    val audioEngine = remember(context) { ArmaxAudioEngine(context) }
    val scope = rememberCoroutineScope()

    val backStackEntry by navController.currentBackStackEntryAsState()
    val routeName = backStackEntry?.destination?.route.orEmpty()

    LaunchedEffect(settings) {
        audioEngine.updateVolumes(settings)
    }

    LaunchedEffect(routeName) {
        when {
            routeName.contains("Splash") -> audioEngine.stopBgm()
            routeName.contains("SoloArena") -> audioEngine.playBgm(BgmSlot.COMBAT)
            routeName.contains("CustomAssets") -> Unit // Studio manages BGM preview directly
            routeName.isNotBlank() -> audioEngine.playBgm(BgmSlot.LOBBY)
        }
    }

    DisposableEffect(audioEngine) {
        onDispose { audioEngine.release() }
    }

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
                    audioEngine.playSfx(SfxEvent.UI_TAP)
                    scope.launch { repository.update { it.copy(selectedWeaponId = weaponId) } }
                },
                onSelectMode = { mode ->
                    audioEngine.playSfx(SfxEvent.UI_TAP)
                    scope.launch { repository.update { it.copy(selectedGameMode = mode) } }
                },
                onSelectRule = { rule ->
                    audioEngine.playSfx(SfxEvent.UI_TAP)
                    scope.launch { repository.update { it.copy(customMatchRule = rule) } }
                },
                onPlaySolo = {
                    audioEngine.playSfx(SfxEvent.UI_TAP)
                    navController.navigate(ArmaxRoute.SoloArena)
                },
                onHostLan = {
                    audioEngine.playSfx(SfxEvent.UI_TAP)
                    navController.navigate(ArmaxRoute.HostLan)
                },
                onJoinLan = {
                    audioEngine.playSfx(SfxEvent.UI_TAP)
                    navController.navigate(ArmaxRoute.JoinLan)
                },
                onOpenArmory = {
                    audioEngine.playSfx(SfxEvent.UI_TAP)
                    navController.navigate(ArmaxRoute.Armory)
                },
                onOpenCustomAssets = {
                    audioEngine.playSfx(SfxEvent.UI_TAP)
                    navController.navigate(ArmaxRoute.CustomAssets)
                },
                onOpenHudEditor = {
                    audioEngine.playSfx(SfxEvent.UI_TAP)
                    navController.navigate(ArmaxRoute.HudEditor)
                },
                onOpenSettings = {
                    audioEngine.playSfx(SfxEvent.UI_TAP)
                    navController.navigate(ArmaxRoute.Settings)
                },
            )
        }

        composable<ArmaxRoute.SoloArena> {
            ArmaxHomeScreen(
                settings = settings,
                audioEngine = audioEngine,
                onSelectWeapon = { weaponId ->
                    audioEngine.playSfx(SfxEvent.UI_TAP)
                    scope.launch { repository.update { it.copy(selectedWeaponId = weaponId) } }
                },
                onBack = {
                    audioEngine.playSfx(SfxEvent.UI_TAP)
                    navController.popBackStack()
                },
            )
        }

        composable<ArmaxRoute.HostLan> {
            HostLanScreen(
                settings = settings,
                onStartMatch = {
                    audioEngine.playSfx(SfxEvent.UI_TAP)
                    navController.navigate(ArmaxRoute.SoloArena)
                },
                onBack = {
                    audioEngine.playSfx(SfxEvent.UI_TAP)
                    navController.popBackStack()
                },
            )
        }

        composable<ArmaxRoute.JoinLan> {
            JoinLanScreen(
                settings = settings,
                onMatchStarted = {
                    audioEngine.playSfx(SfxEvent.UI_TAP)
                    navController.navigate(ArmaxRoute.SoloArena)
                },
                onBack = {
                    audioEngine.playSfx(SfxEvent.UI_TAP)
                    navController.popBackStack()
                },
            )
        }

        composable<ArmaxRoute.Armory> {
            ArmoryScreen(
                selectedWeaponId = settings.selectedWeaponId,
                selectedSkinId = settings.selectedSkinId,
                onSelectWeapon = { weaponId ->
                    audioEngine.playSfx(SfxEvent.UI_TAP)
                    scope.launch { repository.update { it.copy(selectedWeaponId = weaponId) } }
                },
                onSelectSkin = { skinId ->
                    audioEngine.playSfx(SfxEvent.UI_TAP)
                    scope.launch { repository.update { it.copy(selectedSkinId = skinId) } }
                },
                onBack = {
                    audioEngine.playSfx(SfxEvent.UI_TAP)
                    navController.popBackStack()
                },
            )
        }

        composable<ArmaxRoute.CustomAssets> {
            CustomAssetStudioScreen(
                audioEngine = audioEngine,
                onBack = {
                    audioEngine.playSfx(SfxEvent.UI_TAP)
                    navController.popBackStack()
                },
            )
        }

        composable<ArmaxRoute.HudEditor> {
            CustomHudEditorScreen(
                settings = settings,
                onSaveLayout = { activeSlot, allPresets ->
                    audioEngine.playSfx(SfxEvent.UI_TAP)
                    scope.launch {
                        repository.update {
                            it.copy(
                                activeHudPreset = activeSlot,
                                hudLayoutsJson = HudLayoutPresets.encodeAll(allPresets),
                            )
                        }
                    }
                },
                onBack = {
                    audioEngine.playSfx(SfxEvent.UI_TAP)
                    navController.popBackStack()
                },
            )
        }

        composable<ArmaxRoute.Settings> {
            SettingsScreen(
                settings = settings,
                onUpdate = { transform -> scope.launch { repository.update(transform) } },
                onReset = {
                    audioEngine.playSfx(SfxEvent.UI_TAP)
                    scope.launch { repository.resetDefaults() }
                },
                onOpenHudEditor = {
                    audioEngine.playSfx(SfxEvent.UI_TAP)
                    navController.navigate(ArmaxRoute.HudEditor)
                },
                onOpenCustomAssets = {
                    audioEngine.playSfx(SfxEvent.UI_TAP)
                    navController.navigate(ArmaxRoute.CustomAssets)
                },
                onBack = {
                    audioEngine.playSfx(SfxEvent.UI_TAP)
                    navController.popBackStack()
                },
            )
        }
    }
}
