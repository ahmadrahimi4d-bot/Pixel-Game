package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.PlayerProfileDoc
import com.example.game.StoryCatalog
import com.example.ui.theme.HudIvory
import com.example.ui.theme.LocalGameHapticsEnabled
import com.example.ui.theme.VazirmatnFontFamily
import com.example.viewmodel.GameUiSettings

enum class GameFullScreenPage {
    NONE,
    EXPLORER_NOTEBOOK,
    SETTINGS,
    CHARACTER_BACKPACK_HUB,
}

data class ExplorerNotebookEntry(
    val id: String,
    val title: String,
    val locationFa: String,
    val actFa: String,
    val unlocked: Boolean,
    val displayBody: String,
)

data class ExplorerNotebookUiState(
    val entries: List<ExplorerNotebookEntry>,
    val unlockedCount: Int,
    val totalCount: Int,
    val headerSummary: String,
)

/**
 * Preserved Explorer Notebook domain logic: resolves unlocked vs sealed story logs
 * from [PlayerProfileDoc.unlockedLogs] and [StoryCatalog.dataLogs] for the future full-screen UI.
 */
fun buildExplorerNotebookState(profile: PlayerProfileDoc): ExplorerNotebookUiState {
    val entries = StoryCatalog.dataLogs.map { log ->
        val unlocked = log.id in profile.unlockedLogs
        ExplorerNotebookEntry(
            id = log.id,
            title = log.title,
            locationFa = log.locationFa,
            actFa = log.actFa,
            unlocked = unlocked,
            displayBody = if (unlocked) {
                log.body
            } else {
                "این لوح هنوز در «${log.locationFa}» مدفون است."
            },
        )
    }
    val unlockedCount = profile.unlockedLogs.size
    val totalCount = StoryCatalog.dataLogs.size
    return ExplorerNotebookUiState(
        entries = entries,
        unlockedCount = unlockedCount,
        totalCount = totalCount,
        headerSummary = "دفترچه کاوش • $unlockedCount / $totalCount لوح",
    )
}

data class GameSettingsScreenState(
    val displayName: String,
    val hapticsEnabled: Boolean,
    val ambientParticles: Boolean,
    val hudOpacity: Float,
    val hudOpacityPercent: Int,
    val isAccountMode: Boolean,
)

class GameSettingsActions(
    val onToggleHaptics: (Boolean) -> Unit,
    val onToggleAmbientParticles: (Boolean) -> Unit,
    val onChangeHudOpacity: (Float) -> Unit,
    val onReplayPrologue: () -> Unit,
    val onSignOut: (() -> Unit)?,
    val onClose: () -> Unit,
)

data class GameSettingsController(
    val state: GameSettingsScreenState,
    val actions: GameSettingsActions,
)

/**
 * Preserved Settings logic & callbacks: maintains haptics, ambient particles, HUD opacity,
 * prologue replay, and optional account sign-out without any legacy floating dialog UI.
 */
@Composable
fun rememberGameSettingsController(
    profile: PlayerProfileDoc,
    settings: GameUiSettings,
    onUpdateSettings: (GameUiSettings) -> Unit,
    onReplayPrologue: () -> Unit,
    onSignOut: (() -> Unit)? = null,
    onClose: () -> Unit,
): GameSettingsController {
    return remember(profile.displayName, settings, onUpdateSettings, onReplayPrologue, onSignOut, onClose) {
        val state = GameSettingsScreenState(
            displayName = profile.displayName,
            hapticsEnabled = settings.hapticsEnabled,
            ambientParticles = settings.ambientParticles,
            hudOpacity = settings.hudOpacity,
            hudOpacityPercent = (settings.hudOpacity * 100).toInt(),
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
            onReplayPrologue = {
                onClose()
                onReplayPrologue()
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

/**
 * Clean full-screen Explorer Notebook shell (old floating window visuals removed; logic preserved).
 * Detailed full-screen UI will be built in its dedicated design step.
 */
@Composable
fun FullScreenExplorerNotebookPage(
    profile: PlayerProfileDoc,
    onClose: () -> Unit,
) {
    val notebookState = remember(profile.unlockedLogs) { buildExplorerNotebookState(profile) }
    FullScreenPlaceholderScaffold(
        title = "دفترچه کاوش",
        subtitle = "صفحه تمام‌صفحه دفترچه کاوش در مرحله خودش طراحی می‌شود (${notebookState.unlockedCount} از ${notebookState.totalCount} لوح)",
        closeButtonTag = "close_menu_codex_button",
        pageTag = "fullscreen_explorer_notebook_page",
        onClose = onClose,
    )
}

/**
 * Clean full-screen Settings shell (old floating window visuals removed; logic preserved).
 * Detailed full-screen UI will be built in its dedicated design step.
 */
@Composable
fun FullScreenSettingsPage(
    profile: PlayerProfileDoc,
    settings: GameUiSettings,
    onUpdateSettings: (GameUiSettings) -> Unit,
    onReplayPrologue: () -> Unit,
    onSignOut: (() -> Unit)? = null,
    onClose: () -> Unit,
) {
    val controller = rememberGameSettingsController(
        profile = profile,
        settings = settings,
        onUpdateSettings = onUpdateSettings,
        onReplayPrologue = onReplayPrologue,
        onSignOut = onSignOut,
        onClose = onClose,
    )
    val pageTitle = if (controller.state.isAccountMode) "تنظیمات و حساب کاوشگر" else "تنظیمات"
    FullScreenPlaceholderScaffold(
        title = pageTitle,
        subtitle = "صفحه تمام‌صفحه تنظیمات در مرحله خودش طراحی می‌شود",
        closeButtonTag = "close_settings_button",
        pageTag = "fullscreen_settings_page",
        onClose = controller.actions.onClose,
    )
}

@Composable
private fun FullScreenPlaceholderScaffold(
    title: String,
    subtitle: String,
    closeButtonTag: String,
    pageTag: String,
    onClose: () -> Unit,
) {
    val hapticsEnabled = LocalGameHapticsEnabled.current
    val haptic = LocalHapticFeedback.current

    BackHandler(onBack = onClose)

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF0A0E12))
                .safeDrawingPadding()
                .padding(horizontal = 24.dp, vertical = 16.dp)
                .testTag(pageTag),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = title,
                    style = TextStyle(
                        fontFamily = VazirmatnFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                    ),
                    color = HudIvory,
                )

                Box(
                    modifier = Modifier
                        .defaultMinSize(minWidth = 84.dp, minHeight = 48.dp)
                        .border(1.dp, HudIvory.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                        .clickable {
                            if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onClose()
                        }
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                        .testTag(closeButtonTag),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "بازگشت",
                        style = TextStyle(
                            fontFamily = VazirmatnFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp,
                        ),
                        color = HudIvory,
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .weight(1f),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(
                        text = title,
                        style = TextStyle(
                            fontFamily = VazirmatnFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp,
                        ),
                        color = HudIvory,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = subtitle,
                        style = TextStyle(
                            fontFamily = VazirmatnFontFamily,
                            fontWeight = FontWeight.Normal,
                            fontSize = 13.sp,
                        ),
                        color = HudIvory.copy(alpha = 0.72f),
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}
