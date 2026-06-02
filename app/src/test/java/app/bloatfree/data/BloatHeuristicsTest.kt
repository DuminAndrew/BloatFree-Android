package app.bloatfree.data

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit tests for the pure package-classification heuristics.
 *
 * These run on a plain JVM — no Android framework, no Shizuku, no device.
 */
class BloatHeuristicsTest {

    @Test
    fun `known OEM packages are flagged as bloat`() {
        val bloat = listOf(
            "com.samsung.android.bixby.agent",
            "com.miui.analytics",
            "com.facebook.katana",
            "com.google.android.apps.tachyon",
            "com.xiaomi.mipicks",
        )
        bloat.forEach { pkg ->
            assertTrue("$pkg should be classified as bloat", BloatHeuristics.isBloat(pkg))
        }
    }

    @Test
    fun `ordinary user apps are not bloat`() {
        val safe = listOf(
            "com.example.myapp",
            "org.mozilla.firefox",
            "com.spotify.music",
            "net.osmand",
        )
        safe.forEach { pkg ->
            assertFalse("$pkg should not be bloat", BloatHeuristics.isBloat(pkg))
        }
    }

    @Test
    fun `prefix matching is case-insensitive`() {
        assertTrue(BloatHeuristics.isBloat("COM.MIUI.ANALYTICS"))
        assertTrue(BloatHeuristics.isProtected("COM.ANDROID.SYSTEMUI"))
    }

    @Test
    fun `critical system packages are protected`() {
        val critical = listOf(
            "com.android.systemui",
            "com.android.settings",
            "com.android.phone",
            "com.android.providers.contacts",
            "com.google.android.gms",
            "android",
        )
        critical.forEach { pkg ->
            assertTrue("$pkg should be protected", BloatHeuristics.isProtected(pkg))
        }
    }

    @Test
    fun `the app itself and Shizuku are protected`() {
        assertTrue(BloatHeuristics.isProtected("app.bloatfree"))
        assertTrue(BloatHeuristics.isProtected("moe.shizuku.privileged.api"))
        assertTrue(BloatHeuristics.isProtected("rikka.shizuku"))
    }

    @Test
    fun `protection wins so a protected package is never reported as bloat`() {
        // com.google.android.gms is on the protected list; even though Google
        // packages may look like add-ons, protection must win.
        assertTrue(BloatHeuristics.isProtected("com.google.android.gms"))
        assertFalse(BloatHeuristics.isBloat("com.google.android.gms"))
    }

    @Test
    fun `non-protected ordinary apps are not protected`() {
        assertFalse(BloatHeuristics.isProtected("com.example.myapp"))
        assertFalse(BloatHeuristics.isProtected("org.mozilla.firefox"))
    }

    @Test
    fun `prefix lists contain no blank entries`() {
        assertTrue(BloatHeuristics.bloatPrefixes.none { it.isBlank() })
        assertTrue(BloatHeuristics.protectedPrefixes.none { it.isBlank() })
    }
}
