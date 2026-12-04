package com.example.ui

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.NoCredentialException
import com.example.R
import com.example.data.PlayerProfileDoc
import com.example.game.StoryCatalog
import com.example.ui.components.ChamferedShape
import com.example.ui.components.GameCodexWindowFrame
import com.example.ui.components.GameDustMotesLayer
import com.example.ui.components.GameImageMedallion
import com.example.ui.components.GameImageRowPlate
import com.example.ui.components.GameImageSlider
import com.example.ui.components.GameImageToggleSwitch
import com.example.ui.components.GamePrologueSubtitlePlaque
import com.example.ui.components.GamePulseLoader
import com.example.ui.components.GameSettingsSlotCard
import com.example.ui.components.GameSettingsWindowFrame
import com.example.ui.components.GameTexturedButton
import com.example.ui.components.TexturedButtonStyle
import com.example.ui.theme.AmberCopper
import com.example.ui.theme.BorderCopper
import com.example.ui.theme.CopperBright
import com.example.ui.theme.CyanEnergy
import com.example.ui.theme.HealthCrimson
import com.example.ui.theme.IvoryCream
import com.example.ui.theme.ObsidianForest
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.GameUiSettings
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.Firebase
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

@Composable
fun AuthScreen(onSignedIn: () -> Unit) {
    val activity = LocalActivity.current
    val scope = rememberCoroutineScope()
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        val host = activity ?: return@LaunchedEffect
        attemptAutoSignIn(context = host, onSuccess = onSignedIn)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        ForestKeyArtBackdrop(showParticles = true)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 24.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Image(
                    painter = painterResource(id = R.drawable.fg_studio_banner),
                    contentDescription = "FG Studio",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .height(44.dp)
                        .widthIn(max = 152.dp)
                        .clip(ChamferedShape(8.dp))
                        .border(1.5.dp, BorderCopper.copy(alpha = 0.8f), ChamferedShape(8.dp)),
                )

                GamePrologueSubtitlePlaque(
                    modifier = Modifier.width(260.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ui_icon_save),
                            contentDescription = null,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = "ذخیره‌سازی ابری فعال",
                            style = MaterialTheme.typography.labelMedium,
                            color = IvoryCream,
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom,
            ) {
                Column(
                    modifier = Modifier.weight(1.25f),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "فصل اول: جنگل انبوه",
                        style = MaterialTheme.typography.labelLarge,
                        color = CyanEnergy,
                    )
                    Text(
                        text = "پیکسل: پالسِ خاموش",
                        style = MaterialTheme.typography.displaySmall,
                        color = CopperBright,
                    )
                    Text(
                        text = "سفینه‌ات در دل جنگل باستان سقوط کرده است. به همراه نارنج و هوهو راز پالس خاموش را کشف کن.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = IvoryCream.copy(alpha = 0.92f),
                        modifier = Modifier.widthIn(max = 460.dp),
                    )

                    if (errorMessage != null) {
                        GamePrologueSubtitlePlaque(
                            modifier = Modifier.width(340.dp),
                        ) {
                            Text(
                                text = errorMessage ?: "",
                                style = MaterialTheme.typography.bodySmall,
                                color = HealthCrimson,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.testTag("auth_error_text"),
                            )
                        }
                    }

                    GameTexturedButton(
                        onClick = {
                            val host = activity ?: return@GameTexturedButton
                            scope.launch {
                                isLoading = true
                                errorMessage = null
                                val err = signInWithGoogleInteractive(host, onSignedIn)
                                isLoading = false
                                if (err != null) errorMessage = err
                            }
                        },
                        enabled = !isLoading,
                        style = TexturedButtonStyle.EMERALD,
                        modifier = Modifier
                            .height(86.dp)
                            .testTag("google_sign_in_button"),
                    ) {
                        if (isLoading) {
                            GamePulseLoader(size = 26.dp)
                        } else {
                            Image(
                                painter = painterResource(id = R.drawable.ui_icon_play),
                                contentDescription = null,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.size(18.dp),
                            )
                            Text("ورود با حساب گوگل", fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }
                }

                Spacer(modifier = Modifier.width(20.dp))
            }
        }
    }
}

