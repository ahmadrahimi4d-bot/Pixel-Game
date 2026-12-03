package com.example.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.InventoryEntryDoc
import com.example.data.PlayerProfileDoc
import com.example.game.HohoQuestCatalog
import com.example.game.StoryCatalog
import com.example.ui.components.GameImageMedallion
import com.example.ui.components.GameInventorySlotTile
import com.example.ui.components.GamePaintedTabPlate
import com.example.ui.components.GamePaintedTrackBar
import com.example.ui.components.GameQuestsWindowFrame
import com.example.ui.components.GameTexturedButton
import com.example.ui.components.ItemArtIcon
import com.example.ui.components.TexturedButtonStyle
import com.example.ui.theme.BorderCopper
import com.example.ui.theme.CopperBright
import com.example.ui.theme.CyanEnergy
import com.example.ui.theme.EmeraldGlow
import com.example.ui.theme.IvoryCream
import com.example.ui.theme.OilGold
import com.example.ui.theme.TextSecondary

private enum class HohoSanctuaryTab(val titleFa: String) {
    QUESTS("۴ مأموریت هوهو"),
    DIALOGUE("گفتگو با هوهو"),
}

/**
 * Step 2-2 HooHoo Sanctuary & 4 Quests Modal backed 100% by painted RPG assets:
 * - Frame: Carved Slate & Owl-Feather Brass (`ui_panel_quests`) with exact cavity insets
 * - 2-Column Quest Console: 4 selectable quest plaques on the right + detailed view & claim on the left
 */
