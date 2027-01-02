package com.sxsbsxs.videodownloader.ui

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppVersionComparisonTest {
    @Test fun debugBuildIsNeverTreatedAsOlder() {
        assertFalse(isNewerAppVersion("v2027.1.2.4", "0.2.0-debug"))
    }

    @Test fun placeholderDefaultVersionIsNeverTreatedAsOlder() {
        assertFalse(isNewerAppVersion("v2027.1.2.4", "0.2.0"))
    }

    @Test fun newerReleaseTagIsDetected() {
        assertTrue(isNewerAppVersion("v2027.1.2.4", "2027.1.2.3"))
        assertFalse(isNewerAppVersion("v2027.1.2.3", "2027.1.2.3"))
        assertFalse(isNewerAppVersion("v2027.1.2.2", "2027.1.2.3"))
    }
}
