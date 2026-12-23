package com.example.game

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.JetpackOrange
import com.example.ui.theme.MagnetViolet
import com.example.ui.theme.ShieldCyan
import com.example.ui.theme.SneakerLime
import com.example.ui.theme.SpeedGold

enum class GamePhase {
    MENU,
    PLAYING,
    PAUSED,
    GAME_OVER
}

enum class AppScreen {
    HOME,
    SHOP,
    CHARACTERS,
    MISSIONS,
    RECORDS,
    SETTINGS
}

enum class SwipeAction {
    LEFT,
    RIGHT,
    UP,
    DOWN
}

enum class PowerUpType(
    val id: String,
    val titleFa: String,
    val shortDescFa: String,
    val accentHex: Long,
    val baseDurationSec: Float,
    val bonusPerLevelSec: Float,
    val upgradeBaseCost: Int,
    val upgradeCostStep: Int
) {
    SHIELD(
        id = "shield",
        titleFa = "سپر محافظ",
        shortDescFa = "جلوگیری از یک برخورد شدید و حفظ سرعت",
        accentHex = 0xFF38BDF8,
        baseDurationSec = 7f,
        bonusPerLevelSec = 2.2f,
        upgradeBaseCost = 180,
        upgradeCostStep = 140
    ),
    JETPACK(
        id = "jetpack",
        titleFa = "جت پروازی",
        shortDescFa = "پرواز بر فراز شهر و جمع‌آوری سکه‌های هوایی",
        accentHex = 0xFFFF7043,
        baseDurationSec = 5.5f,
        bonusPerLevelSec = 1.6f,
        upgradeBaseCost = 220,
        upgradeCostStep = 160
    ),
    MAGNET(
        id = "magnet",
        titleFa = "آهنربای سکه",
        shortDescFa = "جذب خودکار تمام سکه‌های اطراف از سه مسیر",
        accentHex = 0xFFC084FC,
        baseDurationSec = 8f,
        bonusPerLevelSec = 2.5f,
        upgradeBaseCost = 160,
        upgradeCostStep = 130
    ),
    SNEAKERS(
        id = "sneakers",
        titleFa = "کفش پرشی",
        shortDescFa = "پرش فوق‌بلند برای رسیدن آسان به سقف قطارها",
        accentHex = 0xFFA3E635,
        baseDurationSec = 8.5f,
        bonusPerLevelSec = 2.2f,
        upgradeBaseCost = 150,
        upgradeCostStep = 120
    ),
    SPEED_BURST(
        id = "speed_burst",
        titleFa = "سرعت انفجاری",
        shortDescFa = "حرکت فوق‌سریع بدون آسیب با امتیاز ۲ برابر",
        accentHex = 0xFFFACC15,
        baseDurationSec = 4.8f,
        bonusPerLevelSec = 1.3f,
        upgradeBaseCost = 240,
        upgradeCostStep = 175
    );

    val accentColor: Color
        get() = when (this) {
            SHIELD -> ShieldCyan
            JETPACK -> JetpackOrange
            MAGNET -> MagnetViolet
            SNEAKERS -> SneakerLime
            SPEED_BURST -> SpeedGold
        }

    fun durationForLevel(level: Int): Float = baseDurationSec + (level.coerceIn(1, 5) - 1) * bonusPerLevelSec

    fun upgradeCostForLevel(currentLevel: Int): Int =
        if (currentLevel >= 5) 0 else upgradeBaseCost + (currentLevel - 1) * upgradeCostStep
}

enum class HeadGearStyle {
    CAP,
    HEADBAND,
    BEANIE,
    HELMET,
    CROWN,
    HOOD,
    VISOR,
    TURBAN_SCARF,
    SPIKY_HAIR,
    WINGS_BAND
}

data class RunnerCharacter(
    val id: String,
    val nameFa: String,
    val roleFa: String,
    val bioFa: String,
    val price: Int,
    val skinColorHex: Long,
    val jacketColorHex: Long,
    val pantsColorHex: Long,
    val shoeColorHex: Long,
    val accentColorHex: Long,
    val hairColorHex: Long,
    val headGear: HeadGearStyle,
    val hasCape: Boolean = false,
    val hasScarf: Boolean = false,
    val hasBackpack: Boolean = true,
    val speedFeelTagFa: String = "چابک"
) {
    val isFree: Boolean get() = price == 0
}