@Composable
fun MainMenuScreen(
    profile: PlayerProfileDoc,
    settings: GameUiSettings,
    onContinueExploration: () -> Unit,
    onUpdateSettings: (GameUiSettings) -> Unit,
    onReplayPrologue: () -> Unit = {},
    onSignOut: (() -> Unit)? = null,
) {
    var activeOverlay by remember { mutableStateOf(MenuOverlay.NONE) }

    if (activeOverlay != MenuOverlay.NONE) {
        BackHandler { activeOverlay = MenuOverlay.NONE }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        ForestKeyArtBackdrop(showParticles = settings.ambientParticles)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 24.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Start,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.fg_studio_banner),
                        contentDescription = "FG Studio",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .height(42.dp)
                            .widthIn(max = 144.dp)
                            .clip(ChamferedShape(8.dp))
                            .border(1.5.dp, BorderCopper, ChamferedShape(8.dp)),
                    )
                    Text(
                        text = "فصل اول • جنگل انبوه",
                        style = MaterialTheme.typography.labelMedium,
                        color = IvoryCream.copy(alpha = 0.80f),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Start,
                verticalAlignment = Alignment.Bottom,
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "پیکسل: پالسِ خاموش",
                            style = MaterialTheme.typography.displaySmall,
                            color = CopperBright,
                        )
                        Text(
                            text = "بقا، کشف معماری باستان و همگامی با طبیعت",
                            style = MaterialTheme.typography.bodySmall,
                            color = CyanEnergy,
                        )
                    }

                    GameTexturedButton(
                        onClick = onContinueExploration,
                        style = TexturedButtonStyle.EMERALD,
                        modifier = Modifier
                            .height(92.dp)
                            .testTag("menu_continue_button"),
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ui_icon_play),
                            contentDescription = null,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = if (profile.prologueSeen) "ادامه‌ی کاوش" else "آغاز ماجراجویی",
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        GameTexturedButton(
                            onClick = { activeOverlay = MenuOverlay.CODEX },
                            style = TexturedButtonStyle.COPPER,
                            modifier = Modifier
                                .height(64.dp)
                                .testTag("menu_codex_button"),
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.ui_icon_codex_book),
                                contentDescription = null,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.size(22.dp),
                            )
                            Text("دفترچه کاوش", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, maxLines = 1)
                        }

                        GameTexturedButton(
                            onClick = { activeOverlay = MenuOverlay.SETTINGS },
                            style = TexturedButtonStyle.COPPER,
                            modifier = Modifier
                                .height(64.dp)
                                .testTag("menu_settings_button"),
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.ui_icon_settings),
                                contentDescription = null,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.size(19.dp),
                            )
                            Text("تنظیمات", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = activeOverlay != MenuOverlay.NONE,
            enter = fadeIn() + scaleIn(initialScale = 0.94f),
            exit = fadeOut() + scaleOut(targetScale = 0.94f),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(ObsidianForest.copy(alpha = 0.80f))
                    .clickable(onClick = { activeOverlay = MenuOverlay.NONE })
                    .safeDrawingPadding()
                    .padding(10.dp),
                contentAlignment = Alignment.Center,
            ) {
                when (activeOverlay) {
                    MenuOverlay.CODEX -> MenuCodexDialog(profile) { activeOverlay = MenuOverlay.NONE }
                    MenuOverlay.SETTINGS -> MenuSettingsDialog(
                        profile = profile,
                        settings = settings,
                        onUpdateSettings = onUpdateSettings,
                        onReplayPrologue = {
                            activeOverlay = MenuOverlay.NONE
                            onReplayPrologue()
                        },
                        onSignOut = onSignOut?.let { signOut ->
                            {
                                activeOverlay = MenuOverlay.NONE
                                signOut()
                            }
                        },
                        onDismiss = { activeOverlay = MenuOverlay.NONE },
                    )
                    MenuOverlay.NONE -> Unit
                }
            }
        }
    }
}

private enum class MenuOverlay { NONE, CODEX, SETTINGS }

/**
 * Hand-painted mossy stone & glowing cyan rune tablet (`ui_panel_codex`) for Story Codex logs.
 */
