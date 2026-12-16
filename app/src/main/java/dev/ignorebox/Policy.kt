package dev.ignorebox

const val YOUTUBE = "com.google.android.youtube"
enum class Screen { SHORTS, HOME, UNKNOWN, OTHER_APP }
enum class Action { CLICK_HOME, CHECK_AGAIN, COUNT, STOP }

interface Adapter {
    val packageName: String
    val rule: String
    fun classify(signals: Signals): Screen
}

// Observed on YouTube 21.47.483. Tab labels are trusted only inside pivot_bar.
class Signals {
    var home = false
    var homeSelected = false
    var homeFeed = false
    var shortsSelected = false
    var shortsTab = false
    var reelRoot = false
    var reelPage = false
    var reelTime = false
    var player = false
    var watch = false
    private val actions = mutableSetOf<String>()

    fun add(id: String, label: String, selected: Boolean, inBar: Boolean = false): Boolean {
        val name = id.substringAfterLast('/').lowercase()
        if (name == "home_tabs_bar" || name == "youtube_logo") homeFeed = true
        if (name == "reel_time_bar") reelTime = true
        if (name == "reel_watch_fragment_root") reelRoot = true
        if (name == "reel_player_page_container" || name == "reel_watch_player" ||
            name == "reel_recycler") reelPage = true
        if (name.contains("reel_watch") || name.contains("shorts_player") ||
            name.contains("reel_player")) player = true
        if (name == "watch_metadata" || name == "watch_description") watch = true
        val text = label.trim().lowercase().replace("i\u0307", "i")
        if (inBar) when (text) {
            "ana sayfa", "anasayfa", "home" -> {
                home = true
                homeSelected = homeSelected || selected
                return true
            }
            "shorts" -> {
                shortsTab = true
                shortsSelected = shortsSelected || selected
            }
        }
        when {
            text.startsWith("dislike") || text.startsWith("beğenme") -> actions.add("dislike")
            text.startsWith("like") || text.startsWith("beğen") -> actions.add("like")
            text.startsWith("comment") || text.startsWith("yorum") -> actions.add("comment")
            text == "share" || text == "paylaş" -> actions.add("share")
            text.startsWith("remix") || text.startsWith("remiks") -> actions.add("remix")
        }
        return false
    }
    val actionCount get() = actions.size
}

object Youtube : Adapter {
    override val packageName = YOUTUBE
    override val rule = "youtube.shorts"
    override fun classify(signals: Signals) = with(signals) {
        when {
            // Search and recommendations keep Home selected beneath the reel.
            !watch && reelRoot && reelPage -> Screen.SHORTS
            homeSelected && homeFeed && shortsTab && !player && !shortsSelected && !watch -> Screen.HOME
            !homeSelected && !watch && reelTime && shortsSelected -> Screen.SHORTS
            !homeSelected && !watch && reelRoot && (reelPage || shortsSelected) -> Screen.SHORTS
            !homeSelected && !watch && (player || shortsSelected) && actionCount >= 3 -> Screen.SHORTS
            else -> Screen.UNKNOWN
        }
    }
}

// A swipe can temporarily remove pivot_bar. Never click from a cached snapshot.
class SwipeWindow {
    private var until = 0L
    private var quietAfter = 0L
    private var readyAt = 0L
    private var window: Int? = null

    fun reset() {
        until = 0L
        quietAfter = 0L
        readyAt = 0L
        window = null
    }

    fun scroll(now: Long) {
        quietAfter = now + 180
    }

    fun waitForNavigation(id: Int, screen: Screen, reelTime: Boolean, watch: Boolean,
                          clickable: Boolean, now: Long, openingTab: Boolean = false): Boolean {
        if (window != null && window != id) reset()
        if (screen == Screen.HOME || screen == Screen.OTHER_APP || watch) {
            reset()
            return false
        }
        if (screen == Screen.SHORTS && window == null) {
            window = id
            until = now + 3200
            // The tab can appear selected before the player is attached.
            readyAt = if (openingTab) now + 320 else now
        }
        if (window == null || now >= until) return false
        if (screen == Screen.UNKNOWN) return reelTime || now < quietAfter
        return !clickable || now < readyAt || now < quietAfter
    }
}

class Intervention {
    private var started: Long? = null
    private var retryAt = 0L
    private var retried = false
    val pending get() = started != null
    val retrying get() = retried
    private var checks = 0

    fun reset() {
        started = null
        retryAt = 0L
        retried = false
        checks = 0
    }

    fun step(screen: Screen, enabled: Boolean, clickable: Boolean, now: Long): Action {
        if (!enabled || screen == Screen.OTHER_APP) {
            reset()
            return Action.STOP
        }
        val start = started
        if (screen == Screen.HOME) {
            reset()
            return if (start != null && now - start in 1..1200) Action.COUNT else Action.STOP
        }
        if (start != null) {
            if (now - start >= 1200 || ++checks >= 10) {
                return failed(now)
            }
            return Action.CHECK_AGAIN
        }
        if (now < retryAt || screen != Screen.SHORTS || !clickable) return Action.STOP
        checks = 0
        started = now
        return Action.CLICK_HOME
    }

    fun nextDelay(now: Long) = (retryAt - now).coerceAtLeast(110L)

    fun failed(now: Long): Action {
        started = null
        if (retried) {
            retryAt = now + 3000
            retried = false
            return Action.STOP
        }
        retried = true
        retryAt = now + 350
        return Action.CHECK_AGAIN
    }
}

fun active(saved: Int, current: Int) = current >= 0 && saved == current
fun countToday(savedDate: String?, today: String, count: Int) =
    if (savedDate == today) count else 0
