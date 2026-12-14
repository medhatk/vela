package org.medhatk.vela.emulation

import android.content.Context
import java.io.File

/**
 * Manages per-game SRAM memory cards and Save State slots inside app-private storage.
 */
class EmulatorSaveStorage(private val context: Context) {

    val savesDirectory: File
        get() = File(context.filesDir, "emulation/saves").apply { mkdirs() }

    private val statesDirectory: File
        get() = File(context.filesDir, "emulation/states").apply { mkdirs() }

    fun sramFile(gameId: String): File = File(savesDirectory, "${sanitize(gameId)}.srm")

    fun saveStateFile(gameId: String, slot: Int): File = File(statesDirectory, "${sanitize(gameId)}_slot$slot.state")

    fun loadSram(gameId: String): ByteArray? = sramFile(gameId).takeIf { it.isFile }?.readBytes()

    fun writeSram(gameId: String, data: ByteArray) {
        if (data.isNotEmpty()) sramFile(gameId).writeBytes(data)
    }

    fun writeState(gameId: String, slot: Int, data: ByteArray): Boolean {
        if (data.isEmpty()) return false
        saveStateFile(gameId, slot).writeBytes(data)
        return true
    }

    fun loadState(gameId: String, slot: Int): ByteArray? = saveStateFile(gameId, slot).takeIf { it.isFile }?.readBytes()

    fun hasState(gameId: String, slot: Int): Boolean = saveStateFile(gameId, slot).isFile

    private fun sanitize(raw: String): String = raw.replace(Regex("[^a-zA-Z0-9._-]"), "_")
}
