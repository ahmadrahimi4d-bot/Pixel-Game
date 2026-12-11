package com.example.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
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
import com.example.game.ShopCatalog
import com.example.game.ShopOfferDef
import com.example.game.ShopOfferKind
import com.example.game.ShopOfferStatus
import com.example.ui.components.ChamferedHudSurface
import com.example.ui.components.ChamferedShape
import com.example.ui.components.CharacterBackpackItemGlyph
import com.example.ui.components.HudCleanText
import com.example.ui.components.toPersianDigits
import com.example.ui.theme.AmberCopper
import com.example.ui.theme.HudIvory
import com.example.ui.theme.HudVipGold
import com.example.ui.theme.LocalGameHapticsEnabled
import com.example.ui.theme.VazirmatnFontFamily

private enum class ShopButtonTone {
    GOLD,
    EMERALD,
    SLATE_ACTION,
    ACTIVE_VIP,
    DISABLED,
}

@Composable
internal fun ShopOfferCard(
    status: ShopOfferStatus,
    profile: PlayerProfileDoc,
    scale: Float,
    onPurchaseClick: (ShopOfferDef) -> Unit,
    modifier: Modifier = Modifier,
) {
    when (status.def.kind) {
        ShopOfferKind.VIP_PASS -> ShopVipHeroCard(
            status = status,
            vipDaysRemaining = ShopCatalog.vipDaysRemaining(profile),
            scale = scale,
            onPurchaseClick = { onPurchaseClick(status.def) },
            modifier = modifier,
        )

        ShopOfferKind.COIN_PACK -> ShopCoinPackCard(
            status = status,
            scale = scale,
            onPurchaseClick = { onPurchaseClick(status.def) },
            modifier = modifier,
        )

        ShopOfferKind.BUNDLE,
        ShopOfferKind.HOHO_SUPPLY,
        ShopOfferKind.BACKPACK_UPGRADE -> ShopSupplyOrBundleCard(
            status = status,
            scale = scale,
            onPurchaseClick = { onPurchaseClick(status.def) },
            modifier = modifier,
        )
    }
}

@Composable
private fun ShopVipHeroCard(
    status: ShopOfferStatus,
    vipDaysRemaining: Int,
    scale: Float,
    onPurchaseClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val vipActive = status.isPurchasedOrMaxed
    val (btnLabel, btnPrice, btnTone) = when {
        vipActive -> Triple(
            "فعال · ${toPersianDigits(vipDaysRemaining.coerceAtLeast(1))} روز باقی‌مانده",
            null,
            ShopButtonTone.ACTIVE_VIP,
        )
        !status.hasEnoughCoins -> Triple(
            stringResource(R.string.sh_action_insufficient_coins),
            toPersianDigits(status.effectiveCoinPrice.toInt()),
            ShopButtonTone.DISABLED,
        )
        else -> Triple(
            stringResource(R.string.sh_action_activate),
            toPersianDigits(status.effectiveCoinPrice.toInt()),
            ShopButtonTone.GOLD,
        )
    }

    ChamferedHudSurface(
        chamfer = 8.dp * scale,
        fillBrush = Brush.verticalGradient(
            listOf(Color(0xEE2B200E), Color(0xF218130A), Color(0xF60F0D09)),
        ),
        recessedGutterColor = Color(0xCC06080B),
        outerBorderColor = if (vipActive) Color(0xFF4CD38E) else HudVipGold,
        outerBorderWidth = 1.3.dp,
        innerPlateBorderColor = HudVipGold.copy(alpha = 0.28f),
        cornerTicksColor = HudVipGold.copy(alpha = 0.72f),
        centerRadialHighlight = HudVipGold.copy(alpha = 0.14f),
        modifier = modifier.testTag("shop_card_${status.def.id}"),
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = 12.dp * scale, end = 12.dp * scale, top = 10.dp * scale, bottom = 2.dp * scale),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                ShopBadgePill(
                    text = status.def.badgeTextFa,
                    accentColor = HudVipGold,
                    scale = scale,
                )

                Spacer(modifier = Modifier.height(8.dp * scale))

                ChamferedHudSurface(
                    chamfer = 6.dp * scale,
                    fillBrush = Brush.verticalGradient(listOf(Color(0xFF322610), Color(0xFF1A1409))),
                    recessedGutterColor = null,
                    outerBorderColor = HudVipGold.copy(alpha = 0.78f),
                    outerBorderWidth = 1.dp,
                    modifier = Modifier.size(44.dp * scale),
                ) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_hud_vip),
                            contentDescription = status.def.titleFa,
                            colorFilter = ColorFilter.tint(HudVipGold),
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(25.dp * scale),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(7.dp * scale))

                HudCleanText(
                    text = status.def.titleFa,
                    fontSize = (12.0f * scale).sp,
                    fontWeight = FontWeight.Bold,
                    color = HudVipGold,
                )

                Spacer(modifier = Modifier.height(6.dp * scale))

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp * scale),
                ) {
                    status.def.vipPerksFa.forEach { perk ->
                        Text(
                            text = "• $perk",
                            style = TextStyle(
                                fontFamily = VazirmatnFontFamily,
                                fontWeight = FontWeight.Medium,
                                fontSize = (8.9f * scale).sp,
                                lineHeight = (12.5f * scale).sp,
                                color = HudIvory.copy(alpha = 0.90f),
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                ShopCardActionButton(
                    label = btnLabel,
                    priceText = btnPrice,
                    tone = btnTone,
                    enabled = status.canPurchase,
                    scale = scale,
                    testTagName = "shop_buy_${status.def.id}",
                    onClick = onPurchaseClick,
                )
            }
        }
    }
}

