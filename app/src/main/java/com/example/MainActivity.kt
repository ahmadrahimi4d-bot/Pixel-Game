package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.GameRepository
import com.example.ui.GameHudScreen
import com.example.ui.MainMenuScreen
import com.example.ui.PrologueScreen
import com.example.ui.StudioSplashScreen
import com.example.ui.components.GamePrologueSubtitlePlaque
import com.example.ui.components.GamePulseLoader
import com.example.ui.theme.HealthCrimson
import com.example.ui.theme.IvoryCream
import com.example.ui.theme.ObsidianForest
import com.example.ui.theme.PixelGameTheme
import com.example.viewmodel.GameViewModel
import com.example.viewmodel.UiState
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val context = LocalContext.current.applicationContext
            val repository = remember { GameRepository(context, cloudSyncEnabled = false) }
            val viewModel: GameViewModel = viewModel(
                factory = GameViewModel.Factory(
                    userId = GameRepository.LOCAL_USER_ID,
                    displayName = "پیکسل",
                    repository = repository,
                ),
            )
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val showMainMenu by viewModel.showMainMenu.collectAsStateWithLifecycle()
            val settings by viewModel.uiSettings.collectAsStateWithLifecycle()

            var showSplash by remember { mutableStateOf(true) }
            LaunchedEffect(Unit) {
                delay(1_800L)
                showSplash = false
            }

            PixelGameTheme(hapticsEnabled = settings.hapticsEnabled) {
                Crossfade(
                    targetState = showSplash,
                    animationSpec = tween(durationMillis = 420),
                    label = "splash_transition",
                ) { splashing ->
                    if (splashing) {
                        StudioSplashScreen(onSkip = { showSplash = false })
                    } else {
                        AppContent(
                            uiState = uiState,
                            showMainMenu = showMainMenu,
                            settings = settings,
                            viewModel = viewModel,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AppContent(
    uiState: UiState<com.example.data.PlayerProfileDoc>,
    showMainMenu: Boolean,
    settings: com.example.viewmodel.GameUiSettings,
    viewModel: GameViewModel,
) {
    when (val state = uiState) {
            is UiState.Loading -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(ObsidianForest)
                        .safeDrawingPadding(),
                    contentAlignment = Alignment.Center,
                ) {
                    GamePrologueSubtitlePlaque(
                        modifier = Modifier.width(340.dp),
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            GamePulseLoader(size = 38.dp)
                            Text("در حال آماده‌سازی دنیای پیکسل...", color = IvoryCream)
                        }
                    }
                }
            }
            is UiState.Error -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(ObsidianForest)
                        .safeDrawingPadding()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    GamePrologueSubtitlePlaque(
                        modifier = Modifier.width(380.dp),
                    ) {
                        Text(
                            text = "خطا در بارگذاری پایگاه: ${state.message}",
                            color = HealthCrimson,
                            style = MaterialTheme.typography.titleSmall,
                        )
                    }
                }
            }
            is UiState.Success -> {
                val profile = state.data
                val destination = when {
                    showMainMenu -> "MAIN_MENU"
                    !profile.prologueSeen -> "PROLOGUE"
                    else -> "GAMEPLAY"
                }
                Crossfade(targetState = destination, label = "screen_flow") { dest ->
                    when (dest) {
                        "MAIN_MENU" -> MainMenuScreen(
                            profile = profile,
                            settings = settings,
                            onContinueExploration = { viewModel.enterGameFromMenu() },
                            onUpdateSettings = { viewModel.updateUiSettings(it) },
                            onReplayPrologue = { viewModel.replayPrologue() },
                        )
                        "PROLOGUE" -> PrologueScreen(
                            onComplete = { viewModel.markPrologueSeen() },
                        )
                        else -> GameHudScreen(
                            profile = profile,
                            settings = settings,
                            viewModel = viewModel,
                        )
                    }
                }
            }
        }
}
