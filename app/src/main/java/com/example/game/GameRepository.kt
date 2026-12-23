package com.example.game

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar
import java.util.Locale

class GameRepository(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadState(): PlayerSaveState {
        val raw = prefs.getString(KEY_SAVE_JSON, null)
        val initial = if (raw.isNullOrBlank()) {
            PlayerSaveState()
        } else {
            runCatching { decodeState(JSONObject(raw)) }.getOrElse { PlayerSaveState() }
        }
        val refreshed = ensureMissionsAndAchievements(initial)
        if (refreshed != initial) {
            saveState(refreshed)
        }
        return refreshed
    }

    fun saveState(state: PlayerSaveState) {
        prefs.edit().putString(KEY_SAVE_JSON, encodeState(state).toString()).apply()
    }

    fun resetAllData(): PlayerSaveState {
        prefs.edit().clear().apply()
        val fresh = ensureMissionsAndAchievements(PlayerSaveState())
        saveState(fresh)
        return fresh
    }

    private fun currentDailyKey(): String {
        val cal = Calendar.getInstance()
        return String.format(
            Locale.US,
            "%04d-%02d-%02d",
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    private fun currentWeeklyKey(): String {
        val cal = Calendar.getInstance()
        return String.format(
            Locale.US,
            "%04d-W%02d",
            cal.get(Calendar.YEAR),
            cal.get(Calendar.WEEK_OF_YEAR)
        )
    }

    private fun defaultDailyMissions(dayKey: String): List<Mission> = listOf(
        Mission(
            id = "d_coins_$dayKey",
            titleFa = "شکارچی سکه",
            descFa = "۱۵۰ سکه طلایی در دویدن‌ها جمع‌آوری کن",
            period = MissionPeriod.DAILY,
            metric = MissionMetric.COLLECT_COINS,
            target = 150,
            progress = 0,
            rewardCoins = 120
        ),
        Mission(
            id = "d_obstacles_$dayKey",
            titleFa = "فرار از موانع",
            descFa = "از ۲۵ مانع و وسیله نقلیه عبور کن",
            period = MissionPeriod.DAILY,
            metric = MissionMetric.DODGE_OBSTACLES,
            target = 25,
            progress = 0,
            rewardCoins = 110
        ),
        Mission(
            id = "d_jumps_$dayKey",
            titleFa = "پرش‌های متوالی",
            descFa = "در یک دویدن ۴ پرش پیاپی بدون توقف بزن",
            period = MissionPeriod.DAILY,
            metric = MissionMetric.CONSECUTIVE_JUMPS,
            target = 4,
            progress = 0,
            rewardCoins = 140
        ),
        Mission(
            id = "d_power_$dayKey",
            titleFa = "استاد قدرت‌ها",
            descFa = "۳ بار از قدرت‌های ویژه استفاده کن",
            period = MissionPeriod.DAILY,
            metric = MissionMetric.USE_POWERUPS,
            target = 3,
            progress = 0,
            rewardCoins = 130
        ),
        Mission(
            id = "d_hard_$dayKey",
            titleFa = "چالش سخت روز",
            descFa = "در یک بازی به امتیاز ۲٬۵۰۰ برسی",
            period = MissionPeriod.DAILY,
            metric = MissionMetric.REACH_SCORE,
            target = 2500,
            progress = 0,
            rewardCoins = 320,
            isHard = true
        )
    )

    private fun defaultWeeklyMissions(weekKey: String): List<Mission> = listOf(
        Mission(
            id = "w_coins_$weekKey",
            titleFa = "گنجینه مترو",
            descFa = "۱٬۲۰۰ سکه طلایی در طول هفته جمع کن",
            period = MissionPeriod.WEEKLY,
            metric = MissionMetric.COLLECT_COINS,
            target = 1200,
            progress = 0,
            rewardCoins = 500
        ),
        Mission(
            id = "w_dist_$weekKey",
            titleFa = "دونده خستگی‌ناپذیر",
            descFa = "مجموعاً ۳٬۵۰۰ متر در مسیرها بدو",
            period = MissionPeriod.WEEKLY,
            metric = MissionMetric.RUN_DISTANCE,
            target = 3500,
            progress = 0,
            rewardCoins = 450
        ),
        Mission(
            id = "w_roof_$weekKey",
            titleFa = "قهرمان سقف قطار",
            descFa = "۴۵۰ متر روی سقف اتوبوس و قطار بدو",
            period = MissionPeriod.WEEKLY,
            metric = MissionMetric.ROOF_RUN_METERS,
            target = 450,
            progress = 0,
            rewardCoins = 420
        ),
        Mission(
            id = "w_hard_$weekKey",
            titleFa = "چالش سخت هفتگی",
            descFa = "در یک بازی به امتیاز ۷٬۵۰۰ برسی",
            period = MissionPeriod.WEEKLY,
            metric = MissionMetric.REACH_SCORE,
            target = 7500,
            progress = 0,
            rewardCoins = 950,
            isHard = true
        )
    )

    private fun defaultAchievements(existing: Map<String, Achievement> = emptyMap()): List<Achievement> {
        val base = listOf(
            Achievement("ach_first_run", "اولین گام", "اولین دویدن خود را کامل کن", MissionMetric.RUN_DISTANCE, 50, 100, 0xFF00E5D1),
            Achievement("ach_coins_500", "جمع‌آور حرفه‌ای", "در کل ۵۰۰ سکه جمع کن", MissionMetric.COLLECT_COINS, 500, 220, 0xFFFFC83D),
            Achievement("ach_coins_2500", "ثروتمند مترو", "در کل ۲٬۵۰۰ سکه جمع کن", MissionMetric.COLLECT_COINS, 2500, 600, 0xFFFF9F1C),
            Achievement("ach_dodge_100", "واکنش برق‌آسا", "از ۱۰۰ مانع با موفقیت عبور کن", MissionMetric.DODGE_OBSTACLES, 100, 280, 0xFF38BDF8),
            Achievement("ach_jump_6", "پرنده شهر", "۶ پرش متوالی در یک دویدن بزن", MissionMetric.CONSECUTIVE_JUMPS, 6, 300, 0xFFA3E635),
            Achievement("ach_power_15", "جادوگر انرژی", "۱۵ بار قدرت ویژه فعال کن", MissionMetric.USE_POWERUPS, 15, 320, 0xFFC084FC),
            Achievement("ach_score_5000", "ستاره رکوردها", "به امتیاز ۵٬۰۰۰ برس", MissionMetric.REACH_SCORE, 5000, 500, 0xFFFF6B4A),
            Achievement("ach_roof_500", "پادشاه سقف‌ها", "۵۰۰ متر روی سقف وسایل نقلیه بدو", MissionMetric.ROOF_RUN_METERS, 500, 450, 0xFF2EE59D)
        )
        return base.map { ach ->
            val old = existing[ach.id]
            if (old != null) ach.copy(unlocked = old.unlocked, claimed = old.claimed) else ach
        }
    }

    private fun ensureMissionsAndAchievements(state: PlayerSaveState): PlayerSaveState {
        val today = currentDailyKey()
        val week = currentWeeklyKey()
        val keptDaily = if (state.dailyKey == today) {
            state.missions.filter { it.period == MissionPeriod.DAILY }
        } else {
            emptyList()
        }
        val keptWeekly = if (state.weeklyKey == week) {
            state.missions.filter { it.period == MissionPeriod.WEEKLY }
        } else {
            emptyList()
        }
        val dailyList = if (keptDaily.isEmpty()) defaultDailyMissions(today) else keptDaily
        val weeklyList = if (keptWeekly.isEmpty()) defaultWeeklyMissions(week) else keptWeekly
        val achMap = state.achievements.associateBy { it.id }
        val achList = defaultAchievements(achMap)
        return state.copy(
            missions = dailyList + weeklyList,
            achievements = achList,
            dailyKey = today,
            weeklyKey = week
        )
    }

    fun applyRunResult(state: PlayerSaveState, summary: RunSummary): Pair<PlayerSaveState, Int> {
        val newTotalCoins = state.coins + summary.coinsCollected
        val newHighScore = maxOf(state.highScore, summary.score)
        val newTotalDistance = state.totalDistance + summary.distanceMeters
        val newTotalCoinsCollected = state.totalCoinsCollected + summary.coinsCollected
        val newTotalRuns = state.totalRuns + 1
        val newTotalDodged = state.totalObstaclesDodged + summary.obstaclesDodged
        val newTotalPowers = state.totalPowerUpsUsed + summary.powerUpsUsed
        val newMaxJumps = maxOf(state.maxConsecutiveJumps, summary.maxConsecutiveJumps)
        val newRoofMeters = state.totalRoofMeters + summary.roofMeters

        var newlyCompletedCount = 0
        val updatedMissions = state.missions.map { mission ->
            if (mission.isComplete) {
                mission
            } else {
                val updatedProgress = when (mission.metric) {
                    MissionMetric.COLLECT_COINS -> mission.progress + summary.coinsCollected
                    MissionMetric.DODGE_OBSTACLES -> mission.progress + summary.obstaclesDodged
                    MissionMetric.CONSECUTIVE_JUMPS -> maxOf(mission.progress, summary.maxConsecutiveJumps)
                    MissionMetric.USE_POWERUPS -> mission.progress + summary.powerUpsUsed
                    MissionMetric.RUN_DISTANCE -> mission.progress + summary.distanceMeters
                    MissionMetric.REACH_SCORE -> maxOf(mission.progress, summary.score)
                    MissionMetric.ROOF_RUN_METERS -> mission.progress + summary.roofMeters
                }.coerceAtMost(mission.target)
                val nowComplete = updatedProgress >= mission.target
                if (nowComplete) newlyCompletedCount++
                mission.copy(progress = updatedProgress)
            }
        }

        val updatedAchievements = state.achievements.map { ach ->
            if (ach.unlocked) {
                ach
            } else {
                val reached = when (ach.metric) {
                    MissionMetric.COLLECT_COINS -> newTotalCoinsCollected >= ach.target
                    MissionMetric.DODGE_OBSTACLES -> newTotalDodged >= ach.target
                    MissionMetric.CONSECUTIVE_JUMPS -> newMaxJumps >= ach.target
                    MissionMetric.USE_POWERUPS -> newTotalPowers >= ach.target
                    MissionMetric.RUN_DISTANCE -> newTotalDistance >= ach.target
                    MissionMetric.REACH_SCORE -> newHighScore >= ach.target
                    MissionMetric.ROOF_RUN_METERS -> newRoofMeters >= ach.target
                }
                if (reached) newlyCompletedCount++
                ach.copy(unlocked = reached)
            }
        }

        val record = ScoreRecord(
            score = summary.score,
            distanceMeters = summary.distanceMeters,
            coinsCollected = summary.coinsCollected,
            characterId = summary.characterId,
            timestampMillis = System.currentTimeMillis()
        )
        val newHistory = (state.scoreHistory + record)
            .sortedByDescending { it.score }
            .take(10)

        val updated = state.copy(
            coins = newTotalCoins,
            highScore = newHighScore,
            totalDistance = newTotalDistance,
            totalCoinsCollected = newTotalCoinsCollected,
            totalRuns = newTotalRuns,
            totalObstaclesDodged = newTotalDodged,
            totalPowerUpsUsed = newTotalPowers,
            maxConsecutiveJumps = newMaxJumps,
            totalRoofMeters = newRoofMeters,
            missions = updatedMissions,
            achievements = updatedAchievements,
            scoreHistory = newHistory
        )
        saveState(updated)
        return updated to newlyCompletedCount
    }

    private fun encodeState(state: PlayerSaveState): JSONObject {
        val obj = JSONObject()
        obj.put("coins", state.coins)
        obj.put("highScore", state.highScore)
        obj.put("selectedCharacterId", state.selectedCharacterId)
        obj.put("unlockedCharacterIds", JSONArray(state.unlockedCharacterIds.toList()))

        val levelsObj = JSONObject()
        state.powerUpLevels.forEach { (k, v) -> levelsObj.put(k, v) }
        obj.put("powerUpLevels", levelsObj)

        obj.put("totalDistance", state.totalDistance)
        obj.put("totalCoinsCollected", state.totalCoinsCollected)
        obj.put("totalRuns", state.totalRuns)
        obj.put("totalObstaclesDodged", state.totalObstaclesDodged)
        obj.put("totalPowerUpsUsed", state.totalPowerUpsUsed)
        obj.put("maxConsecutiveJumps", state.maxConsecutiveJumps)
        obj.put("totalRoofMeters", state.totalRoofMeters)
        obj.put("dailyKey", state.dailyKey)
        obj.put("weeklyKey", state.weeklyKey)

        val missionsArr = JSONArray()
        state.missions.forEach { m ->
            missionsArr.put(JSONObject().apply {
                put("id", m.id)
                put("titleFa", m.titleFa)
                put("descFa", m.descFa)
                put("period", m.period.name)
                put("metric", m.metric.name)
                put("target", m.target)
                put("progress", m.progress)
                put("rewardCoins", m.rewardCoins)
                put("isHard", m.isHard)
                put("claimed", m.claimed)
            })
        }
        obj.put("missions", missionsArr)

        val achArr = JSONArray()
        state.achievements.forEach { a ->
            achArr.put(JSONObject().apply {
                put("id", a.id)
                put("unlocked", a.unlocked)
                put("claimed", a.claimed)
            })
        }
        obj.put("achievements", achArr)

        val histArr = JSONArray()
        state.scoreHistory.forEach { r ->
            histArr.put(JSONObject().apply {
                put("score", r.score)
                put("distanceMeters", r.distanceMeters)
                put("coinsCollected", r.coinsCollected)
                put("characterId", r.characterId)
                put("timestampMillis", r.timestampMillis)
            })
        }
        obj.put("scoreHistory", histArr)

        obj.put("settings", JSONObject().apply {
            put("musicEnabled", state.settings.musicEnabled)
            put("sfxEnabled", state.settings.sfxEnabled)
            put("vibrationEnabled", state.settings.vibrationEnabled)
            put("highQuality", state.settings.highQuality)
        })
        return obj
    }

    private fun decodeState(obj: JSONObject): PlayerSaveState {
        val unlockedSet = mutableSetOf("arash", "nila")
        obj.optJSONArray("unlockedCharacterIds")?.let { arr ->
            for (i in 0 until arr.length()) unlockedSet.add(arr.getString(i))
        }

        val levels = PowerUpType.entries.associate { it.id to 1 }.toMutableMap()
        obj.optJSONObject("powerUpLevels")?.let { lv ->
            PowerUpType.entries.forEach { type ->
                levels[type.id] = lv.optInt(type.id, 1).coerceIn(1, 5)
            }
        }

        val missions = mutableListOf<Mission>()
        obj.optJSONArray("missions")?.let { arr ->
            for (i in 0 until arr.length()) {
                val m = arr.getJSONObject(i)
                runCatching {
                    Mission(
                        id = m.getString("id"),
                        titleFa = m.getString("titleFa"),
                        descFa = m.getString("descFa"),
                        period = MissionPeriod.valueOf(m.getString("period")),
                        metric = MissionMetric.valueOf(m.getString("metric")),
                        target = m.getInt("target"),
                        progress = m.getInt("progress"),
                        rewardCoins = m.getInt("rewardCoins"),
                        isHard = m.optBoolean("isHard", false),
                        claimed = m.optBoolean("claimed", false)
                    )
                }.getOrNull()?.let { missions.add(it) }
            }
        }

        val achMap = mutableMapOf<String, Achievement>()
        obj.optJSONArray("achievements")?.let { arr ->
            for (i in 0 until arr.length()) {
                val a = arr.getJSONObject(i)
                val id = a.optString("id")
                if (id.isNotEmpty()) {
                    achMap[id] = Achievement(
                        id = id,
                        titleFa = "",
                        descFa = "",
                        metric = MissionMetric.COLLECT_COINS,
                        target = 1,
                        rewardCoins = 0,
                        badgeColorHex = 0xFF00E5D1,
                        unlocked = a.optBoolean("unlocked", false),
                        claimed = a.optBoolean("claimed", false)
                    )
                }
            }
        }

        val history = mutableListOf<ScoreRecord>()
        obj.optJSONArray("scoreHistory")?.let { arr ->
            for (i in 0 until arr.length()) {
                val r = arr.getJSONObject(i)
                history.add(
                    ScoreRecord(
                        score = r.optInt("score", 0),
                        distanceMeters = r.optInt("distanceMeters", 0),
                        coinsCollected = r.optInt("coinsCollected", 0),
                        characterId = r.optString("characterId", "arash"),
                        timestampMillis = r.optLong("timestampMillis", 0L)
                    )
                )
            }
        }

        val settingsObj = obj.optJSONObject("settings")
        val settings = if (settingsObj != null) {
            GameSettings(
                musicEnabled = settingsObj.optBoolean("musicEnabled", true),
                sfxEnabled = settingsObj.optBoolean("sfxEnabled", true),
                vibrationEnabled = settingsObj.optBoolean("vibrationEnabled", true),
                highQuality = settingsObj.optBoolean("highQuality", true)
            )
        } else {
            GameSettings()
        }

        return PlayerSaveState(
            coins = obj.optInt("coins", 200),
            highScore = obj.optInt("highScore", 0),
            selectedCharacterId = obj.optString("selectedCharacterId", "arash"),
            unlockedCharacterIds = unlockedSet,
            powerUpLevels = levels,
            totalDistance = obj.optInt("totalDistance", 0),
            totalCoinsCollected = obj.optInt("totalCoinsCollected", 0),
            totalRuns = obj.optInt("totalRuns", 0),
            totalObstaclesDodged = obj.optInt("totalObstaclesDodged", 0),
            totalPowerUpsUsed = obj.optInt("totalPowerUpsUsed", 0),
            maxConsecutiveJumps = obj.optInt("maxConsecutiveJumps", 0),
            totalRoofMeters = obj.optInt("totalRoofMeters", 0),
            missions = missions,
            achievements = defaultAchievements(achMap),
            scoreHistory = history.sortedByDescending { it.score }.take(10),
            settings = settings,
            dailyKey = obj.optString("dailyKey", ""),
            weeklyKey = obj.optString("weeklyKey", "")
        )
    }

    companion object {
        private const val PREFS_NAME = "endless_rush_offline_prefs"
        private const val KEY_SAVE_JSON = "save_state_json_v1"
    }
}
