package app.keepwell.ui

import app.keepwell.core.Kind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BuildRolesTest {
    @Test fun everyKindButTheHearthIsInOneGroup() {
        val listed = BuildRole.entries.flatMap { it.kinds }
        assertEquals(Kind.entries.filter { it != Kind.Hall }.toSet(), listed.toSet())
        assertEquals("a kind is listed twice", listed.size, listed.toSet().size)
    }

    @Test fun everyKindHasItsOwnIcon() {
        val icons = Kind.entries.map { it.icon }
        assertEquals(icons.size, icons.toSet().size)
    }

    @Test fun taglinesFitTwoLinesOfACard() {
        for (k in Kind.entries) assertTrue("${k.label}: ${k.tagline}", k.tagline.length <= 34)
    }
}
