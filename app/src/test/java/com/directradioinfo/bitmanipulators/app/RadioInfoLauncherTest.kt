package com.directradioinfo.bitmanipulators.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RadioInfoLauncherTest {

    @Test
    fun primaryTargetsStartWithModernAndLegacyRadioInfo() {
        val targets = RadioInfoLauncher.DEFAULT_TARGETS
        assertTrue(targets.size >= 4)
        assertEquals("com.android.phone", targets[0].packageName)
        assertEquals("com.android.phone.settings.RadioInfo", targets[0].className)
        assertEquals("com.android.settings", targets[1].packageName)
        assertEquals("com.android.settings.RadioInfo", targets[1].className)
    }
}
