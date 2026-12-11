package com.example.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.PlayerProfileDoc
import com.example.game.ShopCatalog
import com.example.game.ShopOfferDef
import com.example.game.ShopSubTab
import com.example.ui.components.ChamferedHudSurface
import com.example.ui.components.ChamferedShape
import com.example.ui.components.HubCoinCapsule
import com.example.ui.components.HudCleanText
import com.example.ui.components.toPersianDigits
import com.example.ui.theme.AmberCopper
import com.example.ui.theme.HudIvory
import com.example.ui.theme.HudVipGold
import com.example.ui.theme.LocalGameHapticsEnabled
import java.util.Calendar

@Composable
fun ShopPanel(
    profile: PlayerProfileDoc,
    initialSubTab: ShopSubTab,
    scale: Float,
    onPurchaseOffer: (ShopOfferDef) -> Unit,
    modifier: Modifier = Modifier,
) {
    var activeSubTab by remember(initialSubTab) { mutableStateOf(initialSubTab) }
    val rowState = rememberLazyListState()

    LaunchedEffect(activeSubTab) {
        rowState.scrollToItem(0)
    }

    val statuses = remember(activeSubTab, profile) {
        ShopCatalog.evaluateStatuses(tab = activeSubTab, profile = profile)
    }

    val scrollMetrics by remember(statuses.size) {
        derivedStateOf {
            val info = rowState.layoutInfo
            val total = info.totalItemsCount.coerceAtLeast(1)
            val visible = info.visibleItemsInfo.size.coerceAtLeast(1)
            val thumbFrac = (visible.toFloat() / total.toFloat()).coerceIn(0.32f, 1f)
            val maxFirst = (total - visible).coerceAtLeast(1)
            val progress = (rowState.firstVisibleItemIndex.toFloat() / maxFirst.toFloat()).coerceIn(0f, 1f)
            thumbFrac to progress
        }
    }

    val vipActive = profile.isVipActive()
    val vipDays = ShopCatalog.vipDaysRemaining(profile)

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp * scale, vertical = 8.dp * scale)
                .testTag("shop_panel"),
        ) {
            // Top Header Row: Left = Coin Capsule + VIP Pill | Right = فروشگاه Title
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(26.dp * scale),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp * scale),
                ) {
                    HubCoinCapsule(
                        coins = profile.coins,
                        scale = scale,
                        onAddCoinsClick = { activeSubTab = ShopSubTab.COINS },
                        capsuleTestTag = "shop_coin_capsule",
                        addButtonTestTag = "shop_coin_add_button",
                    )

                    ShopVipHeaderPill(
                        vipActive = vipActive,
                        vipDays = vipDays,
                        scale = scale,
                        onClick = { activeSubTab = ShopSubTab.FEATURED_VIP },
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp * scale),
                ) {
                    if (activeSubTab == ShopSubTab.HOHO_MARKET) {
                        HudCleanText(
                            text = stringResource(R.string.sh_daily_restock_fmt, computeShopRestockCountdownFa()),
                            fontSize = (9.0f * scale).sp,
                            fontWeight = FontWeight.SemiBold,
                            color = AmberCopper,
                            modifier = Modifier.testTag("shop_hoho_restock_badge"),
                        )
                    }
                    HudCleanText(
                        text = stringResource(R.string.sh_title),
                        fontSize = (13.0f * scale).sp,
                        fontWeight = FontWeight.Bold,
                        color = HudIvory,
                        layoutDirection = LayoutDirection.Rtl,
                        modifier = Modifier.testTag("shop_panel_title"),
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp * scale))

            // 3 Chamfered Sub-Tabs Row (RTL order: Right = ویژه و VIP, Middle = بازارچه هوهو, Left = سکه و بسته‌ها)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp * scale),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ShopSubTabButton(
                    title = stringResource(R.string.sh_tab_coins),
                    iconRes = R.drawable.ic_coin_fg_silver,
                    isActive = activeSubTab == ShopSubTab.COINS,
                    isGold = false,
                    scale = scale,
                    testTagName = ShopSubTab.COINS.testTagName,
                    onClick = { activeSubTab = ShopSubTab.COINS },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                )
                ShopSubTabButton(
                    title = stringResource(R.string.sh_tab_hoho_market),
                    iconRes = R.drawable.ic_hud_shop,
                    isActive = activeSubTab == ShopSubTab.HOHO_MARKET,
                    isGold = false,
                    scale = scale,
                    testTagName = ShopSubTab.HOHO_MARKET.testTagName,
                    onClick = { activeSubTab = ShopSubTab.HOHO_MARKET },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                )
                ShopSubTabButton(
                    title = stringResource(R.string.sh_tab_featured_vip),
                    iconRes = R.drawable.ic_hud_vip,
                    isActive = activeSubTab == ShopSubTab.FEATURED_VIP,
                    isGold = true,
                    scale = scale,
                    testTagName = ShopSubTab.FEATURED_VIP.testTagName,
                    onClick = { activeSubTab = ShopSubTab.FEATURED_VIP },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                )
            }

            Spacer(modifier = Modifier.height(4.dp * scale))

            // Model A Horizontal Chamfered Cards Row (RTL layout so featured card sits rightmost)
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                val gap = 9.dp * scale
                val equalThreeWidth = (maxWidth - gap * (statuses.size - 1).coerceAtLeast(1)) / statuses.size.coerceAtLeast(1)
                val vipCardWidth = ((maxWidth - 18.dp * scale) * 0.29f).coerceIn(160.dp * scale, 215.dp * scale)
                val standardCardWidth = ((maxWidth - 18.dp * scale) * 0.275f).coerceIn(150.dp * scale, 200.dp * scale)

                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    LazyRow(
                        state = rowState,
                        horizontalArrangement = Arrangement.spacedBy(gap),
                        contentPadding = PaddingValues(horizontal = 1.dp),
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("shop_cards_row"),
                    ) {
                        items(
                            items = statuses,
                            key = { it.def.id },
                        ) { offerStatus ->
                            val cardWidth = when {
                                statuses.size <= 3 -> equalThreeWidth
                                offerStatus.def.kind.name == "VIP_PASS" -> vipCardWidth
                                else -> standardCardWidth
                            }
                            ShopOfferCard(
                                status = offerStatus,
                                profile = profile,
                                scale = scale,
                                onPurchaseClick = onPurchaseOffer,
                                modifier = Modifier
                                    .width(cardWidth)
                                    .fillMaxHeight(),
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp * scale))

            // Slim Horizontal Scroll Indicator (tracks RTL right-to-left progress)
            ShopHorizontalScrollbar(
                thumbFraction = scrollMetrics.first,
                progressFromRight = scrollMetrics.second,
                scale = scale,
            )
        }
    }
}

