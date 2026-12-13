package dev.ignorebox

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.provider.Settings
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import java.time.LocalDate

class Store(context: Context) {
    private val prefs = context.getSharedPreferences("guard", Context.MODE_PRIVATE)
    private val boot = runCatching {
        Settings.Global.getInt(context.contentResolver, Settings.Global.BOOT_COUNT, -1)
    }.getOrDefault(-1)
    private val key = Youtube.rule
    val available get() = boot >= 0
    var enabled: Boolean
        get() = active(prefs.getInt(key, -1), boot)
        set(value) {
            prefs.edit().putInt(key, if (value) boot else -1).apply()
            GuardService.connected?.restart()
        }

    fun count(date: String = LocalDate.now().toString()) =
        countToday(prefs.getString("$key.date", null), date, prefs.getInt("$key.count", 0))

    fun increment() {
        val date = LocalDate.now().toString()
        prefs.edit().putString("$key.date", date).putInt("$key.count", count(date) + 1).apply()
    }
}

class GuardService : AccessibilityService() {
    companion object {
        var connected: GuardService? = null
            private set
    }
    private val store by lazy { Store(this) }
    private val handler = Handler(Looper.getMainLooper())
    private val policy = Intervention()
    private var scheduled = false
    private val check = Runnable {
        scheduled = false
        inspect()
    }
    private fun schedule(delay: Long) {
        if (!scheduled) scheduled = handler.postDelayed(check, delay)
    }
    var detail = "Henüz gözlem yok"
        private set

    override fun onServiceConnected() {
        connected = this
        restart()
    }

    private fun cancel() {
        handler.removeCallbacks(check)
        scheduled = false
        policy.reset()
    }

    fun restart() {
        cancel()
        if (store.enabled) schedule(0)
    }

    override fun onInterrupt() = cancel()
    private fun disconnect() {
        cancel()
        if (connected === this) connected = null
    }
    override fun onUnbind(intent: Intent): Boolean {
        disconnect()
        return super.onUnbind(intent)
    }
    override fun onDestroy() {
        disconnect()
        super.onDestroy()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        if (event.packageName?.toString() != Youtube.packageName || !store.enabled) return
        schedule(45)
    }

    private fun current() = rootInActiveWindow?.takeIf { it.packageName?.toString() == YOUTUBE }

    private fun inspect() {
        if (!store.enabled || connected !== this) return cancel()
        val root = current() ?: return cancel()
        val signals = Signals()
        var target: AccessibilityNodeInfo? = null
        var homeLabel: AccessibilityNodeInfo? = null
        var ambiguous = false
        var remaining = 420
        fun visit(node: AccessibilityNodeInfo, parent: AccessibilityNodeInfo?, depth: Int, inBar: Boolean = false) {
            if (depth > 32 || --remaining < 0) return
            val nav = inBar || node.viewIdResourceName == "$YOUTUBE:id/pivot_bar"
            val button = if (node.isClickable && node.isEnabled) node else parent
            if (node.isVisibleToUser && node.packageName?.toString() == YOUTUBE) {
                val id = node.viewIdResourceName.orEmpty()
                val selected = node.isSelected || button?.isSelected == true
                val home = signals.add(id, node.contentDescription?.toString().orEmpty(), selected, nav)
                val homeText = signals.add(id, node.text?.toString().orEmpty(), selected, nav)
                if ((home || homeText) && button != null && button.packageName?.toString() == YOUTUBE) {
                    if (target != null && target != button) ambiguous = true
                    target = button
                    homeLabel = node
                }
            }
            for (i in 0 until node.childCount.coerceAtMost(remaining.coerceAtLeast(0))) {
                if (remaining <= 0) break
                node.getChild(i)?.let { visit(it, button, depth + 1, nav) }
            }
        }
        visit(root, null, 0)
        val screen = Youtube.classify(signals)
        val canNavigate = target != null && !ambiguous && signals.shortsTab
        val action = policy.step(screen, store.enabled, canNavigate, SystemClock.elapsedRealtime())
        val summary = "$screen nav=$canNavigate root=${signals.reelRoot} tab=${signals.shortsTab} action=$action"
        if (summary != lastSummary) {
            android.util.Log.d("IgnoreBoxGuard", summary)
            lastSummary = summary
        }
        fun flag(value: Boolean) = if (value) "var" else "yok"
        detail = "Shorts seçimi ${flag(signals.shortsSelected)} · Oynatıcı ${flag(signals.player)} · Eylem ${signals.actionCount} · Ana sayfa düğmesi ${flag(canNavigate)}"
        when (action) {
            Action.CLICK_HOME -> {
                val button = target ?: return cancel()
                val label = homeLabel ?: return cancel()
                if (!label.refresh() || !label.isVisibleToUser ||
                    !button.refresh() || !button.isVisibleToUser || !button.isEnabled || !button.isClickable ||
                    button.packageName?.toString() != YOUTUBE) return cancel()
                val fresh = Signals()
                fresh.add("", label.text?.toString().orEmpty(), false, true)
                fresh.add("", label.contentDescription?.toString().orEmpty(), false, true)
                val activeRoot = current() ?: return cancel()
                if (!fresh.home || !store.enabled || activeRoot.windowId != root.windowId)
                    return cancel()
                if ((button.isSelected || label.isSelected) &&
                    (!signals.reelPage || activeRoot.findAccessibilityNodeInfosByViewId(
                        "$YOUTUBE:id/reel_watch_fragment_root").none { it.isVisibleToUser })) return cancel()
                if (!button.performAction(AccessibilityNodeInfo.ACTION_CLICK)) {
                    android.util.Log.d("IgnoreBoxGuard", "click failed")
                    return policy.failed()
                }
            }
            Action.CHECK_AGAIN -> Unit
            Action.COUNT -> return store.increment()
            Action.STOP -> return
        }
        schedule(110)
    }
    private var lastSummary = ""
}
