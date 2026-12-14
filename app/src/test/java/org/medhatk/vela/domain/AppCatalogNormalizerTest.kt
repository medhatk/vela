package org.medhatk.vela.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class AppCatalogNormalizerTest {

    @Test
    fun normalize_excludesSelfPackageAndDeduplicatesWithinProfile() {
        val self = launchItem(packageName = "org.medhatk.vela", label = "Vela")
        val browser = launchItem(packageName = "org.example.browser", label = "Browser")
        val duplicateBrowser = launchItem(packageName = "org.example.browser", label = "Browser")

        val normalized = AppCatalogNormalizer.normalize(
            items = listOf(self, browser, duplicateBrowser),
            excludedPackageName = "org.medhatk.vela",
        )

        assertEquals(listOf(browser), normalized)
    }

    @Test
    fun normalize_preservesPersonalAndWorkProfileCopiesOfSamePackage() {
        val personal = launchItem(
            packageName = "org.example.mail",
            label = "Mail",
            userSerialNumber = 0L,
            isWorkProfile = false,
        )
        val work = launchItem(
            packageName = "org.example.mail",
            label = "Mail",
            userSerialNumber = 10L,
            isWorkProfile = true,
        )

        val normalized = AppCatalogNormalizer.normalize(
            items = listOf(work, personal),
            excludedPackageName = "org.medhatk.vela",
        )

        assertEquals(listOf(personal, work), normalized)
    }

    @Test
    fun normalize_sortsCaseInsensitivelyAndFallsBackToPackageNameWhenBlank() {
        val zebra = launchItem(packageName = "org.example.z", label = "zebra")
        val alpha = launchItem(packageName = "org.example.a", label = "  Alpha  ")
        val blankLabel = launchItem(packageName = "com.blank.app", label = "   ")

        val normalized = AppCatalogNormalizer.normalize(
            items = listOf(zebra, blankLabel, alpha),
            excludedPackageName = "org.medhatk.vela",
        )

        assertEquals(
            listOf("Alpha", "com.blank.app", "zebra"),
            normalized.map { it.label },
        )
    }

    private fun launchItem(
        packageName: String,
        label: String,
        activityName: String = "$packageName.MainActivity",
        userSerialNumber: Long = 0L,
        isWorkProfile: Boolean = false,
    ): LaunchItem = LaunchItem(
        packageName = packageName,
        activityName = activityName,
        label = label,
        userSerialNumber = userSerialNumber,
        isWorkProfile = isWorkProfile,
        isSystemGame = false,
        firstInstallTimeMillis = 1_000L,
    )
}