@Composable
private fun ShopSupplyOrBundleCard(
    status: ShopOfferStatus,
    scale: Float,
    onPurchaseClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val offer = status.def
    val isFeaturedBundle = offer.id == "bundle_forest_explorer"
    val accentBorder = when {
        status.isPurchasedOrMaxed -> Color(0xFF34785A)
        isFeaturedBundle -> AmberCopper.copy(alpha = 0.65f)
        else -> HudIvory.copy(alpha = 0.28f)
    }
    val topGlow = when {
        isFeaturedBundle -> AmberCopper.copy(alpha = 0.14f)
        else -> HudIvory.copy(alpha = 0.05f)
    }
    val badgeText = when {
        offer.kind == ShopOfferKind.HOHO_SUPPLY && offer.dailyLimit > 0 -> stringResource(
            R.string.sh_daily_cap_fmt,
            toPersianDigits(status.remainingCount ?: 0),
            toPersianDigits(offer.dailyLimit),
        )
        offer.oneTimeOnly -> stringResource(
            R.string.sh_one_time_cap_fmt,
            toPersianDigits(status.remainingCount ?: 0),
        )
        else -> offer.badgeTextFa
    }
    val badgeColor = when {
        status.isPurchasedOrMaxed -> Color(0xFF4CD38E)
        isFeaturedBundle -> AmberCopper
        else -> Color(0xFFA7B8C6)
    }

    val (btnLabel, btnPrice, btnTone) = when {
        offer.kind == ShopOfferKind.BACKPACK_UPGRADE && status.isPurchasedOrMaxed -> Triple(
            stringResource(R.string.sh_action_max_capacity),
            null,
            ShopButtonTone.ACTIVE_VIP,
        )
        offer.kind == ShopOfferKind.HOHO_SUPPLY && status.isPurchasedOrMaxed -> Triple(
            stringResource(R.string.sh_action_cap_reached),
            null,
            ShopButtonTone.DISABLED,
        )
        status.isPurchasedOrMaxed -> Triple(
            stringResource(R.string.sh_action_purchased),
            null,
            ShopButtonTone.ACTIVE_VIP,
        )
        !status.hasEnoughCoins -> Triple(
            stringResource(R.string.sh_action_insufficient_coins),
            toPersianDigits(status.effectiveCoinPrice.toInt()),
            ShopButtonTone.DISABLED,
        )
        else -> Triple(
            stringResource(R.string.sh_action_buy),
            toPersianDigits(status.effectiveCoinPrice.toInt()),
            ShopButtonTone.EMERALD,
        )
    }

    ChamferedHudSurface(
        chamfer = 8.dp * scale,
        fillBrush = Brush.verticalGradient(
            listOf(Color(0xE8141B24), Color(0xF20D1219), Color(0xF6090D12)),
        ),
        recessedGutterColor = Color(0xCC06090D),
        outerBorderColor = accentBorder,
        outerBorderWidth = 1.05.dp,
        innerPlateBorderColor = HudIvory.copy(alpha = 0.10f),
        centerRadialHighlight = topGlow,
        modifier = modifier
            .alpha(if (status.isPurchasedOrMaxed) 0.86f else 1f)
            .testTag("shop_card_${offer.id}"),
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = 11.dp * scale, end = 11.dp * scale, top = 10.dp * scale, bottom = 2.dp * scale),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                ShopBadgePill(
                    text = badgeText,
                    accentColor = badgeColor,
                    scale = scale,
                )

                Spacer(modifier = Modifier.height(10.dp * scale))

                ShopOfferVisualShowcase(offer = offer, scale = scale)

                Spacer(modifier = Modifier.height(10.dp * scale))

                HudCleanText(
                    text = offer.titleFa,
                    fontSize = (11.6f * scale).sp,
                    fontWeight = FontWeight.Bold,
                    color = HudIvory,
                )

                Spacer(modifier = Modifier.height(4.dp * scale))

                Text(
                    text = status.effectiveSubtitleFa,
                    style = TextStyle(
                        fontFamily = VazirmatnFontFamily,
                        fontWeight = FontWeight.Normal,
                        fontSize = (9.0f * scale).sp,
                        lineHeight = (13.5f * scale).sp,
                        color = HudIvory.copy(alpha = 0.74f),
                        textAlign = TextAlign.Center,
                    ),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )

                ShopCardActionButton(
                    label = btnLabel,
                    priceText = btnPrice,
                    tone = btnTone,
                    enabled = status.canPurchase,
                    scale = scale,
                    testTagName = "shop_buy_${offer.id}",
                    onClick = onPurchaseClick,
                )
            }
        }
    }
}