@Composable
private fun ShopVipHeaderPill(
    vipActive: Boolean,
    vipDays: Int,
    scale: Float,
    onClick: () -> Unit,
) {
    val accent = if (vipActive) Color(0xFF4CD38E) else HudVipGold
    val label = if (vipActive) {
        stringResource(R.string.sh_vip_active_fmt, toPersianDigits(vipDays.coerceAtLeast(1)))
    } else {
        stringResource(R.string.sh_vip_inactive)
    }

    val hapticsEnabled = LocalGameHapticsEnabled.current
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val shape = ChamferedShape(5.dp * scale)

    ChamferedHudSurface(
        chamfer = 5.dp * scale,
        fillBrush = Brush.horizontalGradient(
            if (vipActive) listOf(Color(0xE8132B20), Color(0xEE0C1D15))
            else listOf(Color(0xE82A2110), Color(0xEE18130B)),
        ),
        recessedGutterColor = null,
        outerBorderColor = accent.copy(alpha = 0.72f),
        outerBorderWidth = 0.9.dp,
        modifier = Modifier
            .height(22.dp * scale)
            .clip(shape)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(color = accent.copy(alpha = 0.30f)),
                role = Role.Button,
                onClickLabel = label,
            ) {
                if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
            .testTag("shop_vip_status_pill"),
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Row(
                modifier = Modifier
                    .fillMaxHeight()
                    .padding(horizontal = 8.dp * scale),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp * scale),
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_hud_vip),
                    contentDescription = null,
                    colorFilter = ColorFilter.tint(accent),
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(12.dp * scale),
                )
                HudCleanText(
                    text = label,
                    fontSize = (8.8f * scale).sp,
                    fontWeight = FontWeight.SemiBold,
                    color = accent,
                )
            }
        }
    }
}

