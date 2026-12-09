package com.example.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.derivedStateOf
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.PlayerProfileDoc
import com.example.game.BlueprintRarity
import com.example.game.BlueprintStatSpec
import com.example.game.CraftingRecipeDef
import com.example.game.GameItemCatalog
import com.example.ui.components.ChamferedHudSurface
import com.example.ui.components.ChamferedShape
import com.example.ui.components.CharacterBackpackItemGlyph
import com.example.ui.components.HubCoinCapsule
import com.example.ui.components.HudCleanText
import com.example.ui.components.toPersianDigits
import com.example.ui.theme.HudIvory
import com.example.ui.theme.LocalGameHapticsEnabled
import com.example.ui.theme.VazirmatnFontFamily

private val BlueprintReadyGreenBrush = Brush.verticalGradient(
    0.00f to Color(0xE8328151),
    0.55f to Color(0xEE22603B),
    1.00f to Color(0xF5123821),
)

@DrawableRes
private fun BlueprintRarity.paperDrawableRes(): Int = when (this) {
    BlueprintRarity.COMMON -> R.drawable.ui_bp_paper_common
    BlueprintRarity.RARE -> R.drawable.ui_bp_paper_rare
    BlueprintRarity.EPIC -> R.drawable.ui_bp_paper_epic
    BlueprintRarity.LEGENDARY -> R.drawable.ui_bp_paper_legendary
    BlueprintRarity.MYTHIC -> R.drawable.ui_bp_paper_mythic
}

private fun BlueprintRarity.usesDarkPaperInk(): Boolean = this == BlueprintRarity.COMMON

@Composable
fun CraftBlueprintsPanel(
    profile: PlayerProfileDoc,
    inventoryCounts: Map<String, Long>,
    scale: Float,
    onAddCoinsClick: () -> Unit,
    onCraftClick: (CraftingRecipeDef) -> Unit,
    recipes: List<CraftingRecipeDef> = GameItemCatalog.recipes,
    modifier: Modifier = Modifier,
) {
    var selectedRecipeId by remember(recipes) {
        mutableStateOf(recipes.firstOrNull()?.recipeId)
    }
    val selectedRecipe = recipes.firstOrNull { it.recipeId == selectedRecipeId } ?: recipes.firstOrNull()

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Row(
            modifier = modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp * scale, vertical = 9.dp * scale)
                .testTag("craft_blueprints_panel"),
        ) {
            // LEFT SIDE: Header (Coin Capsule + Title) & 5-column scrollable grid
            Column(
                modifier = Modifier
                    .weight(0.515f)
                    .fillMaxHeight()
                    .padding(end = 10.dp * scale),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(25.dp * scale),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    HubCoinCapsule(
                        coins = profile.coins,
                        scale = scale,
                        onAddCoinsClick = onAddCoinsClick,
                        capsuleTestTag = "craft_coin_capsule",
                        addButtonTestTag = "craft_coin_add_button",
                    )

                    HudCleanText(
                        text = stringResource(R.string.bp_title_craft),
                        fontSize = (13.0f * scale).sp,
                        fontWeight = FontWeight.SemiBold,
                        color = HudIvory,
                        layoutDirection = LayoutDirection.Rtl,
                        modifier = Modifier.testTag("craft_panel_title"),
                    )
                }

                Spacer(modifier = Modifier.height(7.dp * scale))

                val gridState = rememberLazyGridState()
                val gap = 6.dp * scale
                val scrollMetrics by remember(recipes.size) {
                    derivedStateOf {
                        val info = gridState.layoutInfo
                        val totalItems = info.totalItemsCount.coerceAtLeast(1)
                        val totalRows = ((totalItems + 4) / 5).coerceAtLeast(1)
                        val visibleRows = ((info.visibleItemsInfo.size + 4) / 5).coerceAtLeast(1)
                        val firstVisibleRow = gridState.firstVisibleItemIndex / 5
                        val thumbFrac = (visibleRows.toFloat() / totalRows.toFloat()).coerceIn(0.22f, 1f)
                        val maxStartRow = (totalRows - visibleRows).coerceAtLeast(1)
                        val progress = (firstVisibleRow.toFloat() / maxStartRow.toFloat()).coerceIn(0f, 1f)
                        thumbFrac to progress
                    }
                }

                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                ) {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(5),
                        state = gridState,
                        horizontalArrangement = Arrangement.spacedBy(gap),
                        verticalArrangement = Arrangement.spacedBy(gap),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .testTag("blueprint_5col_grid"),
                    ) {
                        items(
                            items = recipes,
                            key = { it.recipeId },
                        ) { recipe ->
                            val unlocked = recipe.isUnlockedFor(
                                playerLevel = profile.level,
                                workshopRepaired = profile.workshopRepaired,
                            )
                            val materialsComplete = recipe.ingredients.all { (itemId, reqQty) ->
                                (inventoryCounts[itemId] ?: 0L) >= reqQty
                            }
                            BlueprintVerticalGridSlot(
                                recipe = recipe,
                                selected = recipe.recipeId == selectedRecipe?.recipeId,
                                unlocked = unlocked,
                                materialsComplete = materialsComplete,
                                scale = scale,
                                onClick = { selectedRecipeId = recipe.recipeId },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(1f / 1.40f),
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(4.dp * scale))

                    // Slim vertical scroll indicator matching Backpack/Proposal styling
                    BoxWithConstraints(
                        modifier = Modifier
                            .width(3.dp * scale)
                            .fillMaxHeight()
                            .padding(vertical = 4.dp * scale)
                            .clip(RoundedCornerShape(2.dp))
                            .background(HudIvory.copy(alpha = 0.08f)),
                    ) {
                        val (thumbFrac, progress) = scrollMetrics
                        val thumbH = (maxHeight * thumbFrac).coerceAtLeast(18.dp * scale)
                        val travel = (maxHeight - thumbH).coerceAtLeast(0.dp)
                        Box(
                            modifier = Modifier
                                .offset(y = travel * progress)
                                .fillMaxWidth()
                                .height(thumbH)
                                .clip(RoundedCornerShape(2.dp))
                                .background(HudIvory.copy(alpha = 0.36f)),
                        )
                    }
                }
            }

            VerticalDiamondDivider(diamondRadius = 2.6.dp * scale)

            // RIGHT SIDE: Unified outer chamfered Box with Blueprint paper, stats, details, horizontal materials & craft/lock bar
            if (selectedRecipe != null) {
                BlueprintDetailsPanelBox(
                    recipe = selectedRecipe,
                    profile = profile,
                    inventoryCounts = inventoryCounts,
                    scale = scale,
                    onCraftClick = { onCraftClick(selectedRecipe) },
                    modifier = Modifier
                        .weight(0.485f)
                        .fillMaxHeight()
                        .padding(start = 10.dp * scale),
                )
            }
        }
    }
}

