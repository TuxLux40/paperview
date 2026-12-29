package io.github.tuxlux40.paperview

import io.github.tuxlux40.paperview.core.FormatDetector
import io.github.tuxlux40.paperview.renderers.syslog.LogSeverity
import io.github.tuxlux40.paperview.renderers.syslog.SyslogParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LogcatParserTest {
    private val dump = """
        type: logcat
        osVersion: google/tangorpro/tangorpro:17/CP4A.261205.008/2026121601:user/release-keys
        flags: dev options enabled
        package: com.example.app:1, targetSdk 37
        buffers: main,system,crash,events,kernel
        level: verbose

        --------- beginning of main
        12-26 21:23:01.732  5452  5452 I Zygote  : Process 5452 created for com.example.app
        12-26 21:23:02.257  5452  5512 E OptimoveSDK: Failed to get remote configuration
        12-26 21:23:02.308  5452  5511 W System.err: java.net.UnknownHostException: Unable to resolve host
        12-26 21:23:02.308  5452  5511 W System.err: 	at java.net.Inet6AddressImpl.lookupHostByName(Inet6AddressImpl.java:147)
        12-26 21:23:02.309  5452  5511 W System.err: Caused by: android.system.GaiException: EAI_NODATA
        --------- switch to events
        12-26 21:23:02.336  5452  5452 D ActivityThread: handleResume
        12-26 21:23:02.400  5452  5452 V GraphicsEnvironment: verbose line
        12-26 21:23:02.500  5452  5452 F libc    : Fatal signal 11
    """.trimIndent()

    @Test
    fun detectsLogcatDumpWithTxtExtension() {
        assertTrue(SyslogParser.looksLikeLogcat(dump))
        assertEquals("syslog", FormatDetector.detect("bugreport.txt", "text/plain", dump).format.id)
        assertEquals("syslog", FormatDetector.detect(null, null, dump).format.id)
    }

    @Test
    fun keepsPlainProseAsText() {
        val prose = "Dies ist ein normaler Absatz.\nNoch ein Satz ohne Zeitstempel.\nUnd ein dritter Satz."
        assertFalse(SyslogParser.looksLikeLogcat(prose))
        assertEquals("txt", FormatDetector.detect("notiz.txt", "text/plain", prose).format.id)
    }

    @Test
    fun parsesThreadtimeFields() {
        val entries = SyslogParser.parse(dump)
        val zygote = entries.first { it.tag == "Zygote" }
        assertEquals("12-26 21:23:01.732", zygote.timestamp)
        assertEquals("5452", zygote.pid)
        assertEquals("5452", zygote.tid)
        assertEquals(LogSeverity.INFO, zygote.severity)
        assertEquals("Process 5452 created for com.example.app", zygote.message)

        val error = entries.first { it.tag == "OptimoveSDK" }
        assertEquals("5512", error.tid)
        assertEquals(LogSeverity.ERROR, error.severity)
        assertEquals("Failed to get remote configuration", error.message)

        assertEquals(LogSeverity.WARN, entries.first { it.tag == "System.err" }.severity)
        assertEquals(LogSeverity.DEBUG, entries.first { it.tag == "ActivityThread" }.severity)
        assertEquals(LogSeverity.DEBUG, entries.first { it.tag == "GraphicsEnvironment" }.severity)
        assertEquals(LogSeverity.ERROR, entries.first { it.tag == "libc" }.severity)
    }

    @Test
    fun marksHeaderAndDividerLinesAsMeta() {
        val entries = SyslogParser.parse(dump)
        val meta = entries.filter { it.isMeta }.map { it.message }
        assertTrue(meta.contains("type: logcat"))
        assertTrue(meta.contains("--------- beginning of main"))
        assertTrue(meta.contains("--------- switch to events"))
        assertTrue(entries.filter { it.isMeta }.all { it.severity == LogSeverity.OTHER })
    }

    @Test
    fun attachesUnprefixedStackTraceLines() {
        val text = """
            12-26 21:23:02.308  5452  5511 E AndroidRuntime: FATAL EXCEPTION: main
            java.lang.IllegalStateException: boom
            	at com.example.Main.run(Main.kt:10)
            Caused by: java.io.IOException: disk
            12-26 21:23:02.400  5452  5452 I ActivityThread: recovered
        """.trimIndent()
        val entries = SyslogParser.parse(text)
        assertEquals(2, entries.size)
        assertEquals(LogSeverity.ERROR, entries[0].severity)
        assertEquals(3, entries[0].continuation.size)
        assertEquals(LogSeverity.INFO, entries[1].severity)
    }

    @Test
    fun parsesLongTagWithoutSeparator() {
        val line = "12-26 21:23:02.257  5452  5512 E OptimoveSDK-r8-map-id-abc/cFailed to get remote configuration"
        val entry = SyslogParser.parse(line).single()
        assertEquals("OptimoveSDK-r8-map-id-abc/cFailed", entry.tag)
        assertEquals("to get remote configuration", entry.message)
        assertEquals(LogSeverity.ERROR, entry.severity)
    }

    @Test
    fun parsesTimeAndBriefFormats() {
        val time = SyslogParser.parse("12-26 21:23:02.308 W/System.err( 5511): something failed").single()
        assertEquals("System.err", time.tag)
        assertEquals("5511", time.pid)
        assertEquals(LogSeverity.WARN, time.severity)
        assertEquals("something failed", time.message)

        val brief = SyslogParser.parse("I/Zygote  ( 5452): Process created").single()
        assertEquals("Zygote", brief.tag)
        assertEquals("5452", brief.pid)
        assertEquals(LogSeverity.INFO, brief.severity)
        assertNull(brief.timestamp)
    }
}