@Composable
fun HohoSanctuaryAndQuestsModal(
    profile: PlayerProfileDoc,
    inventory: List<InventoryEntryDoc>,
    dialogueIndex: Int,
    onNextDialogue: () -> Unit,
    onClaimQuest: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val questStatuses = remember(profile, inventory) {
        HohoQuestCatalog.evaluateStatuses(profile, inventory)
    }
    var activeTab by remember { mutableStateOf(HohoSanctuaryTab.QUESTS) }
    var selectedQuestId by remember {
        mutableStateOf(
            questStatuses.firstOrNull { it.canClaim }?.quest?.id
                ?: questStatuses.firstOrNull { !it.claimed }?.quest?.id
                ?: questStatuses.firstOrNull()?.quest?.id
        )
    }
    val selectedStatus = remember(questStatuses, selectedQuestId) {
        questStatuses.firstOrNull { it.quest.id == selectedQuestId } ?: questStatuses.firstOrNull()
    }

    GameQuestsWindowFrame(
        modifier = Modifier
            .fillMaxHeight(0.92f)
            .widthIn(max = 800.dp)
            .testTag("hoho_dialogue_modal"),
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(36.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.hoho_portrait),
                        contentDescription = "هوهو",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .border(1.dp, BorderCopper, CircleShape),
                    )
                    Text(
                        text = "پناهگاه هوهو",
                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 13.5.sp),
                        color = CopperBright,
                        maxLines = 1,
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    GamePaintedTabPlate(
                        selected = true,
                        onClick = {},
                        modifier = Modifier
                            .width(96.dp)
                            .height(27.dp),
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            ItemArtIcon(
                                itemId = "coin",
                                contentDescription = "سکه",
                                modifier = Modifier.size(13.dp),
                            )
                            Text(
                                text = "${profile.coins} سکه",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                                fontWeight = FontWeight.Bold,
                                color = OilGold,
                                maxLines = 1,
                            )
                        }
                    }

                    GameImageMedallion(
                        drawableRes = R.drawable.ui_hud_medallion_close,
                        contentDescription = "بستن پناهگاه",
                        size = 36.dp,
                        onTap = onDismiss,
                        modifier = Modifier.testTag("hoho_dialogue_close"),
                    )
                }
            }

            // Tab switcher
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(26.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                HohoSanctuaryTab.entries.forEach { tab ->
                    val selected = activeTab == tab
                    GamePaintedTabPlate(
                        selected = selected,
                        onClick = { activeTab = tab },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .testTag("hoho_tab_${tab.name.lowercase()}"),
                    ) {
                        Text(
                            text = tab.titleFa,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) IvoryCream else TextSecondary,
                            maxLines = 1,
                        )
                    }
                }
            }

            if (activeTab == HohoSanctuaryTab.QUESTS) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    // Right Column: All 4 quests simultaneously visible & selectable
                    Column(
                        modifier = Modifier
                            .weight(0.47f)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        questStatuses.forEach { status ->
                            val q = status.quest
                            val isSelected = selectedStatus?.quest?.id == q.id
                            val badgeText = when {
                                status.canClaim -> "دریافت"
                                status.claimed -> "تکمیل"
                                else -> "${status.currentCount}/${q.targetCount}"
                            }
                            val badgeColor = when {
                                status.canClaim -> OilGold
                                status.claimed -> EmeraldGlow
                                else -> TextSecondary
                            }
                            GamePaintedTabPlate(
                                selected = isSelected,
                                onClick = { selectedQuestId = q.id },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                                    .testTag("hoho_quest_row_${q.id}"),
                            ) {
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
                                        ItemArtIcon(
                                            itemId = q.iconItemId,
                                            contentDescription = q.titleFa,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Text(
                                            text = q.titleFa,
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                                            fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Bold,
                                            color = when {
                                                status.claimed -> EmeraldGlow
                                                isSelected -> CyanEnergy
                                                else -> IvoryCream
                                            },
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = badgeText,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp),
                                        fontWeight = FontWeight.Bold,
                                        color = badgeColor,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }

                    // Left Column: Selected Quest Details & Reward Claim
                    Column(
                        modifier = Modifier
                            .weight(0.53f)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.SpaceBetween,
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        selectedStatus?.let { status ->
                            val q = status.quest
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                                    .verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    GameInventorySlotTile(
                                        selected = status.canClaim,
                                        equipped = status.claimed,
                                        modifier = Modifier.size(40.dp),
                                    ) {
                                        ItemArtIcon(
                                            itemId = q.iconItemId,
                                            contentDescription = q.titleFa,
                                            modifier = Modifier.fillMaxSize(0.75f),
                                        )
                                    }
                                    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                        Text(
                                            text = q.titleFa,
                                            style = MaterialTheme.typography.titleSmall.copy(fontSize = 12.sp),
                                            fontWeight = FontWeight.Bold,
                                            color = if (status.claimed) EmeraldGlow else CopperBright,
                                            maxLines = 1,
                                        )
                                        Text(
                                            text = "پاداش: +${q.coinReward} سکه • +${q.xpReward} XP",
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                                            fontWeight = FontWeight.Bold,
                                            color = OilGold,
                                            maxLines = 1,
                                        )
                                    }
                                }

                                Text(
                                    text = q.descriptionFa,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontSize = 10.sp,
                                        lineHeight = 15.5.sp,
                                    ),
                                    color = IvoryCream.copy(alpha = 0.92f),
                                )

                                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text(
                                            text = "پیشرفت مأموریت",
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp),
                                            color = TextSecondary,
                                        )
                                        Text(
                                            text = "${status.currentCount} از ${q.targetCount}",
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp),
                                            fontWeight = FontWeight.Bold,
                                            color = if (status.completed) EmeraldGlow else CyanEnergy,
                                        )
                                    }
                                    GamePaintedTrackBar(
                                        fraction = status.currentCount.toFloat() / q.targetCount.coerceAtLeast(1L).toFloat(),
                                        fillColor = if (status.completed) EmeraldGlow else CyanEnergy,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(6.dp),
                                    )
                                }
                            }

                            if (status.canClaim) {
                                GameTexturedButton(
                                    onClick = { onClaimQuest(q.id) },
                                    style = TexturedButtonStyle.EMERALD,
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("claim_quest_${q.id}"),
                                ) {
                                    Text(
                                        text = "دریافت پاداش",
                                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 10.5.sp),
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                    )
                                }
                            } else {
                                GamePaintedTabPlate(
                                    selected = status.claimed,
                                    onClick = {},
                                    modifier = Modifier
                                        .width(156.dp)
                                        .height(34.dp),
                                ) {
                                    Text(
                                        text = if (status.claimed) "پاداش دریافت شد" else "در حال انجام (${status.currentCount}/${q.targetCount})",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                                        fontWeight = FontWeight.Bold,
                                        color = if (status.claimed) EmeraldGlow else TextSecondary,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                val lines = StoryCatalog.hohoIntroDialogues
                val safeIndex = dialogueIndex.coerceIn(0, lines.lastIndex)
                val isLast = safeIndex >= lines.lastIndex

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier.size(82.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.ui_medallion_frame),
                                contentDescription = null,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxSize(),
                            )
                            Image(
                                painter = painterResource(id = R.drawable.hoho_portrait),
                                contentDescription = "هوهو",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize(0.62f)
                                    .clip(CircleShape)
                                    .border(1.2.dp, BorderCopper.copy(alpha = 0.85f), CircleShape),
                            )
                        }

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
                        ) {
                            Text(
                                text = "هوهو می‌گوید:",
                                style = MaterialTheme.typography.labelLarge,
                                color = CyanEnergy,
                            )
                            Text(
                                text = lines[safeIndex],
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontSize = 11.5.sp,
                                    lineHeight = 18.sp,
                                ),
                                color = IvoryCream,
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "بخش ${safeIndex + 1} از ${lines.size}",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextSecondary,
                        )
                        GameTexturedButton(
                            onClick = {
                                if (isLast) {
                                    activeTab = HohoSanctuaryTab.QUESTS
                                } else {
                                    onNextDialogue()
                                }
                            },
                            style = TexturedButtonStyle.EMERALD,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("hoho_dialogue_next"),
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.ui_icon_play),
                                contentDescription = null,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.size(14.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (isLast) "دیدن مأموریت‌ها" else "ادامه",
                                style = MaterialTheme.typography.labelLarge.copy(fontSize = 10.5.sp),
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }
    }
}