@Composable
private fun BlueprintVerticalGridSlot(
    recipe: CraftingRecipeDef,
    selected: Boolean,
    unlocked: Boolean,
    materialsComplete: Boolean,
    scale: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val hapticsEnabled = LocalGameHapticsEnabled.current
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember(recipe.recipeId) { MutableInteractionSource() }

    @DrawableRes val bgRes = when {
        selected -> R.drawable.ui_bp_slot_vertical_selected
        !unlocked -> R.drawable.ui_bp_slot_vertical_locked
        else -> R.drawable.ui_bp_slot_vertical
    }

    val readyToCraft = unlocked && materialsComplete
    val contentAlpha = when {
        !unlocked -> 0.34f
        readyToCraft -> 1.0f
        else -> 0.80f
    }

    Box(
        modifier = modifier
            .clip(ChamferedShape(6.dp * scale))
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(color = HudIvory.copy(alpha = 0.35f)),
                role = Role.Button,
                onClickLabel = recipe.displayTitleFa(),
            ) {
                if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
            .testTag("blueprint_slot_${recipe.recipeId}"),
    ) {
        Image(
            painter = painterResource(id = bgRes),
            contentDescription = null,
            contentScale = ContentScale.FillBounds,
            modifier = Modifier.fillMaxSize(),
        )

        if (readyToCraft) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(3.0.dp * scale)
                    .clip(ChamferedShape(5.5.dp * scale))
                    .background(BlueprintReadyGreenBrush),
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .alpha(contentAlpha)
                .padding(horizontal = 4.dp * scale, vertical = 6.dp * scale),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Text(
                    text = recipe.displayTitleFa(),
                    style = TextStyle(
                        fontFamily = VazirmatnFontFamily,
                        fontWeight = if (selected || readyToCraft) FontWeight.Bold else FontWeight.Medium,
                        fontSize = (7.4f * scale).sp,
                        lineHeight = (9.2f * scale).sp,
                    ),
                    color = if (readyToCraft) Color(0xFFEAF7EE) else HudIvory,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                CharacterBackpackItemGlyph(
                    itemId = recipe.outputItemId,
                    iconDescription = recipe.displayTitleFa(),
                    alpha = 1f,
                    modifier = Modifier.size(30.dp * scale),
                )
            }
        }
    }
}

