package dev.ignorebox
import org.junit.Assert.*
import org.junit.Test

class DiagnosticsTest {
    @Test fun boundedAndPersistent() {
        var saved = ""
        val log = Diagnostics { saved = it }
        repeat(53) { log.begin(0, false); log.finish(ResultCode.OK, 500) }
        val restored = Diagnostics(saved)
        assertEquals(50, restored.history().lines().size)
        assertTrue(restored.summary().contains("Başarılı   53"))
        restored.clear()
        assertFalse(restored.report().contains("500 ms"))
    }
    @Test fun ratesAndRetries() {
        val log = Diagnostics()
        log.begin(1, false)
        log.finish(ResultCode.TIMEOUT, 1201)
        log.begin(2000, true)
        log.finish(ResultCode.OK, 2500)
        repeat(5) { log.observe(Screen.SHORTS, ResultCode.MISSING, 3000) }
        assertEquals(3, log.history().lines().size)
        assertTrue(log.summary().contains("%50"))
        assertTrue(log.summary().contains("500 ms"))
        assertTrue(log.summary().contains("Tekrar denemesi   1"))
    }
}