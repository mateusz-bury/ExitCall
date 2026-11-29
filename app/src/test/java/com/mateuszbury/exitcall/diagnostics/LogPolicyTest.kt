package com.mateuszbury.exitcall.diagnostics

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LogPolicyTest {

    @Test
    fun releaseBuildDropsDebugAndInfo() {
        assertFalse(LogPolicy.isEnabled(LogLevel.DEBUG, debugBuild = false))
        assertFalse(LogPolicy.isEnabled(LogLevel.INFO, debugBuild = false))
    }

    @Test
    fun releaseBuildKeepsWarningsAndErrors() {
        assertTrue(LogPolicy.isEnabled(LogLevel.WARN, debugBuild = false))
        assertTrue(LogPolicy.isEnabled(LogLevel.ERROR, debugBuild = false))
    }

    @Test
    fun debugBuildKeepsEveryLevel() {
        LogLevel.entries.forEach { level ->
            assertTrue("$level must be logged in debug builds", LogPolicy.isEnabled(level, debugBuild = true))
        }
    }
}