@Composable
private fun BlueprintDetailsPanelBox(
    recipe: CraftingRecipeDef,
    profile: PlayerProfileDoc,
    inventoryCounts: Map<String, Long>,
    scale: Float,
    onCraftClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val lockReason = recipe.lockReasonFor(
        playerLevel = profile.level,
        workshopRepaired = profile.workshopRepaired,
    )
    val materialsComplete = recipe.ingredients.all { (reqId, reqQty) ->
        (inventoryCounts[reqId] ?: 0L) >= reqQty
    }

    ChamferedHudSurface(
        chamfer = 9.dp * scale,
        fillBrush = Brush.verticalGradient(listOf(Color(0xEE0B0E13), Color(0xF507090D))),
        recessedGutterColor = null,
        outerBorderColor = HudIvory.copy(alpha = 0.24f),
        outerBorderWidth = 1.0.dp,
        innerPlateBorderColor = HudIvory.copy(alpha = 0.09f),
        innerPlateBorderWidth = 0.65.dp,
        modifier = modifier.testTag("blueprint_details_box"),
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 13.dp * scale, vertical = 9.dp * scale),
        ) {
            val paperRowHeight = minOf(110.dp * scale, (maxHeight * 0.34f).coerceAtLeast(84.dp))
            val outputDef = remember(recipe.outputItemId) { GameItemCatalog.getItem(recipe.outputItemId) }
            val showCritChance = (outputDef?.isWeapon == true || outputDef?.isTool == true) &&
                recipe.critChancePercent > 0

            Column(modifier = Modifier.fillMaxSize()) {
                // 1. Top-Center Item Title
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    HudCleanText(
                        text = recipe.displayTitleFa(),
                        fontSize = (13.8f * scale).sp,
                        fontWeight = FontWeight.Bold,
                        color = HudIvory,
                        layoutDirection = LayoutDirection.Rtl,
                        modifier = Modifier.testTag("blueprint_detail_title"),
                    )
                }

                Spacer(modifier = Modifier.height(6.dp * scale))

                // 2. Left: Aged Physical Blueprint Paper | Right: Stats opposite values
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(paperRowHeight),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    BlueprintPaperSheet(
                        recipe = recipe,
                        scale = scale,
                        modifier = Modifier
                            .width(97.dp * scale)
                            .fillMaxHeight()
                            .testTag("blueprint_paper_card"),
                    )

                    Spacer(modifier = Modifier.width(10.dp * scale))

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.SpaceEvenly,
                    ) {
                        val stats = recipe.stats.ifEmpty {
                            listOf(
                                BlueprintStatSpec("پاداش تجربه", "+${toPersianDigits(recipe.xpReward.toInt())} XP"),
                                BlueprintStatSpec("تعداد ساخت", toPersianDigits(recipe.outputQty.toInt())),
                            )
                        }
                        stats.take(4).forEach { stat ->
                            BlueprintStatRow(
                                labelFa = stat.labelFa,
                                valueText = stat.valueFa,
                                scale = scale,
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(5.dp * scale))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(0.8.dp)
                        .background(HudIvory.copy(alpha = 0.14f)),
                )
                Spacer(modifier = Modifier.height(5.dp * scale))

                // 3. Strictly Persian RTL details inline directly next to their values/stars
                val starsText = buildString {
                    val filled = recipe.blueprintLevel.coerceIn(1, 5)
                    for (i in 1..5) {
                        append(if (i <= filled) '★' else '☆')
                        if (i < 5) append(' ')
                    }
                }

                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(3.5.dp * scale),
                        horizontalAlignment = Alignment.Start,
                    ) {
                        if (showCritChance) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(7.dp * scale),
                                modifier = Modifier.testTag("blueprint_crit_row"),
                            ) {
                                HudCleanText(
                                    text = stringResource(R.string.bp_label_crit_chance),
                                    fontSize = (9.0f * scale).sp,
                                    fontWeight = FontWeight.Medium,
                                    color = HudIvory.copy(alpha = 0.84f),
                                    layoutDirection = LayoutDirection.Rtl,
                                )
                                HudCleanText(
                                    text = "${toPersianDigits(recipe.critChancePercent)}٪",
                                    fontSize = (9.2f * scale).sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFF0C66B),
                                    layoutDirection = LayoutDirection.Rtl,
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp * scale),
                        ) {
                            HudCleanText(
                                text = stringResource(R.string.bp_label_blueprint_level),
                                fontSize = (9.0f * scale).sp,
                                fontWeight = FontWeight.Medium,
                                color = HudIvory.copy(alpha = 0.84f),
                                layoutDirection = LayoutDirection.Rtl,
                            )
                            Text(
                                text = starsText,
                                style = TextStyle(
                                    fontFamily = VazirmatnFontFamily,
                                    fontSize = (10.2f * scale).sp,
                                    letterSpacing = 1.sp,
                                ),
                                color = Color(0xFFF2C654),
                                maxLines = 1,
                            )
                        }

                        HudCleanText(
                            text = recipe.displayWorkbenchFa(),
                            fontSize = (9.0f * scale).sp,
                            fontWeight = FontWeight.Medium,
                            color = Color(0xFF9AC5F4),
                            layoutDirection = LayoutDirection.Rtl,
                        )

                        val descriptionText = outputDef?.descriptionFa.orEmpty()
                        if (descriptionText.isNotBlank()) {
                            Text(
                                text = descriptionText,
                                style = TextStyle(
                                    fontFamily = VazirmatnFontFamily,
                                    fontWeight = FontWeight.Normal,
                                    fontSize = (7.9f * scale).sp,
                                    lineHeight = (10.6f * scale).sp,
                                ),
                                color = HudIvory.copy(alpha = 0.68f),
                                textAlign = TextAlign.Start,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 1.5.dp * scale)
                                    .testTag("blueprint_description_text"),
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(5.5.dp * scale))

                // 4. Required Materials Header + Horizontally Scrollable Square Slots
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.CenterEnd,
                ) {
                    HudCleanText(
                        text = stringResource(R.string.bp_label_materials),
                        fontSize = (9.6f * scale).sp,
                        fontWeight = FontWeight.SemiBold,
                        color = HudIvory,
                        layoutDirection = LayoutDirection.Rtl,
                    )
                }

                Spacer(modifier = Modifier.height(4.dp * scale))

                val ingredientEntries = remember(recipe.recipeId) { recipe.ingredients.entries.toList() }
                val matSlotSize = 46.dp * scale
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(matSlotSize)
                        .testTag("blueprint_materials_row"),
                    horizontalArrangement = Arrangement.spacedBy(5.5.dp * scale),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    items(
                        items = ingredientEntries,
                        key = { it.key },
                    ) { (matId, reqQty) ->
                        val ownedQty = inventoryCounts[matId] ?: 0L
                        MaterialRequirementSquareSlot(
                            itemId = matId,
                            owned = ownedQty,
                            required = reqQty,
                            scale = scale,
                            modifier = Modifier
                                .size(matSlotSize)
                                .testTag("blueprint_material_slot_$matId"),
                        )
                    }
                }

                Spacer(modifier = Modifier.weight(1f))

                // 5. Persistent Lock Bar OR Craft Action Button
                if (lockReason != null) {
                    PersistentBlueprintLockBar(
                        message = lockReason,
                        scale = scale,
                    )
                } else {
                    BlueprintCraftActionButton(
                        readyToCraft = materialsComplete,
                        scale = scale,
                        onClick = onCraftClick,
                    )
                }
            }
        }
    }
}

