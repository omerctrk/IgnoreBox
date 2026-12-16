package dev.ignorebox

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.provider.Settings

import android.view.View
import android.widget.*

class MainActivity : Activity() {
    private val store by lazy { Store(this) }
    private lateinit var toggle: Switch
    private lateinit var state: TextView
    private lateinit var number: TextView
    private lateinit var diagnostics: TextView
    private lateinit var settings: Button
    private lateinit var panel: LinearLayout
    private lateinit var stats: TextView
    private lateinit var history: TextView
    private val log get() = GuardService.connected?.log ?: diagnosticsLog

    private fun renderLog() {
        val data = log
        stats.text = data.summary()
        history.text = data.history()
    }

    @Deprecated("Android document picker")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != 14 || resultCode != RESULT_OK) return
        val uri = data?.data ?: return
        val report = "IgnoreBox ${packageManager.getPackageInfo(packageName, 0).versionName}\n${state.text}\n" + log.report()
        Thread {
            val message = runCatching {
                checkNotNull(contentResolver.openOutputStream(uri, "wt")).bufferedWriter().use { it.write(report) }
                "Rapor kaydedildi"
            }.getOrDefault("Rapor kaydedilemedi")
            runOnUiThread { Toast.makeText(applicationContext, message, Toast.LENGTH_LONG).show() }
        }.start()
    }
    private val refresh = object : Runnable {
        override fun run() {
            val service = GuardService.connected
            toggle.isEnabled = service != null && store.available || store.enabled
            toggle.isChecked = store.enabled
            state.text = when {
                !store.available -> "Telefon oturumu doğrulanamadı"
                service == null -> "Erişilebilirlik hizmeti bağlı değil"
                store.enabled -> "Koruma açık"
                else -> "Hizmet bağlı · Koruma kapalı"
            }
            settings.visibility = if (service == null) View.VISIBLE else View.GONE
            number.text = java.text.NumberFormat.getIntegerInstance().format(store.count())
            diagnostics.text = service?.detail.orEmpty()
            state.postDelayed(this, 1000)
        }
    }
    private fun dp(n: Int) = (n * resources.displayMetrics.density).toInt()
    private fun LinearLayout.label(value: String, size: Int, color: String, bold: Boolean = false) =
        TextView(context).also {
            it.text = value
            it.textSize = size.toFloat()
            it.setTextColor(Color.parseColor(color))
            if (bold) it.setTypeface(null, Typeface.BOLD)
            it.setPadding(0, dp(4), 0, dp(4))
            addView(it)
        }

    private fun LinearLayout.card(color: String) = LinearLayout(context).also {
        it.orientation = LinearLayout.VERTICAL
        it.setPadding(dp(22), dp(20), dp(22), dp(20))
        it.background = GradientDrawable().apply {
            setColor(Color.parseColor(color))
            cornerRadius = dp(24).toFloat()
        }
        addView(it, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(16) })
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val scroll = ScrollView(this).apply { fitsSystemWindows = true }
        val body = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(22), dp(32), dp(22), dp(28))
        }
        scroll.addView(body)
        setContentView(scroll)
        val ink = "#12382F"
        val muted = "#475F58"
        body.label("IgnoreBox", 32, ink, true)
        body.label("YouTube Shorts koruması", 16, muted)
        with(body.card(ink)) {
            label("BUGÜN", 13, "#C7EDDA", true)
            number = label("0", 54, "#D0FFAD", true)
            label("Ana sayfaya başarılı dönüş", 16, "#FFFFFF")
        }
        with(body.card("#FFFFFF")) {
            toggle = Switch(context).apply {
                setText(R.string.toggle)
                textSize = 19f
                setTextColor(Color.parseColor(ink))
                setTypeface(null, Typeface.BOLD)
                minimumHeight = dp(52)
                isSaveEnabled = false
                setOnClickListener {
                    store.enabled = isChecked && GuardService.connected != null && store.available
                    update()
                }
            }
            addView(toggle, -1, -2)
            state = label("", 15, "#006954", true)
            label("Shorts açıldığında YouTube ana sayfasına dönmeyi dener. Telefon yeniden başlatıldığında koruma kapanır.", 15, muted)
            settings = Button(context).apply {
                setText(R.string.open_settings)
                isAllCaps = false
                setOnClickListener { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
            }
            addView(settings, -1, -2)
        }
        val open = Button(this).apply {
            setText(R.string.diagnostics_open)
            isAllCaps = false
            setOnClickListener {
                val show = panel.visibility != View.VISIBLE
                panel.visibility = if (show) View.VISIBLE else View.GONE
                setText(if (show) R.string.diagnostics_close else R.string.diagnostics_open)
                if (show) renderLog()
            }
        }
        body.addView(open, -1, -2)
        panel = body.card("#FFFFFF").apply {
            visibility = View.GONE
            label("Tanılama", 23, ink, true)
            stats = label("", 16, ink).apply { setLineSpacing(0f, 1.35f) }
            label(Diagnostics.note, 14, muted)
            addView(Button(context).apply {
                setText(R.string.diagnostics_save)
                isAllCaps = false
                setOnClickListener {
                    startActivityForResult(Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
                        addCategory(Intent.CATEGORY_OPENABLE)
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TITLE, "IgnoreBox-tanilama.txt")
                    }, 14)
                }
            }, -1, -2)
            addView(Button(context).apply {
                setText(R.string.diagnostics_clear)
                isAllCaps = false
                setOnClickListener {
                    android.app.AlertDialog.Builder(this@MainActivity)
                        .setMessage("Tanılama geçmişi ve istatistikleri silinsin mi? Günlük sayaç korunur.")
                        .setNegativeButton("Vazgeç", null)
                        .setPositiveButton("Temizle") { _, _ -> log.clear(); renderLog() }.show()
                }
            }, -1, -2)
            label("Son 50 işlem", 18, ink, true)
            history = label("", 14, muted).apply { setLineSpacing(0f, 1.5f) }
        }
        body.label("Erişilebilirlik izni", 16, ink, true).setPadding(0, dp(24), 0, dp(6))
        body.label(getString(R.string.description), 14, muted)
        body.label("Prototip · Son YouTube gözlemi", 14, ink, true).setPadding(0, dp(20), 0, 0)
        diagnostics = body.label("", 13, muted)
    }

    private fun update() {
        state.removeCallbacks(refresh)
        refresh.run()
    }
    override fun onResume() {
        super.onResume()
        if (panel.visibility == View.VISIBLE) renderLog()
        update()
    }
    override fun onPause() {
        state.removeCallbacks(refresh)
        super.onPause()
    }
}
