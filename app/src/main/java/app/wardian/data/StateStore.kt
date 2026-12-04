package app.wardian.data

import android.util.Log
import androidx.core.util.AtomicFile
import app.wardian.core.GameState
import app.wardian.core.Save
import java.io.File

/**
 * Keeps the game in one file in the app's private storage. AtomicFile writes to a side file and
 * renames it, so a crash mid-write leaves the previous save intact.
 */
class StateStore(dir: File) {
    private val file = AtomicFile(File(dir, "wardian.json"))

    /** Null on a first run. A file that cannot be read is kept aside, never overwritten. */
    fun load(): GameState? {
        if (!file.baseFile.exists()) return null
        return try {
            Save.decode(file.readFully().decodeToString())
        } catch (e: Exception) {
            Log.e("Wardian", "Save file unreadable, keeping a copy", e)
            file.baseFile.copyTo(File(file.baseFile.parentFile, "wardian.unreadable-${System.currentTimeMillis()}.json"))
            null
        }
    }

    fun save(state: GameState) {
        val out = file.startWrite()
        try {
            out.write(Save.encode(state).encodeToByteArray())
            file.finishWrite(out)
        } catch (e: Exception) {
            file.failWrite(out)
            throw e
        }
    }
}
