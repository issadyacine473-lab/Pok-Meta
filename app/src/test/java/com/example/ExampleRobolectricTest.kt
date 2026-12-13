package com.example

import android.content.Context
import com.example.engine.*
import com.example.data.*
import com.example.model.*
import kotlinx.coroutines.runBlocking
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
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
    assertEquals("PokéMeta", appName)
  }
  @Test fun linksAndOfflineSession() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val members = listOf("latias","zoroark","primarina","scizor","salamence","raichu").map {
      TeamMember(species=requireNotNull(Catalog.resolve(it)),shiny=true,nickname="Éclair",moves=listOf("Protect"))
    }
    val t=SavedTeam(name="Six",regulationId="champions_md_duo",members=members)
    val session=Session(listOf(t),t)
    TeamStorageRepository(context).saveSession(session)
    assertEquals(session,TeamStorageRepository(context).loadSession())
    val link=ShowdownParser.encodeShareLink(t.name,t.regulationId,t.members)
    assertEquals(members,ShowdownParser.decodeShareLink(link)?.members)
    val old=LinkEncoding.encode("""{"n":"Test","r":"vgc_reg_i","p":[{"s":"latias","i":"","a":"Levitate","l":50,"t":"dragon","na":"Timid","e":[0,0,0,0,0,0],"iv":[31,31,31,31,31,31],"m":["Protect"]}]}""")
    assertEquals("latias",ShowdownParser.decodeShareLink("emeraldnav://team?code="+old)?.members?.single()?.species?.slug)
  }
}