@Composable
private fun BlueprintPaperSheet(
    recipe: CraftingRecipeDef,
    scale: Float,
    modifier: Modifier = Modifier,
) {
    val textColor = if (recipe.rarity.usesDarkPaperInk()) Color(0xFF2D2113) else Color(0xFFF6F2E9)
    Box(modifier = modifier) {
        Image(
            painter = painterResource(id = recipe.rarity.paperDrawableRes()),
            contentDescription = null,
            contentScale = ContentScale.FillBounds,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp * scale, vertical = 10.dp * scale),
        ) {
            if (recipe.rarity.usesDarkPaperInk()) {
                CharacterBackpackItemGlyph(
                    itemId = recipe.outputItemId,
                    iconDescription = null,
                    alpha = 1f,
                    tintOverride = Color(0x521E150A),
                    modifier = Modifier
                        .align(Alignment.Center)
                        .offset(x = 0.8.dp * scale, y = 1.4.dp * scale)
                        .padding(bottom = 8.dp * scale)
                        .size(46.dp * scale),
                )
            }
            CharacterBackpackItemGlyph(
                itemId = recipe.outputItemId,
                iconDescription = recipe.displayTitleFa(),
                alpha = 0.98f,
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(bottom = 8.dp * scale)
                    .size(46.dp * scale),
            )

            Text(
                text = recipe.rarity.titleFa,
                style = TextStyle(
                    fontFamily = VazirmatnFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = (7.2f * scale).sp,
                ),
                color = textColor.copy(alpha = 0.86f),
                maxLines = 1,
                modifier = Modifier.align(Alignment.BottomCenter),
            )
        }
    }
}