@Composable
private fun ShopCoinPackCard(
    status: ShopOfferStatus,
    scale: Float,
    onPurchaseClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val offer = status.def
    val featured = offer.coinGrant >= 1000L
    val accent = if (featured) HudVipGold else HudIvory.copy(alpha = 0.30f)

    ChamferedHudSurface(
        chamfer = 8.dp * scale,
        fillBrush = Brush.verticalGradient(
            if (featured) listOf(Color(0xEE261D10), Color(0xF2151009), Color(0xF60C0906))
            else listOf(Color(0xE8141B24), Color(0xF20D1219), Color(0xF6090D12)),
        ),
        recessedGutterColor = Color(0xCC06090D),
        outerBorderColor = accent,
        outerBorderWidth = if (featured) 1.25.dp else 1.0.dp,
        innerPlateBorderColor = accent.copy(alpha = 0.22f),
        centerRadialHighlight = if (featured) HudVipGold.copy(alpha = 0.13f) else HudIvory.copy(alpha = 0.05f),
        modifier = modifier.testTag("shop_card_${offer.id}"),
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = 11.dp * scale, end = 11.dp * scale, top = 10.dp * scale, bottom = 2.dp * scale),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                ShopBadgePill(
                    text = offer.badgeTextFa,
                    accentColor = if (featured) HudVipGold else AmberCopper,
                    scale = scale,
                )

                Spacer(modifier = Modifier.height(10.dp * scale))

                Box(
                    modifier = Modifier.size(46.dp * scale),
                    contentAlignment = Alignment.Center,
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ui_cb_slot_unlocked),
                        contentDescription = null,
                        contentScale = ContentScale.FillBounds,
                        modifier = Modifier.fillMaxSize(),
                    )
                    Image(
                        painter = painterResource(id = R.drawable.ic_coin_fg_silver),
                        contentDescription = offer.titleFa,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(28.dp * scale),
                    )
                }

                Spacer(modifier = Modifier.height(8.dp * scale))

                HudCleanText(
                    text = "${toPersianDigits(offer.coinGrant.toInt())} سکه",
                    fontSize = (13.0f * scale).sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (featured) HudVipGold else HudIvory,
                )

                Spacer(modifier = Modifier.height(3.dp * scale))

                HudCleanText(
                    text = offer.titleFa,
                    fontSize = (10.5f * scale).sp,
                    fontWeight = FontWeight.SemiBold,
                    color = HudIvory.copy(alpha = 0.85f),
                )

                Spacer(modifier = Modifier.height(4.dp * scale))

                Text(
                    text = status.effectiveSubtitleFa,
                    style = TextStyle(
                        fontFamily = VazirmatnFontFamily,
                        fontWeight = FontWeight.Normal,
                        fontSize = (8.8f * scale).sp,
                        lineHeight = (13.0f * scale).sp,
                        color = HudIvory.copy(alpha = 0.70f),
                        textAlign = TextAlign.Center,
                    ),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )

                ShopCardActionButton(
                    label = stringResource(R.string.sh_action_receive_coins),
                    priceText = null,
                    tone = if (featured) ShopButtonTone.GOLD else ShopButtonTone.EMERALD,
                    enabled = true,
                    scale = scale,
                    testTagName = "shop_buy_${offer.id}",
                    onClick = onPurchaseClick,
                )
            }
        }
    }
}