object CharacterCatalog {
    val all: List<RunnerCharacter> = listOf(
        RunnerCharacter(
            id = "arash",
            nameFa = "آرش",
            roleFa = "دونده شهری",
            bioFa = "جوانی پرانرژی با کاپشن فیروزه‌ای که تمام میانبرهای مترو را می‌شناسد.",
            price = 0,
            skinColorHex = 0xFFF1C29B,
            jacketColorHex = 0xFF00C9B8,
            pantsColorHex = 0xFF1E294D,
            shoeColorHex = 0xFFFFB300,
            accentColorHex = 0xFFFFD54F,
            hairColorHex = 0xFF2B1D16,
            headGear = HeadGearStyle.CAP,
            hasScarf = true,
            speedFeelTagFa = "متعادل"
        ),
        RunnerCharacter(
            id = "nila",
            nameFa = "نیلا",
            roleFa = "اسکیت‌باز شب",
            bioFa = "با کت مرجانی و هدفون طلایی، سریع‌تر از باد از روی قطارها می‌پرد.",
            price = 0,
            skinColorHex = 0xFFF5CBA7,
            jacketColorHex = 0xFFFF6B4A,
            pantsColorHex = 0xFF192442,
            shoeColorHex = 0xFF00E5D1,
            accentColorHex = 0xFF7CF7EC,
            hairColorHex = 0xFF1E1729,
            headGear = HeadGearStyle.HEADBAND,
            hasScarf = true,
            speedFeelTagFa = "چابک"
        ),
        RunnerCharacter(
            id = "kian",
            nameFa = "کیان",
            roleFa = "پیک سایبری",
            bioFa = "مجهز به کلاه ایمنی نئونی و لباس آبی کبالت مخصوص مسیرهای پرسرعت.",
            price = 250,
            skinColorHex = 0xFFE8B58A,
            jacketColorHex = 0xFF2563EB,
            pantsColorHex = 0xFF0F172A,
            shoeColorHex = 0xFF38BDF8,
            accentColorHex = 0xFF38BDF8,
            hairColorHex = 0xFF1C1917,
            headGear = HeadGearStyle.VISOR,
            hasBackpack = true,
            speedFeelTagFa = "آینده‌نگر"
        ),
        RunnerCharacter(
            id = "sara",
            nameFa = "سارا",
            roleFa = "هنرمند خیابانی",
            bioFa = "نقاش دیوارهای رنگی شهر با سویشرت بنفش و کلاه زمستانی زرد.",
            price = 380,
            skinColorHex = 0xFFF6D0B1,
            jacketColorHex = 0xFF9333EA,
            pantsColorHex = 0xFF27273F,
            shoeColorHex = 0xFFFACC15,
            accentColorHex = 0xFFF472B6,
            hairColorHex = 0xFF3B2118,
            headGear = HeadGearStyle.BEANIE,
            hasScarf = true,
            speedFeelTagFa = "خلاق"
        ),
        RunnerCharacter(
            id = "parsa",
            nameFa = "پارسا",
            roleFa = "پارکورکار حرفه‌ای",
            bioFa = "استاد پرش روی سقف اتوبوس‌ها با هودی مشکی و خطوط سبز نئونی.",
            price = 520,
            skinColorHex = 0xFFDEA67B,
            jacketColorHex = 0xFF1E293B,
            pantsColorHex = 0xFF0F172A,
            shoeColorHex = 0xFFA3E635,
            accentColorHex = 0xFFA3E635,
            hairColorHex = 0xFF18181B,
            headGear = HeadGearStyle.HOOD,
            hasBackpack = false,
            speedFeelTagFa = "جهنده"
        ),
        RunnerCharacter(
            id = "raha",
            nameFa = "رها",
            roleFa = "مسافر کویر",
            bioFa = "با شال فیروزه‌ای و لباس خاکی-طلایی، آماده‌ی دویدن در مسیرهای سخت است.",
            price = 680,
            skinColorHex = 0xFFEBC09A,
            jacketColorHex = 0xFFD97706,
            pantsColorHex = 0xFF451A03,
            shoeColorHex = 0xFF00E5D1,
            accentColorHex = 0xFF00E5D1,
            hairColorHex = 0xFF26160D,
            headGear = HeadGearStyle.TURBAN_SCARF,
            hasCape = true,
            hasScarf = true,
            speedFeelTagFa = "مقاوم"
        ),
        RunnerCharacter(
            id = "sohrab",
            nameFa = "سهراب",
            roleFa = "سوارکار باد",
            bioFa = "زره‌پوش مدرن با شنل سرخ که حس یک قهرمان واقعی را به هر دویدن می‌دهد.",
            price = 850,
            skinColorHex = 0xFFE0A980,
            jacketColorHex = 0xFFDC2626,
            pantsColorHex = 0xFF1F2937,
            shoeColorHex = 0xFFFBBF24,
            accentColorHex = 0xFFFDE047,
            hairColorHex = 0xFF171717,
            headGear = HeadGearStyle.SPIKY_HAIR,
            hasCape = true,
            speedFeelTagFa = "جنگجو"
        ),
        RunnerCharacter(
            id = "yasmin",
            nameFa = "یاسمین",
            roleFa = "ملکه نور",
            bioFa = "لباس سپید و فیروزه‌ای با تاج درخشان؛ نماد شکوه در ایستگاه‌های شبانه.",
            price = 1100,
            skinColorHex = 0xFFF8D6B8,
            jacketColorHex = 0xFFE2E8F0,
            pantsColorHex = 0xFF0F766E,
            shoeColorHex = 0xFFFFC83D,
            accentColorHex = 0xFF2DD4BF,
            hairColorHex = 0xFF311B3F,
            headGear = HeadGearStyle.CROWN,
            hasCape = true,
            hasScarf = false,
            speedFeelTagFa = "درخشان"
        ),
        RunnerCharacter(
            id = "bardia",
            nameFa = "بردیا",
            roleFa = "فضانورد مترو",
            bioFa = "با کلاه فضایی سفید و نارنجی، در آسمان و زمین مثل شهاب‌سنگ حرکت می‌کند.",
            price = 1400,
            skinColorHex = 0xFFEDC29E,
            jacketColorHex = 0xFFF8FAFC,
            pantsColorHex = 0xFF334155,
            shoeColorHex = 0xFFFF7043,
            accentColorHex = 0xFFFF7043,
            hairColorHex = 0xFF271F19,
            headGear = HeadGearStyle.HELMET,
            hasBackpack = true,
            speedFeelTagFa = "کیهانی"
        ),
        RunnerCharacter(
            id = "mehrsa",
            nameFa = "مهرسا",
            roleFa = "پرنده پاییزی",
            bioFa = "با بال‌های تزئینی طلایی و لباس عنابی، از روی همه موانع با ظرافت می‌پرد.",
            price = 1750,
            skinColorHex = 0xFFF3CAA6,
            jacketColorHex = 0xFFBE123C,
            pantsColorHex = 0xFF4C0519,
            shoeColorHex = 0xFFFCD34D,
            accentColorHex = 0xFFFBBF24,
            hairColorHex = 0xFF2B1320,
            headGear = HeadGearStyle.WINGS_BAND,
            hasCape = true,
            speedFeelTagFa = "پروازی"
        ),
        RunnerCharacter(
            id = "rostam",
            nameFa = "رستم",
            roleFa = "افسانه زرین",
            bioFa = "قهرمان اسطوره‌ای با لباس لاجوردی و طلایی، شکست‌ناپذیر در چالش‌های سرعت.",
            price = 2200,
            skinColorHex = 0xFFD99E72,
            jacketColorHex = 0xFF1D4ED8,
            pantsColorHex = 0xFF1E1B4B,
            shoeColorHex = 0xFFFFC83D,
            accentColorHex = 0xFFFFC83D,
            hairColorHex = 0xFF111827,
            headGear = HeadGearStyle.HELMET,
            hasCape = true,
            hasScarf = true,
            speedFeelTagFa = "اسطوره‌ای"
        ),
        RunnerCharacter(
            id = "simorgh",
            nameFa = "سیمرغ",
            roleFa = "روح آسمان",
            bioFa = "کم‌یاب‌ترین شخصیت بازی با درخشش زمردی-طلایی و شنل بال‌مانند باشکوه!",
            price = 3000,
            skinColorHex = 0xFFF5D0B2,
            jacketColorHex = 0xFF059669,
            pantsColorHex = 0xFF064E3B,
            shoeColorHex = 0xFFFFD54F,
            accentColorHex = 0xFFFF6B4A,
            hairColorHex = 0xFF022C22,
            headGear = HeadGearStyle.WINGS_BAND,
            hasCape = true,
            hasScarf = true,
            speedFeelTagFa = "افسانه‌ای"
        )
    )

