package com.example.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.GameItemCatalog
import com.example.game.GameItemDef
import com.example.game.ItemCategory
import com.example.game.StoryCatalog
import com.example.ui.components.ChamferedHudSurface
import com.example.ui.components.ChamferedShape
import com.example.ui.components.CharacterBackpackItemGlyph
import com.example.ui.components.HudCleanText
import com.example.ui.theme.AmberCopper
import com.example.ui.theme.CyanEnergy
import com.example.ui.theme.HudIvory
import com.example.ui.theme.LocalGameHapticsEnabled
import com.example.ui.theme.VazirmatnFontFamily

private data class CharacterLoreEntry(
    val name: String,
    val role: String,
    val badge: String,
    val summary: String,
    val badgeBg: Color,
    val badgeFg: Color,
    val locked: Boolean = false,
)

private data class BiomeAtlasEntry(
    val id: String,
    val nameFa: String,
    val unlocked: Boolean,
)

@Composable
internal fun ExplorerNotebookWorldTab(
    unlockedLogs: Set<String>,
    scale: Float,
    onReplayPrologue: (() -> Unit)?,
) {
    val hapticsEnabled = LocalGameHapticsEnabled.current
    val haptic = LocalHapticFeedback.current

    val shadowFactionUnlocked = "log_7" in unlockedLogs || "log_9" in unlockedLogs || "log_10" in unlockedLogs
    val characters = remember(shadowFactionUnlocked) {
        listOf(
            CharacterLoreEntry(
                name = "پیکسل",
                role = "ربات کاوشگر • قهرمان اصلی",
                badge = "متحد",
                summary = "پس از سقوط اضطراری، با ساخت‌وساز از صفر، راز معماران را کشف می‌کند.",
                badgeBg = Color(0xFF142D38),
                badgeFg = Color(0xFF8BE2FF),
            ),
            CharacterLoreEntry(
                name = "هوهو",
                role = "جغد شاهد تاریخ • راهنما",
                badge = "راهنما",
                summary = "نگهبان خاطره‌های کهن جنگل؛ مسیر پورتال‌ها و هشدارهای جهان را می‌گوید.",
                badgeBg = Color(0xFF2B2012),
                badgeFg = AmberCopper,
            ),
            CharacterLoreEntry(
                name = "نارنج",
                role = "روباه کنجکاو • همراه طبیعت",
                badge = "همراه",
                summary = "همیشه کنار پیکسل است و با نزدیک شدن غارهای مخفی و خطر هشدار می‌دهد.",
                badgeBg = Color(0xFF152B23),
                badgeFg = Color(0xFF7BE0AE),
            ),
            if (shadowFactionUnlocked) {
                CharacterLoreEntry(
                    name = "سایه‌های حافظه",
                    role = "پژواک هسته‌ی آسیب‌دیده",
                    badge = "افشاشده",
                    summary = "نگهبانانِ سرگردانِ پالس خاموش؛ تنها با آتش واقعی و انرژی هسته آرام می‌گیرند.",
                    badgeBg = Color(0xFF2E1821),
                    badgeFg = Color(0xFFF39EB0),
                )
            } else {
                CharacterLoreEntry(
                    name = "نیروی ناشناخته",
                    role = "پرونده‌ی قفل • کشف‌نشده",
                    badge = "رمزنگاری",
                    summary = "با پیشروی در مناطق بعدی و رویارویی با تهدیدهای پنهان، این پرونده باز می‌شود.",
                    badgeBg = Color(0xFF1A222B),
                    badgeFg = Color(0xFF8FA2B2),
                    locked = true,
                )
            },
        )
    }

    val unknownRegionLabel = stringResource(R.string.nb_unknown_region)
    val biomes = remember(unlockedLogs, unknownRegionLabel) {
        listOf(
            BiomeAtlasEntry("forest", "جنگل انبوه", unlocked = true),
            BiomeAtlasEntry("river", "رودخانه و سنگلاخ", unlocked = "log_2" in unlockedLogs || "log_3" in unlockedLogs),
            BiomeAtlasEntry("cave", "غار تاریک و دره", unlocked = "log_4" in unlockedLogs || "log_5" in unlockedLogs || "log_6" in unlockedLogs),
            BiomeAtlasEntry("frost", "کوهستان یخبندان", unlocked = "log_7" in unlockedLogs || "log_8" in unlockedLogs || "log_9" in unlockedLogs),
            BiomeAtlasEntry("arena", "آرنا", unlocked = "log_10" in unlockedLogs),
        )
    }

    val scrollState = rememberScrollState()
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .testTag("notebook_world_tab"),
            verticalArrangement = Arrangement.spacedBy(8.dp * scale),
        ) {
            // 2x2 Characters & Factions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp * scale),
            ) {
                CharacterLoreCard(entry = characters[0], scale = scale, modifier = Modifier.weight(1f))
                CharacterLoreCard(entry = characters[1], scale = scale, modifier = Modifier.weight(1f))
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp * scale),
            ) {
                CharacterLoreCard(entry = characters[2], scale = scale, modifier = Modifier.weight(1f))
                CharacterLoreCard(entry = characters[3], scale = scale, modifier = Modifier.weight(1f))
            }

            // 5-Biome Atlas Strip (Zero spoiler for locked regions)
            ChamferedHudSurface(
                chamfer = 5.5.dp * scale,
                fillBrush = Brush.verticalGradient(colors = listOf(Color(0xE0111923), Color(0xEE0B1016))),
                recessedGutterColor = null,
                outerBorderColor = HudIvory.copy(alpha = 0.22f),
                outerBorderWidth = 0.85.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 11.dp * scale, vertical = 8.dp * scale),
                    verticalArrangement = Arrangement.spacedBy(6.dp * scale),
                ) {
                    HudCleanText(
                        text = stringResource(R.string.nb_atlas_title),
                        fontSize = (9.6f * scale).sp,
                        fontWeight = FontWeight.Bold,
                        color = AmberCopper,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp * scale),
                    ) {
                        biomes.forEach { biome ->
                            val bg = if (biome.unlocked) Color(0xFF142A2B) else Color(0xFF10151C)
                            val border = if (biome.unlocked) Color(0xFF45AA89) else HudIvory.copy(alpha = 0.14f)
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(25.dp * scale)
                                    .clip(ChamferedShape(4.dp * scale))
                                    .background(bg)
                                    .border(0.75.dp, border, ChamferedShape(4.dp * scale))
                                    .padding(horizontal = 4.dp * scale),
                                contentAlignment = Alignment.Center,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp * scale),
                                ) {
                                    if (!biome.unlocked) {
                                        Icon(
                                            imageVector = Icons.Rounded.Lock,
                                            contentDescription = null,
                                            tint = Color(0xFF7B8C9C),
                                            modifier = Modifier.size(9.5.dp * scale),
                                        )
                                    }
                                    HudCleanText(
                                        text = if (biome.unlocked) biome.nameFa else unknownRegionLabel,
                                        fontSize = (7.9f * scale).sp,
                                        fontWeight = if (biome.unlocked) FontWeight.Bold else FontWeight.Medium,
                                        color = if (biome.unlocked) HudIvory else Color(0xFF7B8C9C),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Prologue Archive (3 comic frames + Review Prologue button)
            ChamferedHudSurface(
                chamfer = 5.5.dp * scale,
                fillBrush = Brush.verticalGradient(colors = listOf(Color(0xE0111923), Color(0xEE0B1016))),
                recessedGutterColor = null,
                outerBorderColor = HudIvory.copy(alpha = 0.22f),
                outerBorderWidth = 0.85.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 11.dp * scale, vertical = 8.dp * scale),
                    verticalArrangement = Arrangement.spacedBy(7.dp * scale),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        HudCleanText(
                            text = stringResource(R.string.nb_prologue_archive_title),
                            fontSize = (9.6f * scale).sp,
                            fontWeight = FontWeight.Bold,
                            color = HudIvory,
                        )

                        if (onReplayPrologue != null) {
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .height(26.dp * scale)
                                    .clip(ChamferedShape(4.dp * scale))
                                    .background(Color(0xEE18313A))
                                    .border(0.85.dp, CyanEnergy.copy(alpha = 0.55f), ChamferedShape(4.dp * scale))
                                    .clickable(
                                        role = Role.Button,
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = ripple(color = HudIvory.copy(alpha = 0.22f)),
                                        onClick = {
                                            if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onReplayPrologue()
                                        },
                                    )
                                    .padding(horizontal = 10.dp * scale)
                                    .testTag("notebook_replay_prologue_button"),
                                contentAlignment = Alignment.Center,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp * scale),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.PlayArrow,
                                        contentDescription = null,
                                        tint = HudIvory,
                                        modifier = Modifier.size(12.dp * scale),
                                    )
                                    HudCleanText(
                                        text = stringResource(R.string.nb_prologue_review),
                                        fontSize = (8.4f * scale).sp,
                                        fontWeight = FontWeight.Bold,
                                        color = HudIvory,
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp * scale),
                    ) {
                        StoryCatalog.prologueSlides.forEach { slide ->
                            val artRes = when (slide.visualTag) {
                                "ORBIT" -> R.drawable.img_prologue_orbit
                                "CRASH" -> R.drawable.img_prologue_crash
                                else -> R.drawable.img_prologue_awaken
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(64.dp * scale)
                                    .clip(ChamferedShape(5.dp * scale))
                                    .border(0.8.dp, HudIvory.copy(alpha = 0.22f), ChamferedShape(5.dp * scale)),
                            ) {
                                Image(
                                    painter = painterResource(id = artRes),
                                    contentDescription = slide.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize(),
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.verticalGradient(
                                                colors = listOf(Color.Transparent, Color(0xDC080B0F)),
                                            ),
                                        ),
                                )
                                Text(
                                    text = "${toPersianDigits(slide.index + 1)}. ${slide.title}",
                                    style = TextStyle(
                                        fontFamily = VazirmatnFontFamily,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = (8.0f * scale).sp,
                                        color = HudIvory,
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier
                                        .align(Alignment.BottomStart)
                                        .padding(horizontal = 7.dp * scale, vertical = 5.dp * scale),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CharacterLoreCard(
    entry: CharacterLoreEntry,
    scale: Float,
    modifier: Modifier = Modifier,
) {
    ChamferedHudSurface(
        chamfer = 5.5.dp * scale,
        fillBrush = Brush.verticalGradient(
            colors = if (entry.locked) {
                listOf(Color(0xC80F141A), Color(0xDC0A0D12))
            } else {
                listOf(Color(0xE8121B25), Color(0xF20B1016))
            },
        ),
        recessedGutterColor = null,
        outerBorderColor = HudIvory.copy(alpha = if (entry.locked) 0.14f else 0.24f),
        outerBorderWidth = 0.85.dp,
        modifier = modifier.height(74.dp * scale),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 11.dp * scale, vertical = 8.dp * scale),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    HudCleanText(
                        text = entry.name,
                        fontSize = (10.2f * scale).sp,
                        fontWeight = FontWeight.Bold,
                        color = if (entry.locked) Color(0xFF9EB0C0) else HudIvory,
                    )
                    HudCleanText(
                        text = entry.role,
                        fontSize = (7.9f * scale).sp,
                        fontWeight = FontWeight.Medium,
                        color = if (entry.locked) Color(0xFF7B8C9C) else AmberCopper.copy(alpha = 0.90f),
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(ChamferedShape(3.5.dp * scale))
                        .background(entry.badgeBg)
                        .border(0.65.dp, entry.badgeFg.copy(alpha = 0.45f), ChamferedShape(3.5.dp * scale))
                        .padding(horizontal = 6.dp * scale, vertical = 2.dp * scale),
                ) {
                    HudCleanText(
                        text = entry.badge,
                        fontSize = (7.6f * scale).sp,
                        fontWeight = FontWeight.Bold,
                        color = entry.badgeFg,
                    )
                }
            }

            Text(
                text = entry.summary,
                style = TextStyle(
                    fontFamily = VazirmatnFontFamily,
                    fontWeight = FontWeight.Normal,
                    fontSize = (8.1f * scale).sp,
                    lineHeight = (11.5f * scale).sp,
                    color = if (entry.locked) Color(0xFF8393A2) else Color(0xFFB3C3D1),
                ),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private enum class SurvivalGuideFilter {
    ALL,
    TOOLS_WEAPONS,
    RESOURCES,
    HUNTING,
}

private val huntingItemIds = setOf("rope_trap", "meat_raw", "hide", "fat", "bone", "sinew", "feather")

@Composable
internal fun ExplorerNotebookGuideTab(scale: Float) {
    val hapticsEnabled = LocalGameHapticsEnabled.current
    val haptic = LocalHapticFeedback.current
    var activeFilter by remember { mutableStateOf(SurvivalGuideFilter.ALL) }

    val filteredItems = remember(activeFilter) {
        when (activeFilter) {
            SurvivalGuideFilter.ALL -> GameItemCatalog.items
            SurvivalGuideFilter.TOOLS_WEAPONS -> GameItemCatalog.items.filter {
                it.category == ItemCategory.TOOL || it.category == ItemCategory.WEAPON
            }
            SurvivalGuideFilter.RESOURCES -> GameItemCatalog.items.filter {
                it.category == ItemCategory.RESOURCE && it.id !in huntingItemIds
            }
            SurvivalGuideFilter.HUNTING -> GameItemCatalog.items.filter {
                it.id in huntingItemIds
            }
        }
    }

    var selectedItemId by remember(filteredItems) {
        mutableStateOf(filteredItems.firstOrNull()?.id ?: "")
    }
    val selectedItem = filteredItems.firstOrNull { it.id == selectedItemId } ?: filteredItems.firstOrNull()

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .testTag("notebook_guide_tab"),
            verticalArrangement = Arrangement.spacedBy(7.dp * scale),
        ) {
            // Filter Chips Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(7.dp * scale),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                GuideFilterChip(
                    label = stringResource(R.string.nb_guide_filter_all),
                    selected = activeFilter == SurvivalGuideFilter.ALL,
                    scale = scale,
                    testTag = "guide_filter_all",
                    onClick = {
                        if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        activeFilter = SurvivalGuideFilter.ALL
                    },
                )
                GuideFilterChip(
                    label = stringResource(R.string.nb_guide_filter_tools),
                    selected = activeFilter == SurvivalGuideFilter.TOOLS_WEAPONS,
                    scale = scale,
                    testTag = "guide_filter_tools",
                    onClick = {
                        if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        activeFilter = SurvivalGuideFilter.TOOLS_WEAPONS
                    },
                )
                GuideFilterChip(
                    label = stringResource(R.string.nb_guide_filter_resources),
                    selected = activeFilter == SurvivalGuideFilter.RESOURCES,
                    scale = scale,
                    testTag = "guide_filter_resources",
                    onClick = {
                        if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        activeFilter = SurvivalGuideFilter.RESOURCES
                    },
                )
                GuideFilterChip(
                    label = stringResource(R.string.nb_guide_filter_hunt),
                    selected = activeFilter == SurvivalGuideFilter.HUNTING,
                    scale = scale,
                    testTag = "guide_filter_hunt",
                    onClick = {
                        if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        activeFilter = SurvivalGuideFilter.HUNTING
                    },
                )
            }

            // Grid of Monochrome Ivory Item Cards
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(bottom = 2.dp * scale),
                horizontalArrangement = Arrangement.spacedBy(8.dp * scale),
                verticalArrangement = Arrangement.spacedBy(8.dp * scale),
            ) {
                items(items = filteredItems, key = { it.id }) { item ->
                    GuideItemGridCard(
                        item = item,
                        selected = item.id == selectedItem?.id,
                        scale = scale,
                        onClick = {
                            if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            selectedItemId = item.id
                        },
                    )
                }
            }

            // Selected Item Detail Strip
            if (selectedItem != null) {
                ChamferedHudSurface(
                    chamfer = 5.dp * scale,
                    fillBrush = Brush.verticalGradient(colors = listOf(Color(0xE8121B24), Color(0xF20B1016))),
                    recessedGutterColor = null,
                    outerBorderColor = AmberCopper.copy(alpha = 0.45f),
                    outerBorderWidth = 0.85.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("guide_selected_detail_bar"),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp * scale, vertical = 7.dp * scale),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp * scale),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(28.dp * scale)
                                .clip(ChamferedShape(4.dp * scale))
                                .background(Color(0xFF151E28))
                                .border(0.7.dp, AmberCopper.copy(alpha = 0.45f), ChamferedShape(4.dp * scale)),
                            contentAlignment = Alignment.Center,
                        ) {
                            CharacterBackpackItemGlyph(
                                itemId = selectedItem.id,
                                iconDescription = selectedItem.titleFa,
                                alpha = 0.96f,
                                tintOverride = HudIvory,
                                modifier = Modifier.size(18.dp * scale),
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(1.5.dp * scale),
                        ) {
                            HudCleanText(
                                text = "${selectedItem.titleFa} • ${selectedItem.category.titleFa}",
                                fontSize = (9.4f * scale).sp,
                                fontWeight = FontWeight.Bold,
                                color = AmberCopper,
                            )
                            Text(
                                text = selectedItem.descriptionFa,
                                style = TextStyle(
                                    fontFamily = VazirmatnFontFamily,
                                    fontWeight = FontWeight.Normal,
                                    fontSize = (8.3f * scale).sp,
                                    lineHeight = (12.2f * scale).sp,
                                    color = HudIvory.copy(alpha = 0.88f),
                                ),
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

@Composable
private fun GuideFilterChip(
    label: String,
    selected: Boolean,
    scale: Float,
    testTag: String,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .height(25.dp * scale)
            .clip(ChamferedShape(4.dp * scale))
            .background(if (selected) Color(0xEE874E1C) else Color(0xD8121922))
            .border(
                width = 0.85.dp,
                color = if (selected) AmberCopper else HudIvory.copy(alpha = 0.20f),
                shape = ChamferedShape(4.dp * scale),
            )
            .clickable(
                role = Role.Tab,
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(color = HudIvory.copy(alpha = 0.22f)),
                onClick = onClick,
            )
            .padding(horizontal = 11.dp * scale)
            .testTag(testTag),
        contentAlignment = Alignment.Center,
    ) {
        HudCleanText(
            text = label,
            fontSize = (8.6f * scale).sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) HudIvory else Color(0xFFB3C3D1),
        )
    }
}

@Composable
private fun GuideItemGridCard(
    item: GameItemDef,
    selected: Boolean,
    scale: Float,
    onClick: () -> Unit,
) {
    ChamferedHudSurface(
        chamfer = 5.dp * scale,
        fillBrush = Brush.verticalGradient(
            colors = if (selected) {
                listOf(Color(0xEB222A33), Color(0xF5151C24))
            } else {
                listOf(Color(0xE0111923), Color(0xEE0B1016))
            },
        ),
        recessedGutterColor = null,
        outerBorderColor = if (selected) AmberCopper else HudIvory.copy(alpha = 0.20f),
        outerBorderWidth = if (selected) 0.95.dp else 0.75.dp,
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .height(54.dp * scale)
            .clip(ChamferedShape(5.dp * scale))
            .clickable(
                role = Role.Button,
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(color = HudIvory.copy(alpha = 0.20f)),
                onClick = onClick,
            )
            .testTag("guide_item_card_${item.id}"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 9.dp * scale, vertical = 6.dp * scale),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp * scale),
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp * scale)
                    .clip(ChamferedShape(4.dp * scale))
                    .background(Color(0xFF151E28))
                    .border(0.7.dp, HudIvory.copy(alpha = 0.18f), ChamferedShape(4.dp * scale)),
                contentAlignment = Alignment.Center,
            ) {
                CharacterBackpackItemGlyph(
                    itemId = item.id,
                    iconDescription = item.titleFa,
                    alpha = 0.95f,
                    tintOverride = HudIvory,
                    modifier = Modifier.size(20.dp * scale),
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.5.dp * scale),
            ) {
                HudCleanText(
                    text = item.titleFa,
                    fontSize = (9.1f * scale).sp,
                    fontWeight = FontWeight.Bold,
                    color = HudIvory,
                )
                Text(
                    text = item.subtitleFa,
                    style = TextStyle(
                        fontFamily = VazirmatnFontFamily,
                        fontWeight = FontWeight.Normal,
                        fontSize = (7.8f * scale).sp,
                        lineHeight = (10.8f * scale).sp,
                        color = Color(0xFFA7B8C6),
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
