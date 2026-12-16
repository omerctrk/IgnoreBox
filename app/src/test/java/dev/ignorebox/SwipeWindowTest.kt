package dev.ignorebox

import org.junit.Assert.*
import org.junit.Test

class SwipeWindowTest {
    private val gate = SwipeWindow()
    private fun waitAt(now: Long, screen: Screen = Screen.UNKNOWN, id: Int = 2,
                       clickable: Boolean = false, watch: Boolean = false) =
        gate.waitForNavigation(id, screen, true, watch, clickable, now)

    @Test fun timeBarAloneNeverClicksOrCounts() {
        val s = Signals()
        s.add("reel_time_bar", "", false)
        assertEquals(Screen.UNKNOWN, Youtube.classify(s))
        s.add("youtube_logo", "", false)
        s.add("", "Home", true, true)
        s.add("", "Shorts", false, true)
        assertEquals(Screen.HOME, Youtube.classify(s))
        assertFalse(waitAt(100))
        s.add("inline_player_container", "", false)
        assertEquals(Screen.HOME, Youtube.classify(s))
        s.add("reel_watch_fragment_root", "", false)
        s.add("reel_player_page_container", "", false)
        assertEquals(Screen.SHORTS, Youtube.classify(s))
    }
    @Test fun selectedTabAndTimeBarExcludeNormalWatch() {
        val s = Signals()
        s.add("reel_time_bar", "", false)
        s.add("", "Shorts", true, true)
        assertEquals(Screen.SHORTS, Youtube.classify(s))
        s.add("watch_metadata", "", false)
        assertEquals(Screen.UNKNOWN, Youtube.classify(s))
    }
    @Test fun retryAfterHiddenNavigationReturns() {
        val policy = Intervention()
        assertFalse(waitAt(0, Screen.SHORTS, clickable = true))
        assertEquals(Action.CLICK_HOME, policy.step(Screen.SHORTS, true, true, 0))
        assertEquals(Action.CHECK_AGAIN, policy.step(Screen.UNKNOWN, true, false, 1250))
        assertTrue(waitAt(1600))
        assertTrue(waitAt(1800, Screen.SHORTS))
        assertFalse(waitAt(2100, Screen.SHORTS, clickable = true))
        assertEquals(Action.CLICK_HOME, policy.step(Screen.SHORTS, true, true, 2100))
        assertEquals(Action.COUNT, policy.step(Screen.HOME, true, false, 2500))
    }
    @Test fun continuousScrollCannotExtendDeadline() {
        assertTrue(waitAt(0, Screen.SHORTS))
        gate.scroll(3100)
        assertTrue(waitAt(3199))
        assertFalse(waitAt(3200))
    }
    @Test fun tabSelectionBeforePlayerDoesNotTriggerAnEarlyClick() {
        fun hold(t: Long) = gate.waitForNavigation(2, Screen.SHORTS, true, false,
            true, t, openingTab = true)
        assertTrue(hold(0))
        assertTrue(hold(120))
        gate.scroll(280)
        assertTrue(hold(360))
        assertFalse(hold(480))
        assertFalse(waitAt(600, Screen.HOME))
        assertTrue(hold(700))
    }

    @Test fun scrollSettlesBeforeClick() {
        gate.scroll(100)
        assertTrue(waitAt(200, Screen.SHORTS, clickable = true))
        assertFalse(waitAt(280, Screen.SHORTS, clickable = true))
    }
    @Test fun otherWindowAndNormalVideoCancelWaiting() {
        assertTrue(waitAt(0, Screen.SHORTS))
        assertFalse(waitAt(50, id = 3))
        assertTrue(waitAt(100, Screen.SHORTS))
        assertFalse(waitAt(120, watch = true))
        assertFalse(waitAt(150))
    }
}
