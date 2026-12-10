package com.example

import android.content.Context
import android.os.Looper
import androidx.compose.runtime.getValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.test.core.app.ApplicationProvider
import com.example.data.GameRepository
import com.example.data.PlayerProfileDoc
import com.example.ui.CharacterBackpackHubScreen
import com.example.ui.CharacterHubTab
import com.example.ui.theme.PixelGameTheme
import androidx.lifecycle.compose.collectAsStateWithLifecycle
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
    composeRule.onNodeWithTag("hub_tab_placeholder_shop").assertIsDisplayed()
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
}
