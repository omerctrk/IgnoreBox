package dev.ignorebox

import org.junit.Assert.*
import org.junit.Test

class PolicyTest {
    private val policy = Intervention()
    private fun step(screen: Screen, time: Long = 0, enabled: Boolean = true, clickable: Boolean = true) =
        policy.step(screen, enabled, clickable, time)

    private fun detect(vararg labels: String, selected: String = "", id: String = "") =
        Youtube.classify(Signals().apply {
            add(id, selected, selected.isNotEmpty(), true)
            add("", "Shorts", false, true)
            labels.forEach { add("", it, false) }
        })

    @Test fun observedReelWithoutActionButtons() {
        val s = Signals()
        assertFalse(s.add("tabs_bar_text_tab_view", "Ana Sayfa", true))
        assertTrue(s.add("", "Ana Sayfa", false, true))
        s.add("", "Shorts", true, true)
        s.add("reel_watch_fragment_root", "", false)
        s.add("reel_recycler", "", false)
        assertEquals(Screen.SHORTS, Youtube.classify(s))
    }
    @Test fun outsideTabLabelIsIgnored() {
        val s = Signals()
        s.add("", "Shorts", true)
        s.add("", "Ana Sayfa", true)
        assertFalse(s.homeSelected || s.shortsSelected)
    }
    @Test fun recommendationsDoNotTrigger() {
        assertEquals(Screen.UNKNOWN, detect("Shorts", "Like", "Share", "Comments"))
    }
    @Test fun normalWatchIsExcluded() {
        assertEquals(Screen.UNKNOWN, detect("Like", "Share", "Comments", selected = "Shorts", id = "watch_metadata"))
    }
    @Test fun insufficientEvidenceIsIgnored() {
        assertEquals(Screen.UNKNOWN, detect("Beğen", "Beğen", "Paylaş", selected = "Shorts"))
    }
    @Test fun turkishAndEnglish() {
        assertEquals(Screen.SHORTS, detect("Beğen", "Paylaş", "Yorumlar", selected = "Shorts"))
        assertEquals(Screen.SHORTS, detect("Like", "Share", "Comments", id = "sample:id/reel_player"))
        assertEquals(Screen.HOME, detect("Abonelikler", selected = "Ana Sayfa", id = "home_tabs_bar"))
        assertEquals(Screen.HOME, detect("Subscriptions", selected = "Home", id = "youtube_logo"))
    }
    @Test fun searchWithSelectedHomeIsNotHome() {
        assertEquals(Screen.UNKNOWN, detect(selected = "Ana Sayfa", id = "results"))
    }
    @Test fun reelFromSearchOrRecommendationKeepsHomeSelected() {
        val s = Signals()
        s.add("", "Ana Sayfa", true, true)
        s.add("", "Shorts", false, true)
        s.add("reel_watch_fragment_root", "", false)
        assertEquals(Screen.UNKNOWN, Youtube.classify(s))
        s.add("reel_player_page_container", "", false)
        assertEquals(Screen.SHORTS, Youtube.classify(s))
    }
    @Test fun ambiguousHomeCannotCount() {
        assertEquals(Screen.UNKNOWN, detect("Subscriptions", selected = "Home", id = "reel_player"))
    }
    @Test fun onlyConfirmedOnce() {
        assertEquals(Action.CLICK_HOME, step(Screen.SHORTS))
        assertEquals(Action.CHECK_AGAIN, step(Screen.SHORTS, 110))
        assertEquals(Action.COUNT, step(Screen.HOME, 220))
        assertEquals(Action.STOP, step(Screen.HOME, 300))
        assertEquals(Action.CLICK_HOME, step(Screen.SHORTS, 400))
    }
    @Test fun disabledCancels() {
        step(Screen.SHORTS)
        assertEquals(Action.STOP, step(Screen.SHORTS, 50, false))
        assertEquals(Action.STOP, step(Screen.HOME, 100))
    }
    @Test fun switchingAppsCancels() {
        step(Screen.SHORTS)
        step(Screen.OTHER_APP, 50)
        assertEquals(Action.STOP, step(Screen.HOME, 100))
    }
    @Test fun timeoutCannotCountOrRepeatImmediately() {
        step(Screen.SHORTS)
        assertEquals(Action.CHECK_AGAIN, step(Screen.SHORTS, 1300))
        assertEquals(Action.STOP, step(Screen.SHORTS, 1400))
        assertEquals(Action.STOP, step(Screen.HOME, 1500))
    }
    @Test fun failedClickDoesNotCount() {
        step(Screen.SHORTS)
        policy.failed(0)
        assertEquals(Action.STOP, step(Screen.HOME, 200))
    }
    @Test fun noButtonNoAction() {
        assertEquals(Action.STOP, step(Screen.SHORTS, clickable = false))
        assertEquals(Action.STOP, step(Screen.HOME, 200))
    }
    @Test fun timeoutRecoversWithoutHome() {
        step(Screen.SHORTS)
        assertEquals(Action.CHECK_AGAIN, step(Screen.SHORTS, 1200))
        assertEquals(Action.STOP, step(Screen.UNKNOWN, 1300))
        assertEquals(Action.CLICK_HOME, step(Screen.SHORTS, 1550))
        assertEquals(Action.COUNT, step(Screen.HOME, 1800))
    }
    @Test fun failedClicksHaveBoundedRetry() {
        step(Screen.SHORTS)
        assertEquals(Action.CHECK_AGAIN, policy.failed(10))
        assertEquals(Action.STOP, step(Screen.SHORTS, 20))
        assertEquals(Action.CLICK_HOME, step(Screen.SHORTS, 360))
        assertEquals(Action.STOP, policy.failed(370))
        assertEquals(Action.STOP, step(Screen.SHORTS, 500))
        assertEquals(Action.CLICK_HOME, step(Screen.SHORTS, 3400))
    }
    @Test fun bootSession() {
        assertTrue(active(15, 15))
        assertFalse(active(15, 16))
        assertFalse(active(-1, -1))
        assertFalse(active(-1, 15))
    }
    @Test fun midnight() {
        assertEquals(3, countToday("2026-12-13", "2026-12-13", 3))
        assertEquals(0, countToday("2026-12-13", "2026-12-14", 3))
    }
}
