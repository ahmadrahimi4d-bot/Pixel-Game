package com.example.game

import com.example.data.GameRepository
import com.example.data.PlayerProfileDoc
import java.util.Calendar
import kotlin.math.ceil

enum class ShopSubTab(val testTagName: String) {
    FEATURED_VIP("shop_tab_featured_vip"),
    HOHO_MARKET("shop_tab_hoho_market"),
    COINS("shop_tab_coins"),
}

enum class ShopOfferKind {
    VIP_PASS,
    BUNDLE,
    BACKPACK_UPGRADE,
    HOHO_SUPPLY,
    COIN_PACK,
}

data class ShopItemGrant(
    val itemId: String,
    val quantity: Long,
    val labelFa: String,
)

data class ShopOfferDef(
    val id: String,
    val subTab: ShopSubTab,
    val kind: ShopOfferKind,
    val titleFa: String,
    val subtitleFa: String,
    val badgeTextFa: String,
    val coinPrice: Long = 0L,
    val coinGrant: Long = 0L,
    val oilGrant: Double = 0.0,
    val energyGrant: Double = 0.0,
    val hpGrant: Double = 0.0,
    val vipDaysGrant: Int = 0,
    val oneTimeOnly: Boolean = false,
    val dailyLimit: Int = 0,
    val itemGrants: List<ShopItemGrant> = emptyList(),
    val vipPerksFa: List<String> = emptyList(),
)

data class ShopOfferStatus(
    val def: ShopOfferDef,
    val effectiveCoinPrice: Long,
    val effectiveSubtitleFa: String,
    val remainingCount: Int?,
    val isPurchasedOrMaxed: Boolean,
    val hasEnoughCoins: Boolean,
    val canPurchase: Boolean,
)

object ShopCatalog {
    const val VIP_PASS_ID = "vip_guardian_30d"
    const val BACKPACK_UPGRADE_OFFER_ID = "shop_backpack_upgrade"
    const val VIP_DURATION_MS = 30L * 24L * 3600L * 1000L

    val featuredVipOffers: List<ShopOfferDef> = listOf(
        ShopOfferDef(
            id = VIP_PASS_ID,
            subTab = ShopSubTab.FEATURED_VIP,
            kind = ShopOfferKind.VIP_PASS,
            titleFa = "نشان محافظ VIP",
            subtitleFa = "مزایای کامل کاوش، ساخت‌وساز سریع و سهمیه روزانه",
            badgeTextFa = "ویژه · ۳۰ روزه",
            coinPrice = 1200L,
            oilGrant = 25.0,
            vipDaysGrant = 30,
            vipPerksFa = listOf(
                "+۵۰ سکه و ۱ مخزن نفت روزانه",
                "+۲۵٪ سرعت ساخت و XP",
                "۱ جایگاه اضافه در کارگاه",
            ),
        ),
        ShopOfferDef(
            id = "bundle_forest_explorer",
            subTab = ShopSubTab.FEATURED_VIP,
            kind = ShopOfferKind.BUNDLE,
            titleFa = "پک کاوشگر جنگل",
            subtitleFa = "تدارکات کامل گشت شبانه و رودخانه",
            badgeTextFa = "پرفروش · ۲۰٪ تخفیف",
            coinPrice = 180L,
            oilGrant = 30.0,
            itemGrants = listOf(
                ShopItemGrant("rope_trap", 2L, "تله"),
                ShopItemGrant("meat_raw", 3L, "جیره"),
                ShopItemGrant("fat", 2L, "نفت/پیه"),
            ),
        ),
        ShopOfferDef(
            id = "bundle_workshop_repair",
            subTab = ShopSubTab.FEATURED_VIP,
            kind = ShopOfferKind.BUNDLE,
            titleFa = "پک مرمت کارگاه",
            subtitleFa = "مصالح فوری برای راه‌اندازی میزها",
            badgeTextFa = "محدود ۱ / ۱",
            coinPrice = 240L,
            oneTimeOnly = true,
            itemGrants = listOf(
                ShopItemGrant("wood", 10L, "چوب"),
                ShopItemGrant("stone", 8L, "سنگ"),
                ShopItemGrant("flint", 4L, "آتش‌زنه"),
            ),
        ),
        ShopOfferDef(
            id = BACKPACK_UPGRADE_OFFER_ID,
            subTab = ShopSubTab.FEATURED_VIP,
            kind = ShopOfferKind.BACKPACK_UPGRADE,
            titleFa = "گسترش کوله (+۵)",
            subtitleFa = "افزایش ظرفیت از ۱۰ به ۱۵ خانه",
            badgeTextFa = "ارتقا",
            coinPrice = 20L,
        ),
    )