@Composable
private fun ShopSubTabButton(
    title: String,
    @DrawableRes iconRes: Int,
    isActive: Boolean,
    isGold: Boolean,
    scale: Float,
    testTagName: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val hapticsEnabled = LocalGameHapticsEnabled.current
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember(testTagName) { MutableInteractionSource() }

    val fillBrush = when {
        isActive && isGold -> Brush.verticalGradient(
            listOf(Color(0xEB8D5E1E), Color(0xF05E3C11), Color(0xF53B2409)),
        )
        isActive -> Brush.verticalGradient(
            listOf(Color(0xE89B5D27), Color(0xEE6F3F16), Color(0xF54C2A0D)),
        )
        else -> Brush.verticalGradient(
            listOf(Color(0xCC131922), Color(0xDD0C1016)),
        )
    }
    val outerBorder = when {
        isActive && isGold -> HudVipGold
        isActive -> Color(0xFFE5AF63)
        else -> HudIvory.copy(alpha = 0.24f)
    }

    // 48.dp touch target wrapper with null indication; clipped ripple lives inside visual chamfered tab
    Box(
        modifier = modifier
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Tab,
                onClickLabel = title,
            ) {
                if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
            .testTag(testTagName),
        contentAlignment = Alignment.Center,
    ) {
        ChamferedHudSurface(
            chamfer = 6.dp * scale,
            fillBrush = fillBrush,
            recessedGutterColor = Color(0xCC06090D),
            outerBorderColor = outerBorder,
            outerBorderWidth = if (isActive) 1.15.dp else 0.9.dp,
            innerPlateBorderColor = if (isActive) HudIvory.copy(alpha = 0.22f) else HudIvory.copy(alpha = 0.08f),
            modifier = Modifier
                .fillMaxWidth()
                .height((36.dp * scale).coerceAtMost(48.dp))
                .clip(ChamferedShape(6.dp * scale))
                .indication(
                    interactionSource = interactionSource,
                    indication = ripple(color = HudIvory.copy(alpha = 0.30f)),
                ),
        ) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Image(
                        painter = painterResource(id = iconRes),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        colorFilter = if (isActive && isGold) ColorFilter.tint(HudVipGold) else null,
                        modifier = Modifier
                            .size(15.dp * scale)
                            .alpha(if (isActive) 1f else 0.62f),
                    )
                    Spacer(modifier = Modifier.width(6.dp * scale))
                    HudCleanText(
                        text = title,
                        fontSize = (11.2f * scale).sp,
                        fontWeight = if (isActive) FontWeight.Bold else FontWeight.SemiBold,
                        color = if (isActive) HudIvory else HudIvory.copy(alpha = 0.68f),
                    )
                }
            }
        }
    }
}

@Composable
private fun ShopHorizontalScrollbar(
    thumbFraction: Float,
    progressFromRight: Float,
    scale: Float,
) {
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(3.dp * scale)
            .testTag("shop_horizontal_scrollbar"),
    ) {
        val radius = CornerRadius(size.height / 2f, size.height / 2f)
        drawRoundRect(
            color = HudIvory.copy(alpha = 0.12f),
            cornerRadius = radius,
        )
        val thumbW = (size.width * thumbFraction).coerceAtLeast(36.dp.toPx())
        // Rightmost start in RTL -> slides left as user scrolls toward later items
        val thumbLeft = (size.width - thumbW) * (1f - progressFromRight.coerceIn(0f, 1f))
        drawRoundRect(
            color = HudIvory.copy(alpha = 0.55f),
            topLeft = Offset(thumbLeft, 0f),
            size = Size(thumbW, size.height),
            cornerRadius = radius,
        )
    }
}

private fun computeShopRestockCountdownFa(): String {
    val now = Calendar.getInstance()
    val elapsedSecs = now.get(Calendar.HOUR_OF_DAY) * 3600 +
        now.get(Calendar.MINUTE) * 60 +
        now.get(Calendar.SECOND)
    val remaining = (24 * 3600 - elapsedSecs).coerceAtLeast(1)
    val h = remaining / 3600
    val m = (remaining % 3600) / 60
    val s = remaining % 60
    val raw = "%02d:%02d:%02d".format(h, m, s)
    return buildString(raw.length) {
        for (ch in raw) {
            append(if (ch in '0'..'9') ('۰' + (ch - '0')) else ch)
        }
    }
}