    fun byId(id: String): RunnerCharacter = all.firstOrNull { it.id == id } ?: all.first()
}

enum class MissionPeriod(val titleFa: String) {
    DAILY("روزانه"),
    WEEKLY("هفتگی")
}

enum class MissionMetric {
    COLLECT_COINS,
    DODGE_OBSTACLES,
    CONSECUTIVE_JUMPS,
    USE_POWERUPS,
    RUN_DISTANCE,
    REACH_SCORE,
    ROOF_RUN_METERS
}

data class Mission(
    val id: String,
    val titleFa: String,
    val descFa: String,
    val period: MissionPeriod,
    val metric: MissionMetric,
    val target: Int,
    val progress: Int,
    val rewardCoins: Int,
    val isHard: Boolean = false,
    val claimed: Boolean = false
) {
    val isComplete: Boolean get() = progress >= target
    val progressFraction: Float get() = if (target <= 0) 1f else (progress.toFloat() / target).coerceIn(0f, 1f)
}

data class Achievement(
    val id: String,
    val titleFa: String,
    val descFa: String,
    val metric: MissionMetric,
    val target: Int,
    val rewardCoins: Int,
    val badgeColorHex: Long,
    val unlocked: Boolean = false,
    val claimed: Boolean = false
)

data class ScoreRecord(
    val score: Int,
    val distanceMeters: Int,
    val coinsCollected: Int,
    val characterId: String,
    val timestampMillis: Long
)

