package com.example.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.example.data.PlayerProfileDoc
import com.example.game.StoryCatalog
import com.example.viewmodel.GameUiSettings

enum class GameFullScreenPage {
    NONE,
    EXPLORER_NOTEBOOK,
    SETTINGS,
    CHARACTER_BACKPACK_HUB,
    MODEL_REVIEW,
}

data class ExplorerNotebookEntry(
    val id: String,
    val title: String,
    val locationFa: String,
    val actFa: String,
    val actShortFa: String,
    val unlocked: Boolean,
    val displayBody: String,
    val pixelAnalysisFa: String?,
)

data class ExplorerNotebookUiState(
    val entries: List<ExplorerNotebookEntry>,
    val unlockedCount: Int,
    val totalCount: Int,
    val headerSummary: String,
)

private val actFullTitles = mapOf(
    "پرده ۱" to "پرده ۱: بیداری در جنگل انبوه",
    "پرده ۲" to "پرده ۲: آن‌سوی رودخانه و سنگلاخ",
    "پرده ۳" to "پرده ۳: غار تاریک و دره‌ی راهزنان",
    "پرده ۴" to "پرده ۴: کوهستان یخبندان و راز سقوط",
    "پرده ۵" to "پرده ۵: آرنا و قلب جنگل",
)

private val logPixelNotes = mapOf(
    "log_1" to "نخستین سنگ‌نوشته‌ی بازمانده از عصر معماران در تپه‌ی پایگاه؛ تأکید بر برداشت متعادل و بازگشت طبیعی منابع جنگل.",
    "log_2" to "ثبت مسیر عبور به سوی کرانه‌ی رودخانه و ترکیب خاک رس و آهک برای سازه‌های مقاوم در برابر رطوبت.",
    "log_3" to "گزارش مهندسی معماران درباره‌ی کوره‌های سنگلاخ و رفتار تهاجمی شکارچیان سنگی هنگام غروب.",
    "log_4" to "هشدار تیم استخراج درباره‌ی فضای کم‌نور غار تاریک و نشانه‌های نخستین ظهور سایه‌های بی‌صدا.",
    "log_5" to "مستندات فنی دستگاه جابه‌جایی سازه‌ها برای انتقال بدون آسیب تجهیزات و مدیریت مصرف باتری.",
    "log_6" to "یادداشت راهزنان دره درباره‌ی شکستن قفل‌های سنگی با آهن و تلاش برای تصرف هسته‌های آبی.",
    "log_7" to "تحلیل آسیب‌شناسی شکاف هسته‌ی مرکزی؛ تایید بی‌اثربودن سلاح‌های ساده و نیاز به انرژی و آتش واقعی.",
    "log_8" to "شرح پروتکل امنیتی قفل‌های سنگی معماران؛ آزمون ادراک برای سپردن ابزارهای انرژی‌محور.",
    "log_9" to "رمزگشایی فرمان خودکار هسته پس از ۲۱۳ سال؛ افشای دلیل اصلی ارسال پالس اضطراری به مدار پیکسل.",
    "log_10" to "پیام پایانی معماران در دروازه‌ی آرنا؛ حقیقت پیوند سایه‌ها با خاطره‌ی آسیب‌دیده‌ی جنگل.",
)

private fun normalizeActKey(rawActFa: String): String = when {
    rawActFa.startsWith("پرده ۴") -> "پرده ۴"
    else -> rawActFa
}

/**
 * Spoiler-free Explorer Notebook state builder:
 * uncollected logs never reveal their landmark title, biome/location, or locked act name.
 */
fun buildExplorerNotebookState(profile: PlayerProfileDoc): ExplorerNotebookUiState {
    val unlockedSet = profile.unlockedLogs.toSet()
    val unlockedActs = StoryCatalog.dataLogs
        .filter { it.id in unlockedSet }
        .map { normalizeActKey(it.actFa) }
        .toSet()

    val entries = StoryCatalog.dataLogs.mapIndexed { index, log ->
        val unlocked = log.id in unlockedSet
        val actKey = normalizeActKey(log.actFa)
        val actUnlocked = actKey in unlockedActs
        val resolvedActHeader = if (actUnlocked) {
            actFullTitles[actKey] ?: actKey
        } else {
            "$actKey • منطقه‌ی ناشناخته"
        }

        if (unlocked) {
            ExplorerNotebookEntry(
                id = log.id,
                title = log.title,
                locationFa = log.locationFa,
                actFa = resolvedActHeader,
                actShortFa = actKey,
                unlocked = true,
                displayBody = log.body,
                pixelAnalysisFa = logPixelNotes[log.id],
            )
        } else {
            ExplorerNotebookEntry(
                id = log.id,
                title = "لوح ${toPersianDigits(index + 1)} • کشف‌نشده",
                locationFa = "رمزنگاری‌شده",
                actFa = resolvedActHeader,
                actShortFa = actKey,
                unlocked = false,
                displayBody = "داده‌ی این لوح هنوز رمزگشایی نشده است. در کاوش مناطق جدید به دنبال فرستنده‌ی آن بگرد تا نام و متن کاملش ثبت شود.",
                pixelAnalysisFa = null,
            )
        }
    }
    val unlockedCount = entries.count { it.unlocked }
    val totalCount = entries.size
    return ExplorerNotebookUiState(
        entries = entries,
        unlockedCount = unlockedCount,
        totalCount = totalCount,
        headerSummary = "دفترچه کاوش • ${toPersianDigits(unlockedCount)} از ${toPersianDigits(totalCount)} لوح",
    )
}

