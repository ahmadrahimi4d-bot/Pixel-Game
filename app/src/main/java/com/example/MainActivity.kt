package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.GameRepository
import com.example.ui.GameHudScreen
import com.example.ui.MainMenuScreen
import com.example.ui.PrologueScreen
import com.example.ui.components.ChamferedShape
import com.example.ui.components.GameDustMotesLayer
import com.example.ui.components.GamePrologueSubtitlePlaque
import com.example.ui.components.GamePulseLoader
import com.example.ui.theme.CopperBright
import com.example.ui.theme.CyanEnergy
import com.example.ui.theme.EmeraldGlow
import com.example.ui.theme.HealthCrimson
import com.example.ui.theme.IvoryCream
import com.example.ui.theme.ObsidianForest
import com.example.ui.theme.PixelGameTheme
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.GameViewModel
import com.example.viewmodel.UiState
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            PixelGameTheme {
                var showSplash by remember { mutableStateOf(true) }
                LaunchedEffect(Unit) {
                    delay(1_500L)
                    showSplash = false
                }
                Crossfade(targetState = showSplash, label = "splash_transition") { splashing ->
                    if (splashing) {
                        StudioSplashScreen(onSkip = { showSplash = false })
                    } else {
                        AppContent()
                    }
                }
            }
        }
    }
}

@Composable
private fun StudioSplashScreen(onSkip: () -> Unit) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { visible = true }
    val fade by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(durationMillis = 650),
        label = "splash_fade",
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(Color(0xFF0A1D2E), Color(0xFF020710))
                )
            )
            .clickable(onClick = onSkip)
            .safeDrawingPadding()
            .testTag("studio_splash_box"),
        contentAlignment = Alignment.Center,
    ) {
        GameDustMotesLayer(count = 18)
        Column(
            modifier = Modifier.alpha(fade),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Image(
                painter = painterResource(id = R.drawable.fg_studio_banner),
                contentDescription = "FG Studio",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .height(172.dp)
                    .widthIn(max = 360.dp)
                    .clip(ChamferedShape(16.dp)),
            )
            Text(
                text = "تقدیم می‌کند: پیکسل — پالسِ خاموش",
                style = MaterialTheme.typography.titleMedium,
                color = CopperBright,
            )
            Text(
                text = "برای عبور لمس کنید",
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary,
            )
        }
    }
}

@Composable
private fun AppContent() {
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

    PixelGameTheme(hapticsEnabled = settings.hapticsEnabled) {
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
}
