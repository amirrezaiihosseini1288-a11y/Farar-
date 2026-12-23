package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.game.AppScreen
import com.example.game.GamePhase
import com.example.game.GameWorldEngine
import com.example.game.gl.RunnerGLRenderer
import com.example.game.gl.RunnerGLSurfaceView
import com.example.ui.GameViewModel
import com.example.ui.screens.CharactersScreen
import com.example.ui.screens.GameOverOverlay
import com.example.ui.screens.HudOverlay
import com.example.ui.screens.MainMenuOverlay
import com.example.ui.screens.MissionsScreen
import com.example.ui.screens.PauseOverlay
import com.example.ui.screens.RecordsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.ShopScreen
import com.example.ui.theme.EndlessRushTheme
import com.example.ui.theme.IndigoVoid
import com.example.ui.theme.SaffronGold
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {

    private val viewModel: GameViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            EndlessRushTheme {
                EndlessRushApp(viewModel = viewModel)
            }
        }
    }
}

@Composable
private fun EndlessRushApp(viewModel: GameViewModel) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val saveState by viewModel.saveState.collectAsStateWithLifecycle()
    val gamePhase by viewModel.gamePhase.collectAsStateWithLifecycle()
    val currentScreen by viewModel.currentScreen.collectAsStateWithLifecycle()
    val hudSnapshot by viewModel.hudSnapshot.collectAsStateWithLifecycle()
    val lastSummary by viewModel.lastRunSummary.collectAsStateWithLifecycle()
    val toastMessage by viewModel.toastMessage.collectAsStateWithLifecycle()

    // Create 3D Engine & GLSurfaceView once so switching menus is instantaneous!
    val glSurfaceView = remember {
        val engine = GameWorldEngine(viewModel).apply {
            activeCharacter = saveState.selectedCharacter
            powerUpLevels = saveState.powerUpLevels
            bestScore = saveState.highScore
        }
        val renderer = RunnerGLRenderer(engine).apply {
            highQuality = saveState.settings.highQuality
        }
        RunnerGLSurfaceView(context, renderer) { swipe ->
            renderer.engine.handleSwipe(swipe)
        }
    }

    // Wire ViewModel commands to the GL thread safely
    DisposableEffect(glSurfaceView) {
        viewModel.glDispatchStart = {
            glSurfaceView.dispatchToEngine { it.startNewRun() }
        }
        viewModel.glDispatchPauseState = { phase ->
            glSurfaceView.dispatchToEngine { it.phase = phase }
        }
        viewModel.glDispatchReturnMenu = {
            glSurfaceView.dispatchToEngine {
                it.phase = GamePhase.MENU
                it.resetSceneForMenu()
            }
        }
        viewModel.glDispatchSyncConfig = { state ->
            glSurfaceView.renderer.highQuality = state.settings.highQuality
            glSurfaceView.dispatchToEngine {
                it.activeCharacter = state.selectedCharacter
                it.powerUpLevels = state.powerUpLevels
                it.bestScore = state.highScore
            }
        }
        onDispose {
            viewModel.glDispatchStart = null
            viewModel.glDispatchPauseState = null
            viewModel.glDispatchReturnMenu = null
            viewModel.glDispatchSyncConfig = null
        }
    }

    // Manage GLSurfaceView & audio lifecycle cleanly
    DisposableEffect(lifecycleOwner, glSurfaceView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    glSurfaceView.onResume()
                    viewModel.onAppResume()
                }
                Lifecycle.Event.ON_PAUSE -> {
                    viewModel.onAppPause()
                    glSurfaceView.onPause()
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    // Keep engine config synced whenever player buys characters, upgrades, or toggles quality
    LaunchedEffect(saveState.selectedCharacterId, saveState.powerUpLevels, saveState.highScore, saveState.settings.highQuality) {
        viewModel.glDispatchSyncConfig?.invoke(saveState)
    }

    // Auto-dismiss feedback toast
    LaunchedEffect(toastMessage) {
        if (toastMessage != null) {
            delay(2200L)
            viewModel.clearToast()
        }
    }

    // Hardware Back pauses active gameplay instead of closing immediately
    BackHandler(enabled = gamePhase == GamePhase.PLAYING) {
        viewModel.pauseGame()
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Persistent live 3D OpenGL ES world behind all overlays!
        AndroidView(
            factory = { glSurfaceView },
            modifier = Modifier.fillMaxSize()
        )

        when (gamePhase) {
            GamePhase.MENU -> {
                when (currentScreen) {
                    AppScreen.HOME -> MainMenuOverlay(
                        saveState = saveState,
                        onPlayClick = { viewModel.startGame() },
                        onNavigate = { viewModel.navigateTo(it) }
                    )
                    AppScreen.SHOP -> ShopScreen(
                        saveState = saveState,
                        onBack = { viewModel.navigateTo(AppScreen.HOME) },
                        onUpgradePowerUp = { viewModel.upgradePowerUp(it) },
                        onBuyOrSelectCharacter = { viewModel.buyOrSelectCharacter(it) },
                        onOpenAllCharacters = { viewModel.navigateTo(AppScreen.CHARACTERS) }
                    )
                    AppScreen.CHARACTERS -> CharactersScreen(
                        saveState = saveState,
                        onBack = { viewModel.navigateTo(AppScreen.HOME) },
                        onBuyOrSelect = { viewModel.buyOrSelectCharacter(it) }
                    )
                    AppScreen.MISSIONS -> MissionsScreen(
                        saveState = saveState,
                        onBack = { viewModel.navigateTo(AppScreen.HOME) },
                        onClaimMission = { viewModel.claimMissionReward(it) },
                        onClaimAchievement = { viewModel.claimAchievementReward(it) }
                    )
                    AppScreen.RECORDS -> RecordsScreen(
                        saveState = saveState,
                        onBack = { viewModel.navigateTo(AppScreen.HOME) }
                    )
                    AppScreen.SETTINGS -> SettingsScreen(
                        saveState = saveState,
                        onBack = { viewModel.navigateTo(AppScreen.HOME) },
                        onMusicToggle = { viewModel.updateMusicEnabled(it) },
                        onSfxToggle = { viewModel.updateSfxEnabled(it) },
                        onVibrationToggle = { viewModel.updateVibrationEnabled(it) },
                        onQualityToggle = { viewModel.updateHighQuality(it) },
                        onResetProgress = { viewModel.resetAllProgress() }
                    )
                }
            }

            GamePhase.PLAYING -> {
                HudOverlay(
                    hud = hudSnapshot,
                    onPause = { viewModel.pauseGame() }
                )
            }

            GamePhase.PAUSED -> {
                HudOverlay(
                    hud = hudSnapshot,
                    onPause = { viewModel.resumeGame() }
                )
                PauseOverlay(
                    musicEnabled = saveState.settings.musicEnabled,
                    sfxEnabled = saveState.settings.sfxEnabled,
                    onToggleMusic = { viewModel.updateMusicEnabled(it) },
                    onToggleSfx = { viewModel.updateSfxEnabled(it) },
                    onResume = { viewModel.resumeGame() },
                    onRestart = { viewModel.startGame() },
                    onMainMenu = { viewModel.returnToMenu() }
                )
            }

            GamePhase.GAME_OVER -> {
                GameOverOverlay(
                    summary = lastSummary,
                    onRestart = { viewModel.startGame() },
                    onMainMenu = { viewModel.returnToMenu() },
                    onOpenMissions = {
                        viewModel.returnToMenu()
                        viewModel.navigateTo(AppScreen.MISSIONS)
                    }
                )
            }
        }

        // Sleek floating Persian notification toast
        AnimatedVisibility(
            visible = toastMessage != null,
            enter = fadeIn() + slideInVertically { -it },
            exit = fadeOut() + slideOutVertically { -it },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 66.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = SaffronGold,
                shadowElevation = 8.dp
            ) {
                Text(
                    text = toastMessage.orEmpty(),
                    style = MaterialTheme.typography.titleSmall,
                    color = IndigoVoid,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 9.dp)
                )
            }
        }
    }
}
