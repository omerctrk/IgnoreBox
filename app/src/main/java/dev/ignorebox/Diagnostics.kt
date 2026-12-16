package dev.ignorebox

import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

enum class ResultCode(val title: String) {
    OK("Ana sayfa doğrulandı"), TIMEOUT("Dönüş doğrulanamadı"),
    FAILED("Tıklama başarısız"), MISSING("Ana sayfa düğmesi yok"),
    AMBIGUOUS("Birden fazla hedef"), NO_TAB("Shorts sekmesi yok"),
    STALE("Hedef veya pencere değişti"), CANCEL("Kontrol kesildi")
}

class Diagnostics(raw: String = "", private val save: (String) -> Unit = {}) {
    private val counts = LongArray(ResultCode.values().size + 2)
    private val rows = mutableListOf<String>()
    private var start: Long? = null
    private var retry = false
    private var missing: ResultCode? = null
    init {
        val lines = raw.lines()
        val values = lines.first().split(",").mapNotNull { it.toLongOrNull() }
        if (values.size == counts.size) {
            values.forEachIndexed { i, n -> counts[i] = n }
            rows.addAll(lines.drop(1).filter { it.isNotBlank() }.take(50))
        }
    }
    private fun persist() = save(counts.joinToString(",") + "\n" + rows.joinToString("\n"))
    fun clear() {
        counts.fill(0)
        rows.clear()
        start = null
        missing = null
        persist()
    }
    fun observe(screen: Screen, problem: ResultCode?, now: Long) {
        if (screen == Screen.SHORTS && problem != null && start == null) {
            if (missing != problem) {
                begin(now, false)
                missing = problem
                finish(problem, now)
            }
        } else if (screen == Screen.HOME || problem == null) missing = null
    }
    fun begin(now: Long, again: Boolean) {
        start = now
        retry = again
        missing = null
    }
    fun finish(code: ResultCode, now: Long) {
        val elapsed = now - (start ?: return)
        start = null
        counts[code.ordinal]++
        if (retry) counts[counts.lastIndex]++
        if (code == ResultCode.OK) counts[counts.lastIndex - 1] += elapsed
        val stamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd.MM HH:mm:ss"))
        val suffix = if (retry) " · tekrar" else ""
        val time = if (code == ResultCode.OK) " · $elapsed ms" else ""
        rows.add(0, "$stamp  ${code.title}$time$suffix")
        if (rows.size > 50) rows.removeAt(50)
        persist()
    }
    fun summary(): String {
        val ok = counts[0]
        val failed = counts[1] + counts[2]
        val total = ok + failed
        val skipped = (3..6).sumOf { counts[it] }
        val rate = if (total == 0L) "—" else "%${100 * ok / total}"
        val avg = if (ok == 0L) "—" else "${counts[counts.lastIndex - 1] / ok} ms"
        return """Son temizlemeden beri
Algılanan işlem   ${total + skipped + counts[7]}
Başarılı   $ok     Başarısız   $failed
Hedef uygun değil   $skipped     Kesildi   ${counts[7]}
Tekrar denemesi   ${counts.last()}
Başarı oranı   $rate     Ortalama   $avg"""
    }
    fun history() = rows.joinToString("\n").ifEmpty { "Henüz kayıt yok." }
    fun report() = summary() + "\n\n" + note + "\n\nSon 50 işlem\n" + history()
    companion object {
        const val note = "Her tekrar ayrı bir işlemdir. Oran yalnızca tıklama ve doğrulama sonuçlarını kapsar. Ortalama, başarılı işlemlerde müdahale kararından ana sayfa doğrulamasına kadar geçen süredir. Algılanmayan videolar ölçülemez."
    }
}
