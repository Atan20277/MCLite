package com.atan.mclite.core

import org.junit.Assert.assertEquals
import org.junit.Test

class AppInfoTest {
    @Test
    fun bootstrapStatus_isStable() {
        assertEquals("BOOTSTRAP_OK", AppInfo.bootstrapStatus())
    }

    @Test
    fun defaultLanguage_isEnglish() {
        assertEquals("en", AppInfo.DEFAULT_LANGUAGE)
    }
}
