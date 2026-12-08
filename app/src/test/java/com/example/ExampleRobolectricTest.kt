package com.example

import android.content.Context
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
    assertEquals("Syndicate", appName)
  }

  @Test
  fun `roster repository persists players and fixed narrator in shared preferences`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val repo = com.example.data.RosterRepository(context)
    val players = listOf(
      com.example.model.RosterPlayer("id1", "Arthur"),
      com.example.model.RosterPlayer("id2", "Beatrice"),
      com.example.model.RosterPlayer("id3", "Charles"),
      com.example.model.RosterPlayer("id4", "Diana")
    )
    repo.saveRosterAndNarrator(players, "id2")

    val loaded = com.example.data.RosterRepository(context).loadSetup()
    assertEquals(players, loaded.roster)
    assertEquals("id2", loaded.fixedNarratorId)
  }
}