@Composable
private fun ShopBadgePill(
    text: String,
    accentColor: Color,
    scale: Float,
) {
    val shape = ChamferedShape(4.dp * scale)
    Box(
        modifier = Modifier
            .clip(shape)
            .background(accentColor.copy(alpha = 0.15f))
            .border(0.75.dp, accentColor.copy(alpha = 0.58f), shape)
            .padding(horizontal = 8.dp * scale, vertical = 2.5.dp * scale),
    ) {
        HudCleanText(
            text = text,
            fontSize = (8.5f * scale).sp,
            fontWeight = FontWeight.SemiBold,
            color = accentColor,
        )
    }
}

@Composable
private fun ShopOfferVisualShowcase(
    offer: ShopOfferDef,
    scale: Float,
) {
    if (offer.kind == ShopOfferKind.BACKPACK_UPGRADE) {
        Box(
            modifier = Modifier.size(44.dp * scale),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                painter = painterResource(id = R.drawable.ui_cb_slot_unlocked),
                contentDescription = null,
                contentScale = ContentScale.FillBounds,
                modifier = Modifier.fillMaxSize(),
            )
            Image(
                painter = painterResource(id = R.drawable.ic_cb_expand),
                contentDescription = offer.titleFa,
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(22.dp * scale),
            )
        }
        return
    }

    if (offer.kind == ShopOfferKind.HOHO_SUPPLY && offer.itemGrants.size == 1) {
        val iconVector = when (offer.id) {
            "hoho_oil_canister" -> Icons.Rounded.LocalFireDepartment
            "hoho_energy_ration" -> Icons.Rounded.Restaurant
            else -> Icons.Rounded.AutoAwesome
        }
        val grant = offer.itemGrants.first()
        Box(
            modifier = Modifier.size(44.dp * scale),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                painter = painterResource(id = R.drawable.ui_cb_slot_unlocked),
                contentDescription = null,
                contentScale = ContentScale.FillBounds,
                modifier = Modifier.fillMaxSize(),
            )
            if (offer.id == "hoho_flint_pouch") {
                CharacterBackpackItemGlyph(
                    itemId = grant.itemId,
                    iconDescription = grant.labelFa,
                    alpha = 0.96f,
                    modifier = Modifier
                        .padding(bottom = 3.dp * scale)
                        .size(22.dp * scale),
                )
            } else {
                Icon(
                    imageVector = iconVector,
                    contentDescription = offer.titleFa,
                    tint = HudIvory,
                    modifier = Modifier
                        .padding(bottom = 3.dp * scale)
                        .size(22.dp * scale),
                )
            }
            Text(
                text = "×${toPersianDigits(grant.quantity.toInt())}",
                style = TextStyle(
                    fontFamily = VazirmatnFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = (7.8f * scale).sp,
                    color = HudIvory,
                ),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 5.dp * scale, bottom = 3.5.dp * scale),
            )
        }
        return
    }

    // Bundle multi-slot preview (2 or 3 item slots side-by-side)
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(5.5.dp * scale),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            offer.itemGrants.take(3).forEach { grant ->
                Box(
                    modifier = Modifier.size(40.dp * scale),
                    contentAlignment = Alignment.Center,
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ui_cb_slot_unlocked),
                        contentDescription = null,
                        contentScale = ContentScale.FillBounds,
                        modifier = Modifier.fillMaxSize(),
                    )
                    CharacterBackpackItemGlyph(
                        itemId = grant.itemId,
                        iconDescription = grant.labelFa,
                        alpha = 0.96f,
                        modifier = Modifier
                            .padding(bottom = 3.dp * scale)
                            .size(20.dp * scale),
                    )
                    Text(
                        text = "×${toPersianDigits(grant.quantity.toInt())}",
                        style = TextStyle(
                            fontFamily = VazirmatnFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = (7.5f * scale).sp,
                            color = HudIvory,
                        ),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = 5.dp * scale, bottom = 3.5.dp * scale),
                    )
                }
            }
        }
    }
}

