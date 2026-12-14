package org.medhatk.vela.core.audio

/**
 * Complete 25-event UI sound catalog with exact cooldown guards and target playback peaks
 * matching the Phase 0 audio contract. All cues are synthesized in pure Kotlin PCM.
 */
enum class VelaSoundId(
    val targetPeak: Float,
    val cooldownMs: Long = 0L,
) {
    MOVE(0.68f, cooldownMs = 25L),
    TILE(0.76f, cooldownMs = 25L),
    BUMPER(0.66f),
    SWIPE(0.68f),
    SELECT(0.74f),
    BACK(0.62f),
    TOGGLE(0.76f),
    TOGGLE_OFF(0.82f),
    SLIDER_UP(0.78f, cooldownMs = 25L),
    SLIDER_DN(0.74f, cooldownMs = 25L),
    OPEN(0.78f),
    CLOSE(0.78f),
    SIDE_IN(0.88f),
    SIDE_OUT(0.88f),
    DETAIL_IN(0.80f),
    DETAIL_OUT(0.80f),
    TYPE(0.74f, cooldownMs = 25L),
    TOAST(0.72f),
    MSG_TOAST(0.74f),
    VOLUME(0.72f, cooldownMs = 90L),
    MUSIC_ACT(0.68f),
    LAUNCH(0.85f),
    ERROR(0.74f),
    BOOT(0.86f),
    CHARGE(0.64f, cooldownMs = 500L),
}
