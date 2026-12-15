package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import coil.Coil
import coil.ImageLoader
import coil.request.CachePolicy
import com.example.data.TeamStorageRepository
import kotlinx.coroutines.test.runTest
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @get:Rule
  val composeRule = createAndroidComposeRule<MainActivity>()

  @Before
  fun disableNetworkCoil() {
    Coil.setImageLoader(
      ImageLoader.Builder(ApplicationProvider.getApplicationContext())
        .networkCachePolicy(CachePolicy.DISABLED)
        .build()
    )
  }

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("PokéMeta", appName)
    assertNotNull(context.getDrawable(R.drawable.pm_launch))
    assertNotNull(context.getDrawable(R.drawable.pm_crest))
    assertNotNull(context.getDrawable(R.drawable.ic_launcher_foreground))
    assertNotNull(context.getDrawable(R.drawable.ic_launcher_background))
    assertNotNull(context.getDrawable(R.drawable.ic_launcher_monochrome))
    assertNotNull(context.getDrawable(R.mipmap.ic_launcher))
    assertNotNull(context.getDrawable(R.mipmap.ic_launcher_round))
  }

  @Test
  fun `corrupt datastore recovers cleanly without crash`() = runTest {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val dsDir = File(context.filesDir, "datastore")
    dsDir.mkdirs()
    File(dsDir, "emerald_nav_prefs.preferences_pb").writeBytes(byteArrayOf(0x01, 0x02, 0x7f, -1))
    val repo = TeamStorageRepository(context)
    val teams = repo.loadSavedTeams()
    assertTrue(teams.isNotEmpty())
  }

  @Test
  fun `launch MainActivity and enter guest mode without crash`() {
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("btn_continue_guest").assertIsDisplayed().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("welcome_hub_screen").assertIsDisplayed()
  }
}