@Composable
private fun ShopCardActionButton(
    label: String,
    priceText: String?,
    tone: ShopButtonTone,
    enabled: Boolean,
    scale: Float,
    testTagName: String,
    onClick: () -> Unit,
) {
    val hapticsEnabled = LocalGameHapticsEnabled.current
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember(testTagName) { MutableInteractionSource() }

    val fillBrush = when (tone) {
        ShopButtonTone.GOLD -> Brush.verticalGradient(listOf(Color(0xEE9C6B1D), Color(0xF565420D)))
        ShopButtonTone.EMERALD -> Brush.verticalGradient(listOf(Color(0xE8328151), Color(0xF217492B)))
        ShopButtonTone.SLATE_ACTION -> Brush.verticalGradient(listOf(Color(0xEE22303D), Color(0xF5141D26)))
        ShopButtonTone.ACTIVE_VIP -> Brush.verticalGradient(listOf(Color(0xCC182721), Color(0xDC111B17)))
        ShopButtonTone.DISABLED -> Brush.verticalGradient(listOf(Color(0xCC28191D), Color(0xDC1B1114)))
    }
    val borderColor = when (tone) {
        ShopButtonTone.GOLD -> HudVipGold
        ShopButtonTone.EMERALD -> Color(0xFF5FC78B)
        ShopButtonTone.SLATE_ACTION -> Color(0xFF7291AD)
        ShopButtonTone.ACTIVE_VIP -> Color(0xFF34785A)
        ShopButtonTone.DISABLED -> Color(0xFF7D4552)
    }
    val textColor = when (tone) {
        ShopButtonTone.ACTIVE_VIP -> Color(0xFF9DE3BE)
        ShopButtonTone.DISABLED -> Color(0xFFE0B4BE)
        else -> HudIvory
    }

    val shape = ChamferedShape(5.dp * scale)
    // 48.dp outer touch target wrapper with null indication + clipped ripple inside visual chamfered box.
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClickLabel = label,
            ) {
                if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
            .testTag(testTagName),
        contentAlignment = Alignment.Center,
    ) {
        ChamferedHudSurface(
            chamfer = 5.dp * scale,
            fillBrush = fillBrush,
            recessedGutterColor = null,
            outerBorderColor = borderColor,
            outerBorderWidth = 1.dp,
            modifier = Modifier
                .fillMaxWidth()
                .height((29.dp * scale).coerceAtMost(48.dp))
                .clip(shape)
                .then(
                    if (enabled) {
                        Modifier.indication(
                            interactionSource = interactionSource,
                            indication = ripple(color = HudIvory.copy(alpha = 0.35f)),
                        )
                    } else Modifier
                ),
        ) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 6.dp * scale),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (tone == ShopButtonTone.ACTIVE_VIP) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = Color(0xFF4CD38E),
                            modifier = Modifier.size(12.dp * scale),
                        )
                        Spacer(modifier = Modifier.width(4.dp * scale))
                    }
                    HudCleanText(
                        text = label,
                        fontSize = (9.6f * scale).sp,
                        fontWeight = FontWeight.Bold,
                        color = textColor,
                    )
                    if (priceText != null) {
                        Spacer(modifier = Modifier.width(5.dp * scale))
                        HudCleanText(
                            text = "·",
                            fontSize = (9.8f * scale).sp,
                            fontWeight = FontWeight.Bold,
                            color = textColor.copy(alpha = 0.68f),
                        )
                        Spacer(modifier = Modifier.width(5.dp * scale))
                        Image(
                            painter = painterResource(id = R.drawable.ic_coin_fg_silver),
                            contentDescription = null,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(12.dp * scale),
                        )
                        Spacer(modifier = Modifier.width(3.dp * scale))
                        HudCleanText(
                            text = priceText,
                            fontSize = (9.8f * scale).sp,
                            fontWeight = FontWeight.Bold,
                            color = textColor,
                            layoutDirection = LayoutDirection.Ltr,
                        )
                    }
                }
            }
        }
    }
}
