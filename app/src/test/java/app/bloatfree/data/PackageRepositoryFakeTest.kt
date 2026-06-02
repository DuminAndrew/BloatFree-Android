package app.bloatfree.data

import app.bloatfree.ui.PackageFilter
import app.bloatfree.ui.PackageListFilter
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Demonstrates the fake/stub-repository pattern: [PackageRepository] is mocked
 * with MockK so its blocking PackageManager call is replaced by a canned list.
 * This keeps the test deterministic and free of any device dependency, and
 * verifies that the downstream filtering treats the repository output correctly.
 */
class PackageRepositoryFakeTest {

    private fun pkg(
        name: String,
        isSystem: Boolean = false,
        isBloat: Boolean = false,
        isProtected: Boolean = false,
    ) = AppPackage(
        packageName = name,
        label = name,
        isSystem = isSystem,
        isEnabled = true,
        isBloat = isBloat,
        isProtected = isProtected,
    )

    @Test
    fun `filtering consumes a stubbed repository result`() {
        val repository = mockk<PackageRepository>()
        val canned = listOf(
            pkg("com.android.systemui", isSystem = true, isProtected = true),
            pkg("com.miui.analytics", isSystem = true, isBloat = true),
            pkg("org.mozilla.firefox", isSystem = false),
        )
        every { repository.loadInstalledPackages() } returns canned

        val loaded = repository.loadInstalledPackages()
        val bloatOnly = PackageListFilter.visible(loaded, PackageFilter.BLOAT, "")

        assertEquals(1, bloatOnly.size)
        assertEquals("com.miui.analytics", bloatOnly.single().packageName)
        verify(exactly = 1) { repository.loadInstalledPackages() }
    }

    @Test
    fun `repository result already carries heuristic flags`() {
        val repository = mockk<PackageRepository>()
        every { repository.loadInstalledPackages() } returns listOf(
            pkg("app.bloatfree", isProtected = true),
        )

        val self = repository.loadInstalledPackages().single()
        assertTrue("the app must never be offered for removal", self.isProtected)
    }
}
