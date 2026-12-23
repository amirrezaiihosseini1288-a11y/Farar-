package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.example.game.AppScreen
import com.example.game.CharacterCatalog
import com.example.game.GameAudioEngine
import com.example.game.GameEngineListener
import com.example.game.GamePhase
import com.example.game.GameRepository
import com.example.game.HudSnapshot
import com.example.game.PlayerSaveState
import com.example.game.PowerUpType
import com.example.game.RunSummary
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class GameViewModel(application: Application) : AndroidViewModel(application), GameEngineListener {

    private val repository = GameRepository(application)
    val audioEngine = GameAudioEngine(application)

    private val _saveState = MutableStateFlow(repository.loadState())
    val saveState: StateFlow<PlayerSaveState> = _saveState.asStateFlow()

    private val _gamePhase = MutableStateFlow(GamePhase.MENU)
    val gamePhase: StateFlow<GamePhase> = _gamePhase.asStateFlow()

    private val _currentScreen = MutableStateFlow(AppScreen.HOME)
    val currentScreen: StateFlow<AppScreen> = _currentScreen.asStateFlow()

    private val _hudSnapshot = MutableStateFlow(HudSnapshot(bestScore = _saveState.value.highScore))
    val hudSnapshot: StateFlow<HudSnapshot> = _hudSnapshot.asStateFlow()

    private val _lastRunSummary = MutableStateFlow(RunSummary())
    val lastRunSummary: StateFlow<RunSummary> = _lastRunSummary.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    // Callback wired to GLSurfaceView
    var glDispatchStart: (() -> Unit)? = null
    var glDispatchPauseState: ((GamePhase) -> Unit)? = null
    var glDispatchReturnMenu: (() -> Unit)? = null
    var glDispatchSyncConfig: ((PlayerSaveState) -> Unit)? = null

    init {
        val s = _saveState.value.settings
        audioEngine.musicEnabled = s.musicEnabled
        audioEngine.sfxEnabled = s.sfxEnabled
        audioEngine.vibrationEnabled = s.vibrationEnabled
        audioEngine.setMenuMode(true)
        audioEngine.startMusic()
    }

    fun navigateTo(screen: AppScreen) {
        audioEngine.playButtonClick()
        _currentScreen.value = screen
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    fun startGame() {
        audioEngine.playButtonClick()
        audioEngine.setMenuMode(false)
        _currentScreen.value = AppScreen.HOME
        _gamePhase.value = GamePhase.PLAYING
        glDispatchSyncConfig?.invoke(_saveState.value)
        glDispatchStart?.invoke()
    }

    fun pauseGame() {
        if (_gamePhase.value != GamePhase.PLAYING) return
        audioEngine.playButtonClick()
        audioEngine.setMenuMode(true)
        _gamePhase.value = GamePhase.PAUSED
        glDispatchPauseState?.invoke(GamePhase.PAUSED)
    }

    fun resumeGame() {
        if (_gamePhase.value != GamePhase.PAUSED) return
        audioEngine.playButtonClick()
        audioEngine.setMenuMode(false)
        _gamePhase.value = GamePhase.PLAYING
        glDispatchPauseState?.invoke(GamePhase.PLAYING)
    }

    fun returnToMenu() {
        audioEngine.playButtonClick()
        audioEngine.setMenuMode(true)
        _gamePhase.value = GamePhase.MENU
        _currentScreen.value = AppScreen.HOME
        glDispatchReturnMenu?.invoke()
    }

    fun buyOrSelectCharacter(characterId: String) {
        val ch = CharacterCatalog.byId(characterId)
        val current = _saveState.value
        if (current.unlockedCharacterIds.contains(characterId)) {
            val updated = current.copy(selectedCharacterId = characterId)
            _saveState.value = updated
            repository.saveState(updated)
            glDispatchSyncConfig?.invoke(updated)
            audioEngine.playButtonClick()
            _toastMessage.value = "${ch.nameFa} انتخاب شد!"
        } else {
            if (current.coins >= ch.price) {
                val updated = current.copy(
                    coins = current.coins - ch.price,
                    unlockedCharacterIds = current.unlockedCharacterIds + characterId,
                    selectedCharacterId = characterId
                )
                _saveState.value = updated
                repository.saveState(updated)
                glDispatchSyncConfig?.invoke(updated)
                audioEngine.playRewardFanfare()
                _toastMessage.value = "${ch.nameFa} خریداری و انتخاب شد!"
            } else {
                audioEngine.playCrash()
                val need = ch.price - current.coins
                _toastMessage.value = "برای خرید به $need سکه دیگر نیاز داری"
            }
        }
    }

    fun upgradePowerUp(type: PowerUpType) {
        val current = _saveState.value
        val level = current.powerUpLevel(type)
        if (level >= 5) return
        val cost = type.upgradeCostForLevel(level)
        if (current.coins >= cost) {
            val newLevels = current.powerUpLevels.toMutableMap()
            newLevels[type.id] = level + 1
            val updated = current.copy(
                coins = current.coins - cost,
                powerUpLevels = newLevels
            )
            _saveState.value = updated
            repository.saveState(updated)
            glDispatchSyncConfig?.invoke(updated)
            audioEngine.playRewardFanfare()
            _toastMessage.value = "${type.titleFa} به سطح ${level + 1} ارتقا یافت!"
        } else {
            _toastMessage.value = "سکه کافی برای ارتقا نداری!"
        }
    }

    fun claimMissionReward(missionId: String) {
        val current = _saveState.value
        val target = current.missions.firstOrNull { it.id == missionId } ?: return
        if (!target.isComplete || target.claimed) return
        val updatedMissions = current.missions.map {
            if (it.id == missionId) it.copy(claimed = true) else it
        }
        val updated = current.copy(
            coins = current.coins + target.rewardCoins,
            missions = updatedMissions
        )
        _saveState.value = updated
        repository.saveState(updated)
        audioEngine.playRewardFanfare()
        _toastMessage.value = "${target.rewardCoins} سکه جایزه دریافت شد!"
    }

    fun claimAchievementReward(achievementId: String) {
        val current = _saveState.value
        val target = current.achievements.firstOrNull { it.id == achievementId } ?: return
        if (!target.unlocked || target.claimed) return
        val updatedAch = current.achievements.map {
            if (it.id == achievementId) it.copy(claimed = true) else it
        }
        val updated = current.copy(
            coins = current.coins + target.rewardCoins,
            achievements = updatedAch
        )
        _saveState.value = updated
        repository.saveState(updated)
        audioEngine.playRewardFanfare()
        _toastMessage.value = "مدال ${target.titleFa}: ${target.rewardCoins} سکه!"
    }

    fun updateMusicEnabled(enabled: Boolean) {
        val updated = _saveState.value.copy(settings = _saveState.value.settings.copy(musicEnabled = enabled))
        _saveState.value = updated
        repository.saveState(updated)
        audioEngine.musicEnabled = enabled
    }

    fun updateSfxEnabled(enabled: Boolean) {
        val updated = _saveState.value.copy(settings = _saveState.value.settings.copy(sfxEnabled = enabled))
        _saveState.value = updated
        repository.saveState(updated)
        audioEngine.sfxEnabled = enabled
    }

    fun updateVibrationEnabled(enabled: Boolean) {
        val updated = _saveState.value.copy(settings = _saveState.value.settings.copy(vibrationEnabled = enabled))
        _saveState.value = updated
        repository.saveState(updated)
        audioEngine.vibrationEnabled = enabled
    }

    fun updateHighQuality(enabled: Boolean) {
        val updated = _saveState.value.copy(settings = _saveState.value.settings.copy(highQuality = enabled))
        _saveState.value = updated
        repository.saveState(updated)
        glDispatchSyncConfig?.invoke(updated)
    }

    fun resetAllProgress() {
        val fresh = repository.resetAllData()
        _saveState.value = fresh
        _hudSnapshot.value = HudSnapshot(bestScore = 0)
        glDispatchSyncConfig?.invoke(fresh)
        audioEngine.playButtonClick()
        _toastMessage.value = "تمام اطلاعات با موفقیت بازنشانی شد"
    }

    fun onAppPause() {
        if (_gamePhase.value == GamePhase.PLAYING) {
            pauseGame()
        }
        audioEngine.pauseMusic()
    }

    fun onAppResume() {
        if (_saveState.value.settings.musicEnabled) {
            audioEngine.startMusic()
        }
    }

    // ---------- GameEngineListener callbacks (called from GL thread) ----------

    override fun onHudUpdate(snapshot: HudSnapshot) {
        _hudSnapshot.value = snapshot
    }

    override fun onGameOver(summary: RunSummary) {
        val (updated, completedCount) = repository.applyRunResult(_saveState.value, summary)
        _saveState.update { updated }
        _lastRunSummary.value = summary.copy(
            bestScore = updated.highScore,
            completedMissionsCount = completedCount
        )
        _gamePhase.value = GamePhase.GAME_OVER
        audioEngine.setMenuMode(true)
    }

    override fun onCoinSound() = audioEngine.playCoin()
    override fun onJumpSound() = audioEngine.playJump()
    override fun onSlideSound() = audioEngine.playSlide()
    override fun onLaneSwitchSound() = audioEngine.playLaneSwitch()
    override fun onPowerUpSound() = audioEngine.playPowerUp()
    override fun onShieldBreakSound() = audioEngine.playShieldBreak()
    override fun onCrashSound() = audioEngine.playCrash()
    override fun onSpeedIntensityChanged(intensity: Float) = audioEngine.updateSpeedIntensity(intensity)

    override fun onCleared() {
        super.onCleared()
        audioEngine.release()
    }
}
