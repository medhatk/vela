package org.medhatk.vela.domain

/**
 * Pure domain representation of a launchable Android activity across user profiles.
 */
data class LaunchItem(
    val packageName: String,
    val activityName: String,
    val label: String,
    val userSerialNumber: Long,
    val isWorkProfile: Boolean,
    val isSystemGame: Boolean,
    val firstInstallTimeMillis: Long,
    val emulatedGame: EmulatedGame? = null,
) {
    /** Stable key uniquely identifying an app or emulated game entry across profiles. */
    val key: String
        get() = "$userSerialNumber/$packageName/$activityName"
}