data class GameSettings(
    val musicEnabled: Boolean = true,
    val sfxEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true,
    val highQuality: Boolean = true
)

data class PlayerSaveState(
    val coins: Int = 200,
    val highScore: Int = 0,
    val selectedCharacterId: String = "arash",
    val unlockedCharacterIds: Set<String> = setOf("arash", "nila"),
    val powerUpLevels: Map<String, Int> = PowerUpType.entries.associate { it.id to 1 },
    val totalDistance: Int = 0,
    val totalCoinsCollected: Int = 0,
    val totalRuns: Int = 0,
    val totalObstaclesDodged: Int = 0,
    val totalPowerUpsUsed: Int = 0,
    val maxConsecutiveJumps: Int = 0,
    val totalRoofMeters: Int = 0,
    val missions: List<Mission> = emptyList(),
    val achievements: List<Achievement> = emptyList(),
    val scoreHistory: List<ScoreRecord> = emptyList(),
    val settings: GameSettings = GameSettings(),
    val dailyKey: String = "",
    val weeklyKey: String = ""
) {
    fun powerUpLevel(type: PowerUpType): Int = (powerUpLevels[type.id] ?: 1).coerceIn(1, 5)
    val selectedCharacter: RunnerCharacter get() = CharacterCatalog.byId(selectedCharacterId)
}

data class ActivePowerUpState(
    val type: PowerUpType,
    val remainingSec: Float,
    val maxSec: Float
) {
    val fraction: Float get() = if (maxSec <= 0f) 0f else (remainingSec / maxSec).coerceIn(0f, 1f)
}

data class RunSummary(
    val score: Int = 0,
    val bestScore: Int = 0,
    val isNewRecord: Boolean = false,
    val distanceMeters: Int = 0,
    val coinsCollected: Int = 0,
    val obstaclesDodged: Int = 0,
    val powerUpsUsed: Int = 0,
    val maxConsecutiveJumps: Int = 0,
    val roofMeters: Int = 0,
    val characterId: String = "arash",
    val completedMissionsCount: Int = 0
)

data class HudSnapshot(
    val score: Int = 0,
    val bestScore: Int = 0,
    val distanceMeters: Int = 0,
    val coins: Int = 0,
    val speedKmh: Int = 32,
    val scoreMultiplier: Int = 1,
    val activePowerUps: List<ActivePowerUpState> = emptyList(),
    val consecutiveJumps: Int = 0,
    val bannerMessage: String? = null,
    val bannerIsPositive: Boolean = true,
    val inSecretZone: Boolean = false,
    val showSwipeHint: Boolean = true,
    val onRoof: Boolean = false
)