    val hohoMarketOffers: List<ShopOfferDef> = listOf(
        ShopOfferDef(
            id = "hoho_oil_canister",
            subTab = ShopSubTab.HOHO_MARKET,
            kind = ShopOfferKind.HOHO_SUPPLY,
            titleFa = "مخزن نفت چراغ",
            subtitleFa = "شارژ سریع چراغ کمری (+۳۵٪ نفت و ۱ پیه)",
            badgeTextFa = "سوخت چراغ",
            coinPrice = 45L,
            oilGrant = 35.0,
            dailyLimit = 3,
            itemGrants = listOf(
                ShopItemGrant("fat", 1L, "پیه"),
            ),
        ),
        ShopOfferDef(
            id = "hoho_energy_ration",
            subTab = ShopSubTab.HOHO_MARKET,
            kind = ShopOfferKind.HOHO_SUPPLY,
            titleFa = "جیره انرژی بقا",
            subtitleFa = "بازیابی +۲۵ انرژی و ۲ گوشت تازه",
            badgeTextFa = "تغذیه",
            coinPrice = 35L,
            energyGrant = 25.0,
            hpGrant = 12.0,
            dailyLimit = 5,
            itemGrants = listOf(
                ShopItemGrant("meat_raw", 2L, "جیره"),
            ),
        ),
        ShopOfferDef(
            id = "hoho_flint_pouch",
            subTab = ShopSubTab.HOHO_MARKET,
            kind = ShopOfferKind.HOHO_SUPPLY,
            titleFa = "بسته چخماق تیز",
            subtitleFa = "۴ قطعه چخماق برای ساخت و تعمیر ابزار",
            badgeTextFa = "تعمیر و ساخت",
            coinPrice = 60L,
            dailyLimit = 2,
            itemGrants = listOf(
                ShopItemGrant("flint", 4L, "چخماق"),
            ),
        ),
        ShopOfferDef(
            id = "hoho_rope_bundle",
            subTab = ShopSubTab.HOHO_MARKET,
            kind = ShopOfferKind.HOHO_SUPPLY,
            titleFa = "کلاف ریسمان و الیاف",
            subtitleFa = "۲ ریسمان محکم + ۶ الیاف گیاهی",
            badgeTextFa = "تدارکات",
            coinPrice = 50L,
            dailyLimit = 3,
            itemGrants = listOf(
                ShopItemGrant("rope", 2L, "ریسمان"),
                ShopItemGrant("fiber", 6L, "الیاف"),
            ),
        ),
    )

    val coinOffers: List<ShopOfferDef> = listOf(
        ShopOfferDef(
            id = "coins_explorer_pouch",
            subTab = ShopSubTab.COINS,
            kind = ShopOfferKind.COIN_PACK,
            titleFa = "کیسه کاوشگر",
            subtitleFa = "افزایش سریع موجودی برای خرید تجهیزات روزانه",
            badgeTextFa = "عادی",
            coinGrant = 150L,
        ),
        ShopOfferDef(
            id = "coins_survival_chest",
            subTab = ShopSubTab.COINS,
            kind = ShopOfferKind.COIN_PACK,
            titleFa = "صندوق بقا",
            subtitleFa = "مناسب بسته‌های کاوشگر و مصالح کارگاه",
            badgeTextFa = "+۱۰٪ جایزه",
            coinGrant = 500L,
        ),
        ShopOfferDef(
            id = "coins_architect_vault",
            subTab = ShopSubTab.COINS,
            kind = ShopOfferKind.COIN_PACK,
            titleFa = "خزانه معمار",
            subtitleFa = "سهمیه کامل برای فعال‌سازی نشان VIP ماهانه",
            badgeTextFa = "+۲۰٪ ویژه",
            coinGrant = 1200L,
        ),
    )

    fun offersForTab(tab: ShopSubTab): List<ShopOfferDef> = when (tab) {
        ShopSubTab.FEATURED_VIP -> featuredVipOffers
        ShopSubTab.HOHO_MARKET -> hohoMarketOffers
        ShopSubTab.COINS -> coinOffers
    }

