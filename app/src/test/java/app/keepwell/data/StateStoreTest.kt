package app.keepwell.data

import app.keepwell.core.Onboarding
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.concurrent.thread

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class StateStoreTest {
    @get:Rule val dir = TemporaryFolder()

    /** The widget and the reminders read the save with stores of their own while the game writes it. */
    @Test fun aReadDuringASaveLosesNothing() {
        val game = StateStore(dir.root)
        val s = Onboarding.start()
        game.save(s)
        val done = AtomicBoolean(false)
        val readers = List(2) { thread { while (!done.get()) StateStore(dir.root).load() } }
        try {
            for (n in 1..40) {
                game.save(s.copy(deeds = n))
                assertEquals("save $n", n, StateStore(dir.root).load()?.deeds)
            }
        } finally {
            done.set(true)
            readers.forEach { it.join() }
        }
    }
}