@Composable
fun MenuCodexDialog(profile: PlayerProfileDoc, onDismiss: () -> Unit) {
    GameCodexWindowFrame(
        modifier = Modifier
            .fillMaxHeight(0.92f)
            .widthIn(max = 760.dp),
    ) {
        Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ui_icon_codex_book),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(26.dp),
                    )
                    Text(
                        text = "دفترچه کاوش • ${profile.unlockedLogs.size} / ${StoryCatalog.dataLogs.size} لوح",
                        style = MaterialTheme.typography.titleMedium,
                        color = CopperBright,
                    )
                }
                GameImageMedallion(
                    drawableRes = R.drawable.ui_hud_medallion_close,
                    contentDescription = "بستن دفترچه کاوش",
                    size = 42.dp,
                    onTap = onDismiss,
                    modifier = Modifier.testTag("close_menu_codex_button"),
                )
            }

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(StoryCatalog.dataLogs, key = { it.id }) { log ->
                    val unlocked = log.id in profile.unlockedLogs
                    GameImageRowPlate(
                        modifier = Modifier.fillMaxWidth(),
                        dimmed = !unlocked,
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Image(
                                painter = painterResource(
                                    id = if (unlocked) R.drawable.ui_icon_codex_book else R.drawable.ui_icon_lock
                                ),
                                contentDescription = null,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .size(28.dp)
                                    .alpha(if (unlocked) 1f else 0.72f),
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = log.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = if (unlocked) CyanEnergy else TextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false),
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "${log.locationFa} • ${log.actFa}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = AmberCopper,
                                    )
                                }
                                Text(
                                    text = if (unlocked) log.body else "این لوح هنوز در «${log.locationFa}» مدفون است.",
                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp, lineHeight = 17.sp),
                                    color = if (unlocked) IvoryCream else TextSecondary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Wide 16:9 hammered-copper Settings console (`ui_panel_settings_wide`) with a clean 2-column
 * non-scrolling grid of natural-aspect painted slot plates (`ui_settings_slot`).
 */
