package app.bloatfree.ui

import app.bloatfree.data.AppPackage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit tests for the pure search + filter reduction used to derive
 * [MainUiState.visiblePackages]. No Android framework needed.
 */
class PackageListFilterTest {

    private fun pkg(
        packageName: String,
        label: String = packageName,
        isSystem: Boolean = false,
        isBloat: Boolean = false,
        isProtected: Boolean = false,
    ) = AppPackage(
        packageName = packageName,
        label = label,
        isSystem = isSystem,
        isEnabled = true,
        isBloat = isBloat,
        isProtected = isProtected,
    )

    private val sample = listOf(
        pkg("com.android.systemui", label = "System UI", isSystem = true, isProtected = true),
        pkg("com.miui.analytics", label = "MIUI Analytics", isSystem = true, isBloat = true),
        pkg("org.mozilla.firefox", label = "Firefox", isSystem = false),
        pkg("com.example.game", label = "My Game", isSystem = false, isBloat = true),
    )

    @Test
    fun `ALL filter with empty query returns everything in input order`() {
        val result = PackageListFilter.visible(sample, PackageFilter.ALL, "")
        assertEquals(sample, result)
    }

    @Test
    fun `SYSTEM filter returns only system packages`() {
        val result = PackageListFilter.visible(sample, PackageFilter.SYSTEM, "")
        assertEquals(2, result.size)
        assertTrue(result.all { it.isSystem })
    }

    @Test
    fun `USER filter returns only non-system packages`() {
        val result = PackageListFilter.visible(sample, PackageFilter.USER, "")
        assertEquals(2, result.size)
        assertTrue(result.none { it.isSystem })
    }

    @Test
    fun `BLOAT filter returns only bloat-flagged packages`() {
        val result = PackageListFilter.visible(sample, PackageFilter.BLOAT, "")
        assertEquals(2, result.size)
        assertTrue(result.all { it.isBloat })
    }

    @Test
    fun `query matches against label case-insensitively`() {
        val result = PackageListFilter.visible(sample, PackageFilter.ALL, "FIRE")
        assertEquals(1, result.size)
        assertEquals("org.mozilla.firefox", result.single().packageName)
    }

    @Test
    fun `query matches against package name`() {
        val result = PackageListFilter.visible(sample, PackageFilter.ALL, "miui")
        assertEquals(1, result.size)
        assertEquals("com.miui.analytics", result.single().packageName)
    }

    @Test
    fun `whitespace-only query behaves like an empty query`() {
        val result = PackageListFilter.visible(sample, PackageFilter.ALL, "   ")
        assertEquals(sample.size, result.size)
    }

    @Test
    fun `filter and query are combined with AND`() {
        // BLOAT + "game" should match only the user game, not MIUI analytics.
        val result = PackageListFilter.visible(sample, PackageFilter.BLOAT, "game")
        assertEquals(1, result.size)
        assertEquals("com.example.game", result.single().packageName)
    }

    @Test
    fun `no matches yields an empty list`() {
        val result = PackageListFilter.visible(sample, PackageFilter.ALL, "doesnotexist")
        assertTrue(result.isEmpty())
    }

    @Test
    fun `matchesQuery requires a pre-normalized query`() {
        val firefox = sample[2]
        assertTrue(PackageListFilter.matchesQuery(firefox, "firefox"))
        assertFalse(PackageListFilter.matchesQuery(firefox, "chrome"))
    }
}
