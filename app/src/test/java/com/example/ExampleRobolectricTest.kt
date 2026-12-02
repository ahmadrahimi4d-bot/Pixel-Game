package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.GameRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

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
}
