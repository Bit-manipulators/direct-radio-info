package com.directradioinfo.bitmanipulators.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VersionComparatorTest {

    @Test
    fun normalizeStripsPrefixAndWhitespace() {
        assertEquals("1.2.3", VersionComparator.normalize("  v1.2.3 "))
        assertEquals("2.0.0", VersionComparator.normalize("V2.0.0"))
        assertEquals("1.0.0", VersionComparator.normalize("1.0.0"))
    }

    @Test
    fun detectsNewerVersions() {
        assertTrue(VersionComparator.isNewerVersion("v1.0.1", "1.0.0"))
        assertTrue(VersionComparator.isNewerVersion("v1.1.0", "1.0.9"))
        assertTrue(VersionComparator.isNewerVersion("v2.0.0", "1.99.99"))
        assertTrue(VersionComparator.isNewerVersion("v1.10.0", "1.2.0"))
        assertTrue(VersionComparator.isNewerVersion("1.0.0.1", "1.0.0"))
    }

    @Test
    fun ignoresSameOrOlderVersions() {
        assertFalse(VersionComparator.isNewerVersion("v1.0.0", "1.0.0"))
        assertFalse(VersionComparator.isNewerVersion("1.0.0", "1.0.1"))
        assertFalse(VersionComparator.isNewerVersion("v0.9.9", "1.0.0"))
        assertFalse(VersionComparator.isNewerVersion("", "1.0.0"))
    }

    @Test
    fun handlesPreReleaseComparison() {
        assertTrue(VersionComparator.isNewerVersion("v1.2.0", "1.2.0-beta1"))
        assertFalse(VersionComparator.isNewerVersion("v1.2.0-beta1", "1.2.0"))
    }
}