@Composable
private fun BlueprintStatRow(
    labelFa: String,
    valueText: String,
    scale: Float,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 1.5.dp * scale),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            HudCleanText(
                text = valueText,
                fontSize = (9.3f * scale).sp,
                fontWeight = FontWeight.Bold,
                color = HudIvory,
                layoutDirection = LayoutDirection.Rtl,
            )
            HudCleanText(
                text = labelFa,
                fontSize = (9.0f * scale).sp,
                fontWeight = FontWeight.Medium,
                color = HudIvory.copy(alpha = 0.80f),
                layoutDirection = LayoutDirection.Rtl,
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(0.6.dp)
                .background(HudIvory.copy(alpha = 0.08f)),
        )
    }
}

@Composable
private fun MaterialRequirementSquareSlot(
    itemId: String,
    owned: Long,
    required: Long,
    scale: Float,
    modifier: Modifier = Modifier,
) {
    val enough = owned >= required
    Box(modifier = modifier) {
        Image(
            painter = painterResource(id = R.drawable.ui_cb_slot_filled),
            contentDescription = null,
            contentScale = ContentScale.FillBounds,
            modifier = Modifier.fillMaxSize(),
        )
        if (enough) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(2.8.dp * scale)
                    .clip(ChamferedShape(5.2.dp * scale))
                    .background(BlueprintReadyGreenBrush),
            )
        }
        CharacterBackpackItemGlyph(
            itemId = itemId,
            iconDescription = GameItemCatalog.titleOf(itemId),
            alpha = if (enough) 0.98f else 0.72f,
            modifier = Modifier
                .align(Alignment.Center)
                .padding(bottom = 8.dp * scale)
                .size(22.dp * scale),
        )
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 4.8.dp * scale, bottom = 3.0.dp * scale),
        ) {
            HudCleanText(
                text = "${toPersianDigits(owned.toInt())} / ${toPersianDigits(required.toInt())}",
                fontSize = (6.8f * scale).sp,
                fontWeight = FontWeight.Bold,
                color = if (enough) Color(0xFFEAF7EE) else Color(0xFFF09494),
                layoutDirection = LayoutDirection.Ltr,
            )
        }
    }
}

@Composable
private fun PersistentBlueprintLockBar(
    message: String,
    scale: Float,
) {
    ChamferedHudSurface(
        chamfer = 6.dp * scale,
        fillBrush = Brush.verticalGradient(listOf(Color(0xD83A1C1F), Color(0xEA261215))),
        recessedGutterColor = null,
        outerBorderColor = Color(0xFFE07A7A).copy(alpha = 0.78f),
        outerBorderWidth = 1.0.dp,
        modifier = Modifier
            .fillMaxWidth()
            .height(29.dp * scale)
            .testTag("blueprint_locked_bar"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp * scale),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            HudCleanText(
                text = message,
                fontSize = (9.6f * scale).sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFFFFD6D6),
                layoutDirection = LayoutDirection.Rtl,
            )
            Spacer(modifier = Modifier.width(6.dp * scale))
            Image(
                painter = painterResource(id = R.drawable.ui_icon_lock),
                contentDescription = stringResource(R.string.bp_cd_locked),
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(12.dp * scale),
            )
        }
    }
}

@Composable
private fun BlueprintCraftActionButton(
    readyToCraft: Boolean,
    scale: Float,
    onClick: () -> Unit,
) {
    val hapticsEnabled = LocalGameHapticsEnabled.current
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val label = stringResource(R.string.bp_action_craft)

    ChamferedHudSurface(
        chamfer = 6.dp * scale,
        fillBrush = if (readyToCraft) {
            Brush.verticalGradient(listOf(Color(0xFF2E3844), Color(0xFF1F262F)))
        } else {
            Brush.verticalGradient(listOf(Color(0xFF1A2027), Color(0xFF12161B)))
        },
        recessedGutterColor = null,
        outerBorderColor = if (readyToCraft) HudIvory.copy(alpha = 0.78f) else HudIvory.copy(alpha = 0.28f),
        outerBorderWidth = 1.1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .height(29.dp * scale)
            .clip(ChamferedShape(6.dp * scale))
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(color = HudIvory.copy(alpha = 0.35f)),
                role = Role.Button,
                onClickLabel = label,
            ) {
                if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
            .testTag("blueprint_craft_button"),
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            HudCleanText(
                text = label,
                fontSize = (10.5f * scale).sp,
                fontWeight = FontWeight.Bold,
                color = if (readyToCraft) HudIvory else HudIvory.copy(alpha = 0.48f),
                layoutDirection = LayoutDirection.Rtl,
            )
        }
    }
}
