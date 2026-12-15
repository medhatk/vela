package org.medhatk.vela.emulation

import android.content.Context
import android.util.Log
import org.json.JSONObject
import java.io.File

private const val TAG = "TouchLayoutStorage"

enum class TouchControlSlot(val id: String, val displayLabel: String) {
    LEFT_TRIGGER("left_trigger", "L / L2"),
    RIGHT_TRIGGER("right_trigger", "R / R2"),
    DPAD("dpad", "D-Pad"),
    ANALOG("analog", "Analog"),
    FACE_BUTTONS("face_buttons", "A / B / X / Y"),
    C_BUTTONS("c_buttons", "C-Buttons"),
    META_BAR("meta_bar", "Select / Start"),
    ;

    companion object {
        fun fromId(id: String): TouchControlSlot? = entries.firstOrNull { it.id == id }
    }
}

/**
 * Relative offset (fraction of overlay width/height from the control's default anchor)
 * plus independent scale factor for a single touch control cluster.
 */
data class TouchControlPlacement(
    val offsetXFrac: Float = 0f,
    val offsetYFrac: Float = 0f,
    val scale: Float = 1f,
) {
    fun clamped(): TouchControlPlacement = TouchControlPlacement(
        offsetXFrac = offsetXFrac.coerceIn(-MAX_OFFSET_FRAC, MAX_OFFSET_FRAC),
        offsetYFrac = offsetYFrac.coerceIn(-MAX_OFFSET_FRAC, MAX_OFFSET_FRAC),
        scale = scale.coerceIn(MIN_SCALE, MAX_SCALE),
    )

    companion object {
        const val MIN_SCALE = 0.65f
        const val MAX_SCALE = 1.50f
        const val MAX_OFFSET_FRAC = 0.46f
    }
}

data class ConsoleTouchLayout(
    val placements: Map<TouchControlSlot, TouchControlPlacement> = emptyMap(),
    val opacity: Float = 1f,
) {
    fun placementFor(slot: TouchControlSlot): TouchControlPlacement = placements[slot] ?: TouchControlPlacement()

    fun withDelta(slot: TouchControlSlot, dxFrac: Float, dyFrac: Float): ConsoleTouchLayout {
        val current = placementFor(slot)
        val updated = current.copy(
            offsetXFrac = current.offsetXFrac + dxFrac,
            offsetYFrac = current.offsetYFrac + dyFrac,
        ).clamped()
        return copy(placements = placements + (slot to updated))
    }

    fun withScaleDelta(slot: TouchControlSlot, delta: Float): ConsoleTouchLayout {
        val current = placementFor(slot)
        val updated = current.copy(scale = current.scale + delta).clamped()
        return copy(placements = placements + (slot to updated))
    }

    fun withOpacityDelta(delta: Float): ConsoleTouchLayout =
        copy(opacity = (opacity + delta).coerceIn(MIN_OPACITY, MAX_OPACITY))

    companion object {
        const val MIN_OPACITY = 0.25f
        const val MAX_OPACITY = 1.0f
    }
}

/**
 * Stores per-console custom touch gamepad layouts as lightweight JSON files inside
 * `filesDir/emulation/layouts/<system>.json` without requiring database migrations.
 */
class TouchLayoutStorage(private val context: Context) {

    private val layoutsDir: File
        get() = File(context.filesDir, "emulation/layouts").apply { mkdirs() }

    fun load(systemId: EmulatedSystemId): ConsoleTouchLayout {
        val file = File(layoutsDir, "${systemId.code}.json")
        if (!file.isFile) return ConsoleTouchLayout()
        return runCatching { deserialize(file.readText()) }
            .onFailure { Log.w(TAG, "Failed loading touch layout for ${systemId.code}", it) }
            .getOrDefault(ConsoleTouchLayout())
    }

    fun save(systemId: EmulatedSystemId, layout: ConsoleTouchLayout) {
        val file = File(layoutsDir, "${systemId.code}.json")
        runCatching { file.writeText(serialize(layout)) }
            .onFailure { Log.w(TAG, "Failed saving touch layout for ${systemId.code}", it) }
    }

    fun reset(systemId: EmulatedSystemId) {
        File(layoutsDir, "${systemId.code}.json").delete()
    }

    companion object {
        fun serialize(layout: ConsoleTouchLayout): String {
            val root = JSONObject()
            root.put("opacity", layout.opacity.toDouble())
            val slotsObj = JSONObject()
            layout.placements.forEach { (slot, p) ->
                val clamped = p.clamped()
                slotsObj.put(
                    slot.id,
                    JSONObject()
                        .put("x", clamped.offsetXFrac.toDouble())
                        .put("y", clamped.offsetYFrac.toDouble())
                        .put("s", clamped.scale.toDouble()),
                )
            }
            root.put("slots", slotsObj)
            return root.toString()
        }

        fun deserialize(jsonText: String): ConsoleTouchLayout = runCatching {
            val root = JSONObject(jsonText)
            val opacity = root.optDouble("opacity", 1.0).toFloat()
                .coerceIn(ConsoleTouchLayout.MIN_OPACITY, ConsoleTouchLayout.MAX_OPACITY)
            val slotsObj = root.optJSONObject("slots")
            val placements = buildMap {
                val keys = slotsObj?.keys() ?: return@buildMap
                while (keys.hasNext()) {
                    val key = keys.next()
                    val slot = TouchControlSlot.fromId(key)
                    val item = slotsObj.optJSONObject(key)
                    if (slot != null && item != null) {
                        put(
                            slot,
                            TouchControlPlacement(
                                offsetXFrac = item.optDouble("x", 0.0).toFloat(),
                                offsetYFrac = item.optDouble("y", 0.0).toFloat(),
                                scale = item.optDouble("s", 1.0).toFloat(),
                            ).clamped(),
                        )
                    }
                }
            }
            ConsoleTouchLayout(placements = placements, opacity = opacity)
        }.getOrDefault(ConsoleTouchLayout())
    }
}
