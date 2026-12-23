package app.keepwell.data

import android.util.Log
import androidx.core.util.AtomicFile
import app.keepwell.core.GameState
import app.keepwell.core.Save
import java.io.File

/**
 * Keeps the game in one file in the app's private storage. AtomicFile writes to a side file and
 * renames it, so a crash mid-write leaves the previous save intact.
 *
 * The widget and the reminders read the file with stores of their own while the game may be writing
 * it, and AtomicFile deletes a side file it finds when it reads. So one lock covers them all.
 */
class StateStore(dir: File) {
    private val file = AtomicFile(File(dir, "keepwell.json"))

    /** Null on a first run. A file that cannot be read is kept aside, never overwritten. */
    fun load(): GameState? = synchronized(LOCK) {
        if (!file.baseFile.exists()) return null
        try {
            Save.decode(file.readFully().decodeToString())
        } catch (e: Exception) {
            Log.e("Keepwell", "Save file unreadable, keeping a copy", e)
            file.baseFile.copyTo(File(file.baseFile.parentFile, "keepwell.unreadable-${System.currentTimeMillis()}.json"))
            null
        }
    }

    fun save(state: GameState): Unit = synchronized(LOCK) {
        val out = file.startWrite()
        try {
            out.write(Save.encode(state).encodeToByteArray())
            file.finishWrite(out)
        } catch (e: Exception) {
            file.failWrite(out)
            throw e
        }
    }

    private companion object {
        val LOCK = Any()
    }
}
