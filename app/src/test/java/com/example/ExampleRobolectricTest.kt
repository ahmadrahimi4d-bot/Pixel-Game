package com.example

import android.content.Context
import android.os.Looper
import androidx.compose.runtime.getValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performSemanticsAction
import androidx.test.core.app.ApplicationProvider
import com.example.data.GameRepository
import com.example.data.PlayerProfileDoc
import com.example.ui.CharacterBackpackHubScreen
import com.example.ui.CharacterHubTab
import com.example.ui.GameHudScreen
import com.example.ui.MainMenuScreen
import com.example.ui.PrologueScreen
import com.example.ui.StudioSplashScreen
import com.example.ui.theme.PixelGameTheme
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.viewmodel.GameUiSettings
import com.example.viewmodel.GameViewModel
import com.example.viewmodel.UiState
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @get:Rule
  val composeRule = createComposeRule()

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("پیکسل", appName)
  }

  @Test
  fun `offline repository initializes and persists prologue state without firebase auth`() = runTest {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val repo = GameRepository(context, cloudSyncEnabled = false)

    val initial = repo.ensureInitialProfile("پیکسل").getOrThrow()
    assertEquals(GameRepository.LOCAL_USER_ID, initial.userId)
    assertEquals(false, initial.prologueSeen)

    repo.updateProfile(mapOf("prologueSeen" to true)).getOrThrow()
    val updated = repo.observeProfile(GameRepository.LOCAL_USER_ID).first()
    assertTrue(updated?.prologueSeen == true)

    repo.saveUiPreferences(hapticsEnabled = false, ambientParticles = false, hudOpacity = 0.75f)
    assertEquals(false, repo.loadHapticsEnabled())
    assertEquals(false, repo.loadAmbientParticles())
    assertEquals(0.75f, repo.loadHudOpacity(), 0.001f)
  }

  @Test
  @Config(sdk = [36], qualifiers = "w800dp-h380dp-xhdpi")
  fun `craft blueprints panel crafts unlocked items, shows persistent lock bar, and routes to shop`() = runTest {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val repo = GameRepository(context, cloudSyncEnabled = false)
    repo.ensureInitialProfile("پیکسل").getOrThrow()
    repo.awardGatherAndXp(
      itemDeltas = mapOf("branch" to 4L, "flint" to 4L, "rope" to 2L),
      xpGain = 0L,
    ).getOrThrow()

    val profile = PlayerProfileDoc(
      id = GameRepository.LOCAL_USER_ID,
      userId = GameRepository.LOCAL_USER_ID,
      displayName = "پیکسل",
      level = 5L,
      coins = 240L,
      workshopRepaired = false,
    )
    val vm = GameViewModel(GameRepository.LOCAL_USER_ID, "پیکسل", repo)

    composeRule.setContent {
      PixelGameTheme {
        CharacterBackpackHubScreen(
          profile = profile,
          initialTab = CharacterHubTab.CRAFT,
          viewModel = vm,
          onClose = {},
        )
      }
    }
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("craft_blueprints_panel").assertIsDisplayed()
    composeRule.onNodeWithTag("craft_panel_title").assertIsDisplayed()
    composeRule.onNodeWithTag("blueprint_detail_title").assertIsDisplayed()
    composeRule.onNodeWithTag("blueprint_crit_row").assertIsDisplayed()
    composeRule.onNodeWithTag("blueprint_description_text").assertIsDisplayed()
    composeRule.onNodeWithTag("blueprint_craft_button").assertIsDisplayed()

    composeRule.onNodeWithTag("blueprint_craft_button").performClick()
    composeRule.waitForIdle()
    Shadows.shadowOf(Looper.getMainLooper()).idle()
    val invAfterCraft = repo.observeInventory(GameRepository.LOCAL_USER_ID).first()
    assertTrue(invAfterCraft.any { it.itemId == "stone_axe" && it.quantity >= 1L })

    composeRule.onNodeWithTag("blueprint_slot_craft_rope_fiber").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("blueprint_crit_row").assertDoesNotExist()
    composeRule.onNodeWithTag("blueprint_description_text").assertIsDisplayed()

    composeRule.onNodeWithTag("blueprint_slot_craft_stone_spear").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("blueprint_locked_bar").assertIsDisplayed()
    composeRule.onNodeWithText("تعمیر کارگاه باستانی مورد نیاز است").assertIsDisplayed()

    composeRule.onNodeWithTag("craft_coin_add_button").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("shop_panel").assertIsDisplayed()
    composeRule.onNodeWithTag("shop_card_coins_explorer_pouch").assertIsDisplayed()
  }

  @Test
  @Config(sdk = [36], qualifiers = "w800dp-h380dp-xhdpi")
  fun `workshop panel hides coin bar, aligns 55 percent square slots at top, allows silent build click, and shows level lock`() = runTest {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val repo = GameRepository(context, cloudSyncEnabled = false)
    repo.ensureInitialProfile("پیکسل").getOrThrow()

    val profile = PlayerProfileDoc(
      id = GameRepository.LOCAL_USER_ID,
      userId = GameRepository.LOCAL_USER_ID,
      displayName = "پیکسل",
      level = 5L,
      coins = 240L,
      workshopRepaired = false,
    )
    val vm = GameViewModel(GameRepository.LOCAL_USER_ID, "پیکسل", repo)

    composeRule.setContent {
      PixelGameTheme {
        CharacterBackpackHubScreen(
          profile = profile,
          initialTab = CharacterHubTab.WORKSHOP,
          viewModel = vm,
          onClose = {},
        )
      }
    }
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("workbenches_list_panel").assertIsDisplayed()
    composeRule.onNodeWithTag("workshop_panel_title").assertIsDisplayed()
    composeRule.onNodeWithText("فهرست کارگاه‌ها").assertIsDisplayed()
    composeRule.onNodeWithTag("backpack_coin_capsule").assertDoesNotExist()
    composeRule.onNodeWithTag("craft_coin_capsule").assertDoesNotExist()

    // Built station shows level badge & 5 slots (Slot 1 vertical, Slots 2..5 ~55% squares aligned to Top)
    composeRule.onNodeWithTag("workbench_level_badge_workshop_main").assertIsDisplayed()
    val slot0Bounds = composeRule.onNodeWithTag("workbench_slot_0_workshop_main").fetchSemanticsNode().boundsInRoot
    val slot1Bounds = composeRule.onNodeWithTag("workbench_slot_1_workshop_main").fetchSemanticsNode().boundsInRoot
    val ratio = slot1Bounds.height / slot0Bounds.height
    assertTrue("Expected square slot ratio ~0.55 but was $ratio", ratio in 0.50f..0.60f)
    assertTrue("Expected top alignment: slot1.top=${slot1Bounds.top} vs slot0.top=${slot0Bounds.top}", kotlin.math.abs(slot1Bounds.top - slot0Bounds.top) <= 3f)

    // Unbuilt unlocked station has Build button ("ساخت") which triggers silently with no feedback pill
    composeRule.onNodeWithTag("workbench_not_built_charcoal_kiln").assertIsDisplayed()
    composeRule.onNodeWithTag("workbench_build_button_charcoal_kiln").assertIsDisplayed()
    composeRule.onNodeWithTag("workbench_build_button_charcoal_kiln").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("hub_feedback_pill").assertDoesNotExist()

    // Scroll to locked stations and verify Persian level requirement bars
    composeRule.onNodeWithTag("workbenches_grid").performScrollToIndex(6)
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("workbench_locked_bar_smelter_kiln").assertIsDisplayed()
    composeRule.onNodeWithText("سطح ۶ نیاز است").assertIsDisplayed()

    composeRule.onNodeWithTag("workbenches_grid").performScrollToIndex(11)
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("workbench_locked_bar_electronics_desk").assertIsDisplayed()
    composeRule.onNodeWithText("سطح ۱۴ نیاز است").assertIsDisplayed()
  }

  @Test
  @Config(sdk = [36], qualifiers = "w800dp-h380dp-xhdpi")
  fun `missions panel switches story and daily tabs, persists tracking toggle, and claims rewards`() = runTest {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val repo = GameRepository(context, cloudSyncEnabled = false)
    repo.ensureInitialProfile("پیکسل").getOrThrow()
    val vm = GameViewModel(GameRepository.LOCAL_USER_ID, "پیکسل", repo)

    composeRule.setContent {
      PixelGameTheme {
        val state by vm.uiState.collectAsStateWithLifecycle()
        val profile = (state as? UiState.Success)?.data
          ?: PlayerProfileDoc(
            id = GameRepository.LOCAL_USER_ID,
            userId = GameRepository.LOCAL_USER_ID,
            displayName = "پیکسل",
            level = 5L,
            coins = 240L,
          )
        CharacterBackpackHubScreen(
          profile = profile,
          initialTab = CharacterHubTab.MISSIONS,
          viewModel = vm,
          onClose = {},
        )
      }
    }
    composeRule.waitForIdle()
    Shadows.shadowOf(Looper.getMainLooper()).idle()

    // Story tab active by default with 3 active story quests & tracked eye icon
    composeRule.onNodeWithTag("missions_panel").assertIsDisplayed()
    composeRule.onNodeWithTag("mission_tab_story").assertIsDisplayed()
    composeRule.onNodeWithTag("mission_tab_daily").assertIsDisplayed()
    composeRule.onNodeWithText("داستانی (۳)").assertIsDisplayed()
    composeRule.onNodeWithTag("mission_eye_story_pulse_track", useUnmergedTree = true).assertIsDisplayed()
    composeRule.onNodeWithTag("mission_details_title").assertIsDisplayed()
    composeRule.onNodeWithText("توقف ردیابی").assertIsDisplayed()

    // Toggle tracking off -> eye disappears & button turns into "ردیابی مأموریت"
    composeRule.onNodeWithTag("mission_action_button").performClick()
    composeRule.waitForIdle()
    Shadows.shadowOf(Looper.getMainLooper()).idle()
    composeRule.onNodeWithTag("mission_eye_story_pulse_track", useUnmergedTree = true).assertDoesNotExist()
    composeRule.onNodeWithText("ردیابی مأموریت").assertIsDisplayed()

    // Select another quest and track it
    composeRule.onNodeWithTag("mission_row_story_river_bridge").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("mission_details_title").assertTextEquals("عبور از رودخانه و پل کهن")
    composeRule.onNodeWithTag("mission_action_button").performClick()
    composeRule.waitForIdle()
    Shadows.shadowOf(Looper.getMainLooper()).idle()
    composeRule.onNodeWithTag("mission_eye_story_river_bridge", useUnmergedTree = true).assertIsDisplayed()

    // Switch to Daily tab -> shows reset timer & completed claimable quest ("دریافت جایزه")
    composeRule.onNodeWithTag("mission_tab_daily").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("mission_daily_reset_badge").assertIsDisplayed()
    composeRule.onNodeWithText("دریافت جایزه").assertIsDisplayed()

    val coinsBefore = repo.observeProfile(GameRepository.LOCAL_USER_ID).first()?.coins ?: 240L
    composeRule.onNodeWithTag("mission_action_button").performClick()
    composeRule.waitForIdle()
    Shadows.shadowOf(Looper.getMainLooper()).idle()
    val profileAfterClaim = repo.observeProfile(GameRepository.LOCAL_USER_ID).first()
    assertTrue((profileAfterClaim?.coins ?: 0L) >= coinsBefore + 80L)
    assertTrue(profileAfterClaim?.claimedQuests?.contains("quest_boar_coyote") == true)
  }

  @Test
  @Config(sdk = [36], qualifiers = "w800dp-h380dp-xhdpi")
  fun `shop panel routes from vip badge, switches tabs, activates vip, buys one-time bundle, and enforces hoho daily cap`() = runTest {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val repo = GameRepository(context, cloudSyncEnabled = false)
    repo.ensureInitialProfile("پیکسل").getOrThrow()
    val vm = GameViewModel(GameRepository.LOCAL_USER_ID, "پیکسل", repo)

    composeRule.setContent {
      PixelGameTheme {
        val state by vm.uiState.collectAsStateWithLifecycle()
        val profile = (state as? UiState.Success)?.data
          ?: PlayerProfileDoc(
            id = GameRepository.LOCAL_USER_ID,
            userId = GameRepository.LOCAL_USER_ID,
            displayName = "پیکسل",
            level = 5L,
            coins = 240L,
          )
        GameHudScreen(
          profile = profile,
          settings = GameUiSettings(),
          viewModel = vm,
        )
      }
    }
    composeRule.waitForIdle()
    Shadows.shadowOf(Looper.getMainLooper()).idle()

    // Tap VIP badge on HUD -> routes directly to ShopPanel Featured & VIP tab
    composeRule.onNodeWithTag("hud_vip_badge").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("shop_panel").assertIsDisplayed()
    composeRule.onNodeWithTag("shop_card_vip_guardian_30d").assertIsDisplayed()

    // Tap '+' on Coin Capsule -> switches directly to Coins sub-tab & claim +1200 coins
    val coinsStart = repo.observeProfile(GameRepository.LOCAL_USER_ID).first()?.coins ?: 240L
    composeRule.onNodeWithTag("shop_coin_add_button").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("shop_buy_coins_architect_vault").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("shop_buy_coins_survival_chest").performClick()
    composeRule.waitForIdle()
    Shadows.shadowOf(Looper.getMainLooper()).idle()
    val coinsAfterPack = repo.observeProfile(GameRepository.LOCAL_USER_ID).first()?.coins ?: 0L
    assertEquals(coinsStart + 1700L, coinsAfterPack)

    // Switch back to VIP & Bundles tab -> activate VIP pass + buy one-time Workshop bundle
    composeRule.onNodeWithTag("shop_tab_featured_vip").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("shop_buy_vip_guardian_30d").performClick()
    composeRule.waitForIdle()
    Shadows.shadowOf(Looper.getMainLooper()).idle()
    val afterVip = repo.observeProfile(GameRepository.LOCAL_USER_ID).first()
    assertTrue(afterVip?.isVipActive() == true)
    assertEquals(coinsAfterPack - 1200L, afterVip?.coins)

    composeRule.onNodeWithTag("shop_buy_bundle_workshop_repair").performClick()
    composeRule.waitForIdle()
    Shadows.shadowOf(Looper.getMainLooper()).idle()
    val afterBundle = repo.observeProfile(GameRepository.LOCAL_USER_ID).first()
    assertTrue(afterBundle?.shopOneTimePurchases?.contains("bundle_workshop_repair") == true)
    val invAfterBundle = repo.observeInventory(GameRepository.LOCAL_USER_ID).first()
    assertTrue(invAfterBundle.any { it.itemId == "wood" && it.quantity >= 10L })

    // Switch to Hoho Market -> verify daily restock timer & buy flint pouch up to daily limit (2)
    composeRule.onNodeWithTag("shop_tab_hoho_market").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("shop_hoho_restock_badge").assertIsDisplayed()
    composeRule.onNodeWithTag("shop_buy_hoho_flint_pouch").performClick()
    composeRule.waitForIdle()
    Shadows.shadowOf(Looper.getMainLooper()).idle()
    composeRule.onNodeWithTag("shop_buy_hoho_flint_pouch").performClick()
    composeRule.waitForIdle()
    Shadows.shadowOf(Looper.getMainLooper()).idle()
    composeRule.onNodeWithText("تکمیل سقف روزانه").assertIsDisplayed()
  }

  @Test
  @Config(sdk = [36], qualifiers = "w800dp-h380dp-xhdpi")
  fun `settings panel toggles haptics and particles, resets defaults, and routes to main menu from hud`() = runTest {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val repo = GameRepository(context, cloudSyncEnabled = false)
    repo.ensureInitialProfile("پیکسل").getOrThrow()
    repo.updateProfile(mapOf("prologueSeen" to true)).getOrThrow()
    val vm = GameViewModel(GameRepository.LOCAL_USER_ID, "پیکسل", repo)
    vm.enterGameFromMenu()

    composeRule.setContent {
      PixelGameTheme {
        val state by vm.uiState.collectAsStateWithLifecycle()
        val settings by vm.uiSettings.collectAsStateWithLifecycle()
        val profile = (state as? UiState.Success)?.data
          ?: PlayerProfileDoc(
            id = GameRepository.LOCAL_USER_ID,
            userId = GameRepository.LOCAL_USER_ID,
            displayName = "پیکسل",
            level = 5L,
            coins = 240L,
            prologueSeen = true,
          )
        GameHudScreen(
          profile = profile,
          settings = settings,
          viewModel = vm,
        )
      }
    }
    composeRule.waitForIdle()
    Shadows.shadowOf(Looper.getMainLooper()).idle()

    // Open Settings from HUD gear button
    composeRule.onNodeWithTag("hud_settings_button").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("fullscreen_settings_page").assertIsDisplayed()
    composeRule.onNodeWithTag("settings_hud_opacity_slider").assertIsDisplayed()
    composeRule.onNodeWithTag("settings_hud_opacity_value").assertIsDisplayed()
    composeRule.onNodeWithTag("settings_return_main_menu_button").assertIsDisplayed()

    // Toggle haptics & ambient particles off -> persists to repository
    composeRule.onNodeWithTag("settings_haptics_switch").performClick()
    composeRule.onNodeWithTag("settings_particles_switch").performClick()
    composeRule.waitForIdle()
    assertEquals(false, vm.uiSettings.value.hapticsEnabled)
    assertEquals(false, vm.uiSettings.value.ambientParticles)
    assertEquals(false, repo.loadHapticsEnabled())
    assertEquals(false, repo.loadAmbientParticles())

    // Reset to defaults restores initial settings
    composeRule.onNodeWithTag("settings_reset_defaults_button").performClick()
    composeRule.waitForIdle()
    assertEquals(true, vm.uiSettings.value.hapticsEnabled)
    assertEquals(true, vm.uiSettings.value.ambientParticles)
    assertEquals(0.92f, vm.uiSettings.value.hudOpacity, 0.001f)

    // Return to main menu sets showMainMenu = true
    composeRule.onNodeWithTag("settings_return_main_menu_button").performClick()
    composeRule.waitForIdle()
    assertTrue(vm.showMainMenu.value)
  }

  @Test
  @Config(sdk = [36], qualifiers = "w800dp-h380dp-xhdpi")
  fun `explorer notebook enforces zero-spoiler locked logs, switches tabs, and filters survival guide`() = runTest {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val repo = GameRepository(context, cloudSyncEnabled = false)
    repo.ensureInitialProfile("پیکسل").getOrThrow()
    repo.updateProfile(
      mapOf(
        "prologueSeen" to true,
        "unlockedLogs" to listOf("log_1", "log_2"),
      ),
    ).getOrThrow()
    val vm = GameViewModel(GameRepository.LOCAL_USER_ID, "پیکسل", repo)
    vm.enterGameFromMenu()

    val notebookProfile = PlayerProfileDoc(
      id = GameRepository.LOCAL_USER_ID,
      userId = GameRepository.LOCAL_USER_ID,
      displayName = "پیکسل",
      level = 5L,
      unlockedLogs = listOf("log_1", "log_2"),
      prologueSeen = true,
    )
    val built = com.example.ui.buildExplorerNotebookState(notebookProfile)
    val lockedLog4 = built.entries.first { it.id == "log_4" }
    assertEquals("لوح ۴ • کشف‌نشده", lockedLog4.title)
    assertEquals("رمزنگاری‌شده", lockedLog4.locationFa)
    assertTrue(!lockedLog4.displayBody.contains("غار تاریک"))

    composeRule.setContent {
      PixelGameTheme {
        val state by vm.uiState.collectAsStateWithLifecycle()
        val settings by vm.uiSettings.collectAsStateWithLifecycle()
        val profile = (state as? UiState.Success)?.data ?: notebookProfile
        GameHudScreen(
          profile = profile,
          settings = settings,
          viewModel = vm,
        )
      }
    }
    composeRule.waitForIdle()
    Shadows.shadowOf(Looper.getMainLooper()).idle()

    // Open Explorer Notebook from HUD book button
    composeRule.onNodeWithTag("hud_notebook_button").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("fullscreen_explorer_notebook_page").assertIsDisplayed()
    composeRule.onNodeWithTag("notebook_reader_card").assertIsDisplayed()

    // Navigate to World & Characters tab -> shows encrypted unknown faction & unknown regions
    composeRule.onNodeWithTag("notebook_tab_world").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("notebook_world_tab").assertIsDisplayed()
    composeRule.onNodeWithText("نیروی ناشناخته").assertIsDisplayed()
    composeRule.onNodeWithTag("notebook_replay_prologue_button").assertIsDisplayed()

    // Navigate to Survival Guide tab -> filter Tools & Weapons and select stone_axe
    composeRule.onNodeWithTag("notebook_tab_guide").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("notebook_guide_tab").assertIsDisplayed()
    composeRule.onNodeWithTag("guide_filter_tools").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("guide_item_card_stone_axe").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("guide_selected_detail_bar").assertIsDisplayed()

    // Close notebook returns to HUD
    composeRule.onNodeWithTag("close_menu_codex_button").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("fullscreen_explorer_notebook_page").assertDoesNotExist()
  }

  @Test
  @Config(sdk = [36], qualifiers = "w800dp-h380dp-xhdpi")
  fun `redesigned studio splash screen renders official logo and telemetry progress without skip hint`() {
    composeRule.setContent {
      PixelGameTheme {
        StudioSplashScreen(
          previewProgress = 0.7f,
        )
      }
    }
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("studio_splash_box").assertIsDisplayed()
    composeRule.onNodeWithTag("studio_splash_logo").assertIsDisplayed()
    composeRule.onNodeWithTag("studio_splash_progress").assertIsDisplayed()
    composeRule.onNodeWithTag("studio_splash_skip_hint").assertDoesNotExist()
    composeRule.onNodeWithText("در حال راه‌اندازی هسته‌ی پالس خاموش...").assertIsDisplayed()
    composeRule.onNodeWithText("برای عبور لمس کنید").assertDoesNotExist()
  }

  @Test
  @Config(sdk = [36], qualifiers = "w800dp-h380dp-xhdpi")
  fun `redesigned main menu shows fresh adventure state without caps or chapter spoiler`() {
    val freshProfile = PlayerProfileDoc(
      id = GameRepository.LOCAL_USER_ID,
      userId = GameRepository.LOCAL_USER_ID,
      displayName = "پیکسل",
      level = 1L,
      xp = 0L,
      prologueSeen = false,
      unlockedLogs = emptyList(),
      repairedPortals = listOf("FOREST"),
    )

    composeRule.setContent {
      PixelGameTheme {
        MainMenuScreen(
          profile = freshProfile,
          settings = GameUiSettings(),
          onContinueExploration = {},
          onUpdateSettings = {},
        )
      }
    }
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("menu_studio_logo").assertIsDisplayed()
    composeRule.onNodeWithTag("menu_explorer_card").assertIsDisplayed()
    composeRule.onNodeWithTag("menu_command_panel").assertIsDisplayed()
    composeRule.onNodeWithTag("menu_game_title").assertTextEquals("پیکسل: پالسِ خاموش")
    composeRule.onNodeWithText("آغاز ماجراجویی").assertIsDisplayed()
    composeRule.onNodeWithText("سطح ۱").assertIsDisplayed()
    composeRule.onNodeWithText("۰٪").assertIsDisplayed()
    composeRule.onNodeWithText("۰ لوح کشف‌شده").assertIsDisplayed()
    composeRule.onNodeWithText("اقلیم کشف‌شده: ۱").assertIsDisplayed()
    composeRule.onNodeWithText("ذخیره‌ی محلی فعال").assertIsDisplayed()

    // No chapter spoiler and no hard caps (/ 100 or از ۵ or از ۶)
    composeRule.onNodeWithText("فصل ۱ • جنگل انبوه").assertDoesNotExist()
    composeRule.onNodeWithText("فصل اول • جنگل انبوه").assertDoesNotExist()
    composeRule.onNodeWithText("سطح ۱ / ۱۰۰").assertDoesNotExist()
  }

  @Test
  @Config(sdk = [36], qualifiers = "w800dp-h380dp-xhdpi")
  fun `redesigned main menu shows continuing explorer stats and routes to subpages`() {
    var continueClicked = false
    val veteranProfile = PlayerProfileDoc(
      id = GameRepository.LOCAL_USER_ID,
      userId = GameRepository.LOCAL_USER_ID,
      displayName = "پیکسل",
      level = 5L,
      xp = 120L,
      prologueSeen = true,
      unlockedLogs = listOf("log_1", "log_2"),
      repairedPortals = listOf("FOREST"),
    )

    composeRule.setContent {
      PixelGameTheme {
        MainMenuScreen(
          profile = veteranProfile,
          settings = GameUiSettings(),
          onContinueExploration = { continueClicked = true },
          onUpdateSettings = {},
        )
      }
    }
    composeRule.waitForIdle()

    composeRule.onNodeWithText("ادامه‌ی کاوش").assertIsDisplayed()
    composeRule.onNodeWithText("سطح ۵").assertIsDisplayed()
    composeRule.onNodeWithText("۴۸٪").assertIsDisplayed()
    composeRule.onNodeWithText("۲ لوح کشف‌شده").assertIsDisplayed()
    composeRule.onNodeWithText("اقلیم کشف‌شده: ۱").assertIsDisplayed()

    // Open Explorer Notebook & close
    composeRule.onNodeWithTag("menu_codex_button").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("fullscreen_explorer_notebook_page").assertIsDisplayed()
    composeRule.onNodeWithTag("close_menu_codex_button").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("fullscreen_explorer_notebook_page").assertDoesNotExist()

    // Open Settings & close
    composeRule.onNodeWithTag("menu_settings_button").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("fullscreen_settings_page").assertIsDisplayed()
    composeRule.onNodeWithTag("close_settings_button").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("fullscreen_settings_page").assertDoesNotExist()

    // Trigger Continue Exploration
    composeRule.onNodeWithTag("menu_continue_button").performClick()
    composeRule.waitForIdle()
    assertTrue(continueClicked)
  }

  @Test
  @Config(sdk = [36], qualifiers = "w800dp-h380dp-xhdpi")
  fun `redesigned prologue displays right-to-left 3-act motion comic and routes through acts`() {
    var completedCount = 0

    composeRule.setContent {
      PixelGameTheme {
        PrologueScreen(onComplete = { completedCount++ })
      }
    }
    composeRule.waitForIdle()
    composeRule.mainClock.advanceTimeBy(5100L)
    composeRule.waitForIdle()

    // Act 1 checks: RTL horizontal order (panel 0 right > panel 1 center > panel 2 left) and vertical stagger
    composeRule.onNodeWithTag("prologue_act_badge").assertIsDisplayed()
    composeRule.onNodeWithText("پرده ۱ از ۳ • مدار خاموش").assertIsDisplayed()
    composeRule.onNodeWithTag("prologue_sound_button").assertIsDisplayed()
    composeRule.onNodeWithTag("prologue_skip_button").assertIsDisplayed()
    composeRule.onNodeWithTag("prologue_prev_button").assertDoesNotExist()
    composeRule.onNodeWithText("در سکوتِ بی‌انتهای فضا، مأموریتم فقط نقشه‌برداری از سیاره‌های گمشده بود؛").assertIsDisplayed()

    val p0 = composeRule.onNodeWithTag("prologue_panel_0_0").fetchSemanticsNode().boundsInRoot
    val p1 = composeRule.onNodeWithTag("prologue_panel_0_1").fetchSemanticsNode().boundsInRoot
    val p2 = composeRule.onNodeWithTag("prologue_panel_0_2").fetchSemanticsNode().boundsInRoot
    assertTrue("Expected RTL order p0.left (${p0.left}) > p1.left (${p1.left}) > p2.left (${p2.left})", p0.left > p1.left && p1.left > p2.left)
    assertTrue("Expected cascade stagger p0.top (${p0.top}) < p1.top (${p1.top}) < p2.top (${p2.top})", p0.top < p1.top && p1.top < p2.top)

    // Advance to Act 2 -> Previous button appears and Act 2 panels & caption load
    composeRule.onNodeWithTag("prologue_next_button").performClick()
    composeRule.waitForIdle()
    composeRule.mainClock.advanceTimeBy(5100L)
    composeRule.waitForIdle()
    composeRule.onNodeWithText("پرده ۲ از ۳ • برخورد در جنگل انبوه").assertIsDisplayed()
    composeRule.onNodeWithTag("prologue_prev_button").assertIsDisplayed()
    composeRule.onNodeWithText("و نگاهی که بی‌صدا از میان بوته‌ها می‌ترسید.").assertIsDisplayed()

    // Step back to Act 1 via Previous button
    composeRule.onNodeWithTag("prologue_prev_button").performClick()
    composeRule.waitForIdle()
    composeRule.mainClock.advanceTimeBy(5100L)
    composeRule.waitForIdle()
    composeRule.onNodeWithText("پرده ۱ از ۳ • مدار خاموش").assertIsDisplayed()

    // Advance to Act 2 -> Act 3 -> Complete via Enter Forest CTA
    composeRule.onNodeWithTag("prologue_next_button").performClick()
    composeRule.waitForIdle()
    composeRule.mainClock.advanceTimeBy(5100L)
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("prologue_next_button").performClick()
    composeRule.waitForIdle()
    composeRule.mainClock.advanceTimeBy(5100L)
    composeRule.waitForIdle()
    composeRule.onNodeWithText("پرده ۳ از ۳ • بیداری کنار رازِ باستان").assertIsDisplayed()
    composeRule.onNodeWithText("ورود به جنگل").assertIsDisplayed()
    composeRule.onNodeWithText("مثل قلبِ خاموشِ این سرزمین هنوز نفس می‌کشد.").assertIsDisplayed()

    composeRule.onNodeWithTag("prologue_next_button").performClick()
    composeRule.waitForIdle()
    assertEquals(1, completedCount)

    // Skip button triggers completion directly
    composeRule.onNodeWithTag("prologue_skip_button").performClick()
    composeRule.waitForIdle()
    assertEquals(2, completedCount)
  }

  @Test
  @Config(sdk = [36], qualifiers = "w800dp-h380dp-xhdpi")
  fun `forest day-night cycle maps real hours to readable lighting and terrain glb builds cleanly`() {
    val dawn = com.example.scene3d.RealTimeDayNightCycle.evaluate(6.25f)
    val day = com.example.scene3d.RealTimeDayNightCycle.evaluate(12.5f)
    val dusk = com.example.scene3d.RealTimeDayNightCycle.evaluate(18.25f)
    val night = com.example.scene3d.RealTimeDayNightCycle.evaluate(23.0f)

    assertEquals(com.example.scene3d.DayNightPhase.DAWN, dawn.phase)
    assertEquals(com.example.scene3d.DayNightPhase.DAY, day.phase)
    assertEquals(com.example.scene3d.DayNightPhase.DUSK, dusk.phase)
    assertEquals(com.example.scene3d.DayNightPhase.NIGHT, night.phase)
    assertTrue("Night light must remain readable for gameplay", night.keyLightIntensity >= 25_000f)
    assertTrue("Day light must be brighter than night", day.keyLightIntensity > night.keyLightIntensity)
    assertEquals("۲۳:۰۰", com.example.scene3d.RealTimeDayNightCycle.formatPersianClock(23.0f))

    // Terrain is strictly flat everywhere for flush base building and clean isometric sightlines
    assertEquals(0f, com.example.scene3d.ForestTerrainField.heightAt(0f, 0f), 0.0001f)
    assertEquals(0f, com.example.scene3d.ForestTerrainField.heightAt(18f, -22f), 0.0001f)
    assertEquals(0f, com.example.scene3d.ForestTerrainField.heightAt(-35f, 30f), 0.0001f)

    val glb = com.example.scene3d.ForestTerrainGlbBuilder.buildTerrainGlb(gridResolution = 48, textureSize = 128)
    assertTrue(glb.remaining() > 10_000)
    assertEquals(0x46546C67, glb.getInt(0))
    assertEquals(2, glb.getInt(4))
    assertEquals(glb.remaining(), glb.getInt(8))

    // Verify JSON chunk uses literal "image/png" (never escaped "image\/png") so gltfio StbProvider matches
    val jsonLen = glb.getInt(12)
    val jsonBytes = ByteArray(jsonLen)
    val dup = glb.duplicate()
    dup.position(20)
    dup.get(jsonBytes)
    val jsonText = String(jsonBytes, Charsets.UTF_8)
    assertTrue("GLB JSON must contain literal image/png", jsonText.contains("\"image/png\""))
    assertTrue("GLB JSON must not escape slashes in mimeType", !jsonText.contains("image\\/png"))

    val moteGlb = com.example.scene3d.ForestTerrainGlbBuilder.buildMoteGlb()
    assertTrue(moteGlb.remaining() > 256)
    assertEquals(0x46546C67, moteGlb.getInt(0))
    assertEquals(2, moteGlb.getInt(4))
    assertEquals(moteGlb.remaining(), moteGlb.getInt(8))

    val pbr = com.example.scene3d.ForestTerrainGlbBuilder.generateTerrainPbrMaps(size = 128)
    assertEquals(128, pbr.size)
    assertEquals(128 * 128 * 4, pbr.albedoRgba.size)
    assertEquals(128 * 128 * 4, pbr.normalRgba.size)
    assertEquals(128 * 128 * 4, pbr.metallicRoughnessRgba.size)
    val distinctRed = pbr.albedoRgba.indices.step(4).map { pbr.albedoRgba[it].toInt() and 0xFF }.toSet()
    assertTrue("Terrain albedo map must have rich contrast variation", distinctRed.size >= 25)
    val distinctNormalX = pbr.normalRgba.indices.step(4).map { pbr.normalRgba[it].toInt() and 0xFF }.toSet()
    assertTrue("Terrain normal map must contain varied surface slopes", distinctNormalX.size >= 20)
  }

  @Test
  @Config(sdk = [36], qualifiers = "w800dp-h380dp-xhdpi")
  fun `hud shows real fresh profile stats without hardcoded preview values and settings tests day-night override`() = runTest {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val repo = GameRepository(context, cloudSyncEnabled = false)
    repo.ensureInitialProfile("پیکسل").getOrThrow()
    repo.updateProfile(mapOf("prologueSeen" to true)).getOrThrow()
    val vm = GameViewModel(GameRepository.LOCAL_USER_ID, "پیکسل", repo)
    vm.enterGameFromMenu()

    val freshProfile = PlayerProfileDoc(
      id = GameRepository.LOCAL_USER_ID,
      userId = GameRepository.LOCAL_USER_ID,
      displayName = "پیکسل",
      level = 1L,
      xp = 0L,
      hp = 100.0,
      maxHp = 100.0,
      prologueSeen = true,
    )

    composeRule.setContent {
      PixelGameTheme {
        val settings by vm.uiSettings.collectAsStateWithLifecycle()
        GameHudScreen(
          profile = freshProfile,
          settings = settings,
          viewModel = vm,
        )
      }
    }
    composeRule.waitForIdle()
    Shadows.shadowOf(Looper.getMainLooper()).idle()

    // Real fresh profile: 100 / 100 HP and Level 1 (no fake HP 78 or fake level 5 or fake target "گراز وحشی")
    composeRule.onAllNodesWithText("100 / 100", useUnmergedTree = true).onFirst().assertIsDisplayed()
    composeRule.onAllNodesWithText("۱", useUnmergedTree = true).onFirst().assertIsDisplayed()
    composeRule.onNodeWithText("گراز وحشی").assertDoesNotExist()
    composeRule.onNodeWithText("78 / 100").assertDoesNotExist()

    // Open Settings -> scroll to temporary Day/Night preview slider, adjust, verify persistence, then reset
    composeRule.onNodeWithTag("hud_settings_button").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("settings_temp_time_card").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("settings_temp_time_slider").performSemanticsAction(
      androidx.compose.ui.semantics.SemanticsActions.SetProgress
    ) { it(22.5f) }
    composeRule.waitForIdle()
    assertEquals(22.5f, vm.uiSettings.value.timeOfDayOverrideHours ?: -1f, 0.01f)
    assertEquals(22.5f, repo.loadTempTimeOverrideHours() ?: -1f, 0.01f)

    // Reset button restores real-time sync (null)
    composeRule.onNodeWithTag("settings_temp_time_reset_button").performClick()
    composeRule.waitForIdle()
    assertEquals(null, vm.uiSettings.value.timeOfDayOverrideHours)
  }

  @Test
  @Config(sdk = [36], qualifiers = "w800dp-h380dp-xhdpi")
  fun `hand painted tree glb builds cleanly and model review left editor hides with eye toggle`() {
    for (variant in com.example.scene3d.ForestTreeVariant.entries) {
      val treeGlb = com.example.scene3d.ForestTreeGlbBuilder.buildTreeGlb(variant, textureSize = 128)
      assertTrue("${variant.name} GLB too small", treeGlb.remaining() > 12_000)
      assertEquals(0x46546C67, treeGlb.getInt(0))
      assertEquals(2, treeGlb.getInt(4))
      assertEquals(treeGlb.remaining(), treeGlb.getInt(8))

      val jsonLen = treeGlb.getInt(12)
      val jsonBytes = ByteArray(jsonLen)
      treeGlb.duplicate().apply { position(20); get(jsonBytes) }
      val jsonText = String(jsonBytes, Charsets.UTF_8)
      assertTrue(jsonText.contains("TreeBarkMat"))
      assertTrue(jsonText.contains("TreeCanopyMat"))
      assertTrue(jsonText.contains("TreeLeafTuftMat"))
      assertTrue(jsonText.contains("\"image/png\""))
      assertTrue(!jsonText.contains("image\\/png"))
    }

    val oakLeafPng = java.io.File("src/main/assets/trees/oak_leaf_cluster.png").readBytes()
    val oakBarkPng = java.io.File("src/main/assets/trees/oak_bark_painted.png").readBytes()
    val oakBarkNormalPng = java.io.File("src/main/assets/trees/oak_bark_normal.png").readBytes()
    val oakBarkMrPng = java.io.File("src/main/assets/trees/oak_bark_mr.png").readBytes()
    val paintedOakGlb = com.example.scene3d.OakPaintedCardTreeBuilder.build(
      leafClusterPng = oakLeafPng,
      barkAlbedoPng = oakBarkPng,
      barkNormalPng = oakBarkNormalPng,
      barkMrPng = oakBarkMrPng,
    )
    assertTrue("Painted oak GLB too small", paintedOakGlb.remaining() > 200_000)
    assertEquals(0x46546C67, paintedOakGlb.getInt(0))
    assertEquals(2, paintedOakGlb.getInt(4))
    assertEquals(paintedOakGlb.remaining(), paintedOakGlb.getInt(8))
    val paintedJsonLen = paintedOakGlb.getInt(12)
    val paintedJsonBytes = ByteArray(paintedJsonLen)
    paintedOakGlb.duplicate().apply { position(20); get(paintedJsonBytes) }
    val paintedJsonText = String(paintedJsonBytes, Charsets.UTF_8)
    assertTrue(paintedJsonText.contains(com.example.scene3d.OakPaintedCardTreeBuilder.NODE_TRUNK))
    assertTrue(paintedJsonText.contains(com.example.scene3d.OakPaintedCardTreeBuilder.NODE_CANOPY))
    assertTrue(paintedJsonText.contains("TreeBarkMat"))
    assertTrue(paintedJsonText.contains("TreeLeafCardMat"))

    val discGlb = com.example.scene3d.ForestTreeGlbBuilder.buildTurntableDiscGlb(textureSize = 128)
    assertTrue(discGlb.remaining() > 5_000)
    assertEquals(0x46546C67, discGlb.getInt(0))
    assertEquals(discGlb.remaining(), discGlb.getInt(8))

    val profile = PlayerProfileDoc(
      id = GameRepository.LOCAL_USER_ID,
      userId = GameRepository.LOCAL_USER_ID,
      displayName = "پیکسل",
      level = 1L,
      repairedPortals = listOf("FOREST"),
    )

    composeRule.setContent {
      PixelGameTheme {
        MainMenuScreen(
          profile = profile,
          settings = GameUiSettings(),
          onContinueExploration = {},
          onUpdateSettings = {},
        )
      }
    }
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("menu_model_review_button").assertIsDisplayed().performClick()
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("model_review_screen").assertIsDisplayed()
    composeRule.onNodeWithTag("model_review_left_editor").assertIsDisplayed()
    composeRule.onNodeWithTag("model_review_title").assertTextEquals("بلوط نقاشی‌شده")
    composeRule.onNodeWithTag("model_review_pick_broadleaf_oak").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("model_review_title").assertTextEquals("بلوط تنومند")
    composeRule.onNodeWithTag("model_review_pick_slender_young").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("model_review_title").assertTextEquals("درخت جوان")
    composeRule.onNodeWithTag("model_review_pick_layered_pine").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("model_review_title").assertTextEquals("کاج چندطبقه")
    composeRule.onNodeWithTag("model_review_pick_gnarled_ancient_oak").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("model_review_title").assertTextEquals("بلوط کهنسال")
    composeRule.onNodeWithTag("model_review_pick_oak_painted_test").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("model_review_title").assertTextEquals("بلوط نقاشی‌شده")
    composeRule.onNodeWithTag("model_review_spin_toggle").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("model_review_iso_button").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("model_review_hide_ui_button").assertIsDisplayed()

    // Tap Eye icon -> hides all UI panels/buttons except the Eye button itself
    composeRule.onNodeWithTag("model_review_hide_ui_button").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("model_review_left_editor").assertDoesNotExist()
    composeRule.onNodeWithTag("model_review_info_card").assertDoesNotExist()
    composeRule.onNodeWithTag("model_review_hide_ui_button").assertIsDisplayed()

    // Tap Eye icon again -> restores UI panels, then close returns to Main Menu
    composeRule.onNodeWithTag("model_review_hide_ui_button").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("model_review_left_editor").assertIsDisplayed()
    composeRule.onNodeWithTag("model_review_close_button").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("model_review_screen").assertDoesNotExist()
  }
}
