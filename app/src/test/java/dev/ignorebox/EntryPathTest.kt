package dev.ignorebox

import org.junit.Assert.assertEquals
import org.junit.Test

/** Synthetic snapshots only. Intent routing and YouTube layout require the device suite. */
class EntryPathTest {
    private fun screen(home: Boolean, vararg ids: String) = Youtube.classify(Signals().apply {
        add("", "Ana Sayfa", home, true)
        add("", "Shorts", false, true)
        ids.forEach { add(it, "", false) }
    })

    private fun confirmReturn(policy: Intervention) {
        val home = screen(true, "home_tabs_bar")
        assertEquals(Action.COUNT, policy.step(home, true, true, 850))
        assertEquals(Action.STOP, policy.step(home, true, true, 930))
    }

    @Test fun feedPreviewThenReelOverSelectedHome() {
        val policy = Intervention()
        val preview = screen(true, "youtube_logo", "shorts_shelf")
        assertEquals(Action.STOP, policy.step(preview, true, true, 0))
        val reel = screen(true, "reel_watch_fragment_root", "reel_player_page_container")
        assertEquals(Action.CLICK_HOME, policy.step(reel, true, true, 250))
        confirmReturn(policy)
    }

    @Test fun searchResultsDoNotCountAsHome() {
        val policy = Intervention()
        val search = screen(true, "search_results")
        val reel = screen(true, "reel_watch_fragment_root", "reel_watch_player")
        assertEquals(Action.STOP, policy.step(search, true, true, 0))
        assertEquals(Action.CLICK_HOME, policy.step(reel, true, true, 150))
        assertEquals(Action.CHECK_AGAIN, policy.step(search, true, true, 380))
        confirmReturn(policy)
    }

    @Test fun externalEntryWaitsForNavigation() {
        val policy = Intervention()
        val reel = screen(false, "reel_watch_fragment_root", "reel_recycler")
        assertEquals(Action.STOP, policy.step(Screen.OTHER_APP, true, false, 0))
        assertEquals(Action.STOP, policy.step(reel, true, false, 120))
        assertEquals(Action.CLICK_HOME, policy.step(reel, true, true, 350))
        confirmReturn(policy)
    }
}