data class GameSettingsScreenState(
    val displayName: String,
    val level: Long,
    val unlockedLogsCount: Int,
    val totalLogsCount: Int,
    val hapticsEnabled: Boolean,
    val ambientParticles: Boolean,
    val hudOpacity: Float,
    val hudOpacityPercent: Int,
    val timeOfDayOverrideHours: Float?,
    val isAccountMode: Boolean,
)

class GameSettingsActions(
    val onToggleHaptics: (Boolean) -> Unit,
    val onToggleAmbientParticles: (Boolean) -> Unit,
    val onChangeHudOpacity: (Float) -> Unit,
    val onChangeTimeOfDayOverride: (Float?) -> Unit,
    val onResetDefaults: () -> Unit,
    val onReplayPrologue: () -> Unit,
    val onReturnToMainMenu: (() -> Unit)?,
    val onSignOut: (() -> Unit)?,
    val onClose: () -> Unit,
)

data class GameSettingsController(
    val state: GameSettingsScreenState,
    val actions: GameSettingsActions,
)

@Composable
fun rememberGameSettingsController(
    profile: PlayerProfileDoc,
    settings: GameUiSettings,
    onUpdateSettings: (GameUiSettings) -> Unit,
    onReplayPrologue: () -> Unit,
    onReturnToMainMenu: (() -> Unit)? = null,
    onSignOut: (() -> Unit)? = null,
    onClose: () -> Unit,
): GameSettingsController {
    return remember(
        profile.displayName,
        profile.level,
        profile.unlockedLogs,
        settings,
        onUpdateSettings,
        onReplayPrologue,
        onReturnToMainMenu,
        onSignOut,
        onClose,
    ) {
        val totalLogs = StoryCatalog.dataLogs.size
        val unlockedLogs = profile.unlockedLogs.count { id -> StoryCatalog.dataLogs.any { it.id == id } }
        val state = GameSettingsScreenState(
            displayName = profile.displayName,
            level = profile.level.coerceAtLeast(1L),
            unlockedLogsCount = unlockedLogs,
            totalLogsCount = totalLogs,
            hapticsEnabled = settings.hapticsEnabled,
            ambientParticles = settings.ambientParticles,
            hudOpacity = settings.hudOpacity,
            hudOpacityPercent = (settings.hudOpacity * 100).toInt(),
            timeOfDayOverrideHours = settings.timeOfDayOverrideHours,
            isAccountMode = onSignOut != null,
        )
        val actions = GameSettingsActions(
            onToggleHaptics = { enabled ->
                onUpdateSettings(settings.copy(hapticsEnabled = enabled))
            },
            onToggleAmbientParticles = { enabled ->
                onUpdateSettings(settings.copy(ambientParticles = enabled))
            },
            onChangeHudOpacity = { opacity ->
                onUpdateSettings(settings.copy(hudOpacity = opacity.coerceIn(0.45f, 1.0f)))
            },
            onChangeTimeOfDayOverride = { hours ->
                onUpdateSettings(settings.copy(timeOfDayOverrideHours = hours?.coerceIn(0f, 23.95f)))
            },
            onResetDefaults = {
                onUpdateSettings(GameUiSettings())
            },
            onReplayPrologue = {
                onClose()
                onReplayPrologue()
            },
            onReturnToMainMenu = onReturnToMainMenu?.let { returnMenu ->
                {
                    onClose()
                    returnMenu()
                }
            },
            onSignOut = onSignOut?.let { signOut ->
                {
                    onClose()
                    signOut()
                }
            },
            onClose = onClose,
        )
        GameSettingsController(state = state, actions = actions)
    }
}

@Composable
fun FullScreenExplorerNotebookPage(
    profile: PlayerProfileDoc,
    onClose: () -> Unit,
    onReplayPrologue: (() -> Unit)? = null,
) {
    val notebookState = remember(profile.unlockedLogs) { buildExplorerNotebookState(profile) }
    ExplorerNotebookContent(
        profile = profile,
        notebookState = notebookState,
        onReplayPrologue = onReplayPrologue,
        onClose = onClose,
    )
}

@Composable
fun FullScreenSettingsPage(
    profile: PlayerProfileDoc,
    settings: GameUiSettings,
    onUpdateSettings: (GameUiSettings) -> Unit,
    onReplayPrologue: () -> Unit,
    onReturnToMainMenu: (() -> Unit)? = null,
    onSignOut: (() -> Unit)? = null,
    onClose: () -> Unit,
) {
    val controller = rememberGameSettingsController(
        profile = profile,
        settings = settings,
        onUpdateSettings = onUpdateSettings,
        onReplayPrologue = onReplayPrologue,
        onReturnToMainMenu = onReturnToMainMenu,
        onSignOut = onSignOut,
        onClose = onClose,
    )
    SettingsPanelContent(controller = controller)
}
