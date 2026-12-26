package io.github.tuxlux40.paperview

import io.github.tuxlux40.paperview.renderers.syslog.LogSeverity
import io.github.tuxlux40.paperview.renderers.syslog.SyslogFilter
import io.github.tuxlux40.paperview.renderers.syslog.SyslogParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SyslogParserTest {
    @Test
    fun parsesRfc3164() {
        val entries = SyslogParser.parse("Dec 26 14:10:02 myhost sshd[123]: Failed password for root")
        assertEquals(1, entries.size)
        val e = entries[0]
        assertEquals("Dec 26 14:10:02", e.timestamp)
        assertEquals("myhost", e.host)
        assertEquals("sshd", e.tag)
        assertEquals("123", e.pid)
        assertTrue(e.message.contains("Failed password"))
    }

    @Test
    fun parsesRfc5424Priority() {
        val entries = SyslogParser.parse("<131>1 2026-12-26T14:10:02Z host app 99 msgid - disk error")
        assertEquals(1, entries.size)
        val e = entries[0]
        assertEquals("host", e.host)
        assertEquals("app", e.tag)
        assertEquals("99", e.pid)
        assertEquals(LogSeverity.ERROR, e.severity)
        assertEquals("disk error", e.message)
    }

    @Test
    fun parsesIsoAndLevelKeyword() {
        val entries = SyslogParser.parse("2026-12-26T14:10:02.123Z [WARN] nginx: upstream timed out")
        assertEquals(1, entries.size)
        assertEquals(LogSeverity.WARN, entries[0].severity)
        assertEquals("nginx", entries[0].tag)
    }

    @Test
    fun attachesStackTraceContinuation() {
        val text = """
            2026-12-26 14:10:02 ERROR app: boom
                at com.example.Main.run(Main.kt:10)
            Caused by: java.lang.IllegalStateException
            2026-12-26 14:10:03 INFO app: recovered
        """.trimIndent()
        val entries = SyslogParser.parse(text)
        assertEquals(2, entries.size)
        assertEquals(2, entries[0].continuation.size)
        assertEquals(LogSeverity.ERROR, entries[0].severity)
        assertEquals(LogSeverity.INFO, entries[1].severity)
    }

    @Test
    fun filtersSeverityTagAndTextAndReverses() {
        val text = """
            Dec 26 14:10:01 host sshd[1]: Failed login
            Dec 26 14:10:02 host systemd[1]: Started service
            2026-12-26T14:10:03Z [WARN] nginx: slow
            level=error component failed
        """.trimIndent()
        val entries = SyslogParser.parse(text)
        val errors = SyslogFilter.apply(entries, setOf(LogSeverity.ERROR), emptySet(), "", false)
        assertTrue(errors.isNotEmpty())
        assertTrue(errors.all { it.severity == LogSeverity.ERROR })

        val sshd = SyslogFilter.apply(entries, emptySet(), setOf("sshd"), "", false)
        assertEquals(1, sshd.size)
        assertEquals("sshd", sshd[0].tag)

        val textFiltered = SyslogFilter.apply(entries, emptySet(), emptySet(), "slow", false)
        assertEquals(1, textFiltered.size)

        val reversed = SyslogFilter.apply(entries, emptySet(), emptySet(), "", true)
        assertEquals(entries.last().lineNumber, reversed.first().lineNumber)
    }

    @Test
    fun detectsLogNamesAndKeepsProseAsNonSyslog() {
        assertTrue(SyslogParser.isLogFileName("syslog"))
        assertTrue(SyslogParser.isLogFileName("messages"))
        assertTrue(SyslogParser.isLogFileName("dmesg"))
        assertTrue(SyslogParser.isLogFileName("auth.log.1"))
        assertTrue(SyslogParser.looksLikeSyslog("Dec 26 14:10:02 host sshd[12]: hello\nDec 26 14:10:03 host sshd[12]: world"))
        assertFalse(SyslogParser.looksLikeSyslog("Dies ist ein normaler Absatz.\nNoch ein Satz ohne Zeitstempel."))
    }
}
