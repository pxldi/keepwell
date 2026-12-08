package app.keepwell.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WhatsNewTest {
    private val table = listOf(
        Release(14, "0.11", "First", listOf("A")),
        Release(16, "0.12", "Second", listOf("B")),
    )

    @Test fun anOldSaveSeesTheCardOfItsUpdate() {
        val old = Save.decode(Save.encode(GameState()))
        assertEquals(0, old.newsSeen)
        assertEquals("First", WhatsNew.due(old, 14, table)?.title)
    }

    @Test fun theCardShowsOnce() {
        val read = WhatsNew.seen(GameState(), 14)
        assertNull(WhatsNew.due(read, 14, table))
        assertNull(WhatsNew.due(Save.decode(Save.encode(read)), 14, table))
    }

    @Test fun aSkippedUpdateShowsOnlyTheNewestCard() {
        assertEquals("Second", WhatsNew.due(GameState(), 16, table)?.title)
        assertEquals("Second", WhatsNew.due(GameState(newsSeen = 14), 17, table)?.title)
    }

    @Test fun aReleaseNewerThanTheAppNeverShows() {
        assertNull(WhatsNew.due(GameState(newsSeen = 13), 13, table))
        assertEquals("First", WhatsNew.due(GameState(newsSeen = 13), 15, table)?.title)
    }

    @Test fun anUpdateWithoutACardShowsNothing() {
        assertNull(WhatsNew.due(GameState(newsSeen = 16), 18, table))
    }

    @Test fun readingNeverGoesBack() {
        assertEquals(16, WhatsNew.seen(GameState(newsSeen = 16), 14).newsSeen)
    }
}