@Composable
internal fun MenuSettingsDialog(
    profile: PlayerProfileDoc,
    settings: GameUiSettings,
    onUpdateSettings: (GameUiSettings) -> Unit,
    onReplayPrologue: () -> Unit,
    onSignOut: (() -> Unit)? = null,
    onDismiss: () -> Unit,
) {
    GameSettingsWindowFrame(
        modifier = Modifier
            .fillMaxHeight(0.92f)
            .widthIn(max = 760.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ui_icon_settings),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(24.dp),
                    )
                    Text(
                        text = if (onSignOut != null) "تنظیمات و حساب کاوشگر" else "تنظیمات بازی",
                        style = MaterialTheme.typography.titleMedium,
                        color = CopperBright,
                    )
                }
                GameImageMedallion(
                    drawableRes = R.drawable.ui_hud_medallion_close,
                    contentDescription = "بستن تنظیمات",
                    size = 42.dp,
                    onTap = onDismiss,
                    modifier = Modifier.testTag("close_settings_button"),
                )
            }

            // Non-scrolling 2x2 Grid inside the wide console
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically),
            ) {
                // Row 1: Toggle switches
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    SettingSwitchSlot(
                        modifier = Modifier.weight(1f),
                        iconRes = R.drawable.ui_icon_haptics,
                        title = "لرزش لمسی دکمه‌ها",
                        checked = settings.hapticsEnabled,
                        onCheckedChange = { onUpdateSettings(settings.copy(hapticsEnabled = it)) },
                    )
                    SettingSwitchSlot(
                        modifier = Modifier.weight(1f),
                        iconRes = R.drawable.ui_icon_particles,
                        title = "ذرات و نور محیطی",
                        checked = settings.ambientParticles,
                        onCheckedChange = { onUpdateSettings(settings.copy(ambientParticles = it)) },
                    )
                }

                // Row 2: HUD Opacity slider + Local save / Prologue replay
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    GameSettingsSlotCard(modifier = Modifier.weight(1f)) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.SpaceEvenly,
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "شفافیت HUD",
                                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
                                    color = TextPrimary,
                                )
                                Text(
                                    text = "${(settings.hudOpacity * 100).toInt()}٪",
                                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
                                    color = CyanEnergy,
                                )
                            }
                            GameImageSlider(
                                value = settings.hudOpacity,
                                onValueChange = { onUpdateSettings(settings.copy(hudOpacity = it)) },
                                valueRange = 0.5f..1.0f,
                            )
                        }
                    }

                    GameSettingsSlotCard(modifier = Modifier.weight(1f)) {
                        if (onSignOut != null) {
                            Row(
                                modifier = Modifier.fillMaxSize(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = profile.displayName,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                GameTexturedButton(
                                    onClick = onSignOut,
                                    style = TexturedButtonStyle.COPPER,
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("sign_out_button"),
                                ) {
                                    Text("خروج", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, maxLines = 1)
                                }
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxSize(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Image(
                                        painter = painterResource(id = R.drawable.ui_icon_save),
                                        contentDescription = null,
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier.size(20.dp),
                                    )
                                    Text(
                                        text = "ذخیره‌ی محلی",
                                        style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp),
                                        color = TextPrimary,
                                        maxLines = 2,
                                    )
                                }
                                GameTexturedButton(
                                    onClick = onReplayPrologue,
                                    style = TexturedButtonStyle.COPPER,
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("replay_prologue_button"),
                                ) {
                                    Image(
                                        painter = painterResource(id = R.drawable.ui_icon_play),
                                        contentDescription = null,
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier.size(13.dp),
                                    )
                                    Text("مقدمه", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, maxLines = 1)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingSwitchSlot(
    @DrawableRes iconRes: Int,
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    GameSettingsSlotCard(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Image(
                    painter = painterResource(id = iconRes),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(22.dp),
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
                    color = TextPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            GameImageToggleSwitch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                switchHeight = 25.dp,
            )
        }
    }
}

@Composable
fun ForestKeyArtBackdrop(showParticles: Boolean = true) {
    val transition = rememberInfiniteTransition(label = "backdrop_breath")
    val zoom by transition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.055f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 16_000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "backdrop_zoom",
    )

    Box(modifier = Modifier.fillMaxSize()) {
        Image(
            painter = painterResource(id = R.drawable.img_forest_menu_backdrop),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .scale(zoom),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            ObsidianForest.copy(alpha = 0.32f),
                            ObsidianForest.copy(alpha = 0.62f),
                            ObsidianForest.copy(alpha = 0.88f),
                        )
                    )
                ),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            ObsidianForest.copy(alpha = 0.48f),
                            Color.Transparent,
                            ObsidianForest.copy(alpha = 0.78f),
                        )
                    )
                ),
        )
        if (showParticles) {
            GameDustMotesLayer(modifier = Modifier.alpha(0.85f))
        }
    }
}

private suspend fun attemptAutoSignIn(context: Context, onSuccess: () -> Unit) {
    try {
        val webClientId = context.getString(R.string.default_web_client_id)
        val cm = CredentialManager.create(context)
        val googleIdOption = GetGoogleIdOption.Builder()
            .setServerClientId(webClientId)
            .setFilterByAuthorizedAccounts(true)
            .setAutoSelectEnabled(true)
            .build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(googleIdOption)
            .build()
        val result = cm.getCredential(context, request)
        val cred = result.credential
        if (cred is CustomCredential && cred.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
            val tokenCred = GoogleIdTokenCredential.createFrom(cred.data)
            Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(tokenCred.idToken, null)).await()
            onSuccess()
        }
    } catch (_: NoCredentialException) {
    } catch (_: GetCredentialCancellationException) {
    } catch (_: Exception) {
    }
}

private suspend fun signInWithGoogleInteractive(context: Context, onSuccess: () -> Unit): String? {
    return try {
        val webClientId = context.getString(R.string.default_web_client_id)
        val cm = CredentialManager.create(context)
        val signInWithGoogleOption = GetSignInWithGoogleOption.Builder(webClientId).build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(signInWithGoogleOption)
            .build()
        val result = cm.getCredential(context, request)
        val cred = result.credential
        if (cred is CustomCredential && cred.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
            val tokenCred = GoogleIdTokenCredential.createFrom(cred.data)
            Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(tokenCred.idToken, null)).await()
            onSuccess()
            null
        } else {
            "نوع اعتبار گوگل نامعتبر است."
        }
    } catch (_: GetCredentialCancellationException) {
        null
    } catch (e: Exception) {
        e.localizedMessage ?: "خطا در ورود با حساب گوگل"
    }
}