    fun currentDayKey(): String {
        val cal = Calendar.getInstance()
        return "%04d-%02d-%02d".format(
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH),
        )
    }

    fun vipDaysRemaining(profile: PlayerProfileDoc, nowMs: Long = System.currentTimeMillis()): Int {
        val remMs = (profile.vipExpiryMs - nowMs).coerceAtLeast(0L)
        if (remMs <= 0L) return 0
        return ceil(remMs.toDouble() / (24.0 * 3600.0 * 1000.0)).toInt().coerceAtLeast(1)
    }

    fun evaluateStatuses(
        tab: ShopSubTab,
        profile: PlayerProfileDoc,
        nowMs: Long = System.currentTimeMillis(),
        todayKey: String = currentDayKey(),
    ): List<ShopOfferStatus> {
        val dailyCounts = if (profile.shopDailyResetDate == todayKey) {
            profile.shopDailyCounts
        } else {
            emptyMap()
        }

        return offersForTab(tab).map { offer ->
            when (offer.kind) {
                ShopOfferKind.VIP_PASS -> {
                    val active = profile.vipExpiryMs > nowMs
                    val enough = profile.coins >= offer.coinPrice
                    ShopOfferStatus(
                        def = offer,
                        effectiveCoinPrice = offer.coinPrice,
                        effectiveSubtitleFa = offer.subtitleFa,
                        remainingCount = null,
                        isPurchasedOrMaxed = active,
                        hasEnoughCoins = enough,
                        canPurchase = !active && enough,
                    )
                }

                ShopOfferKind.BACKPACK_UPGRADE -> {
                    val upgradeSpec = GameRepository.nextBackpackUpgradeSpec(profile.backpackCapacity)
                    if (upgradeSpec == null) {
                        ShopOfferStatus(
                            def = offer,
                            effectiveCoinPrice = 0L,
                            effectiveSubtitleFa = "ظرفیت کوله به حداکثر (۲۵ خانه) رسیده است",
                            remainingCount = 0,
                            isPurchasedOrMaxed = true,
                            hasEnoughCoins = true,
                            canPurchase = false,
                        )
                    } else {
                        val enough = profile.coins >= upgradeSpec.coinCost
                        ShopOfferStatus(
                            def = offer,
                            effectiveCoinPrice = upgradeSpec.coinCost,
                            effectiveSubtitleFa = "ارتقا از ${toFaDigits(upgradeSpec.fromCapacity)} به ${toFaDigits(upgradeSpec.toCapacity)} خانه",
                            remainingCount = 1,
                            isPurchasedOrMaxed = false,
                            hasEnoughCoins = enough,
                            canPurchase = enough,
                        )
                    }
                }

                ShopOfferKind.BUNDLE -> {
                    val boughtOnce = offer.oneTimeOnly && profile.shopOneTimePurchases.contains(offer.id)
                    val enough = profile.coins >= offer.coinPrice
                    ShopOfferStatus(
                        def = offer,
                        effectiveCoinPrice = offer.coinPrice,
                        effectiveSubtitleFa = offer.subtitleFa,
                        remainingCount = if (offer.oneTimeOnly) (if (boughtOnce) 0 else 1) else null,
                        isPurchasedOrMaxed = boughtOnce,
                        hasEnoughCoins = enough,
                        canPurchase = !boughtOnce && enough,
                    )
                }

                ShopOfferKind.HOHO_SUPPLY -> {
                    val boughtToday = (dailyCounts[offer.id] ?: 0L).toInt().coerceAtLeast(0)
                    val remaining = (offer.dailyLimit - boughtToday).coerceAtLeast(0)
                    val maxed = offer.dailyLimit > 0 && remaining <= 0
                    val enough = profile.coins >= offer.coinPrice
                    ShopOfferStatus(
                        def = offer,
                        effectiveCoinPrice = offer.coinPrice,
                        effectiveSubtitleFa = offer.subtitleFa,
                        remainingCount = remaining,
                        isPurchasedOrMaxed = maxed,
                        hasEnoughCoins = enough,
                        canPurchase = !maxed && enough,
                    )
                }

                ShopOfferKind.COIN_PACK -> {
                    ShopOfferStatus(
                        def = offer,
                        effectiveCoinPrice = 0L,
                        effectiveSubtitleFa = offer.subtitleFa,
                        remainingCount = null,
                        isPurchasedOrMaxed = false,
                        hasEnoughCoins = true,
                        canPurchase = true,
                    )
                }
            }
        }
    }

    private fun toFaDigits(value: Int): String {
        val map = charArrayOf('۰', '۱', '۲', '۳', '۴', '۵', '۶', '۷', '۸', '۹')
        return value.toString().map { ch ->
            if (ch in '0'..'9') map[ch - '0'] else ch
        }.joinToString("")
    }
}
