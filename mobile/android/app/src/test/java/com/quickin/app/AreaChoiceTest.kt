package com.quickin.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The Kotlin mirror of the backend's `checkAreaName` (src/lib/local/area-core.ts). A change to the
 * length cap, the letter floor, the reserved words or the ORDER of the checks belongs in both.
 */
class AreaChoiceTest {

    private val curated = listOf("North Coast", "Dahab", "Cairo")

    @Test
    fun `blank and invisible-only are required`() {
        assertEquals(AreaChoice.Problem.REQUIRED, AreaChoice.check(null))
        assertEquals(AreaChoice.Problem.REQUIRED, AreaChoice.check(""))
        assertEquals(AreaChoice.Problem.REQUIRED, AreaChoice.check("   \n"))
        assertEquals(AreaChoice.Problem.REQUIRED, AreaChoice.check("​﻿"))
    }

    @Test
    fun `no letters is letters, checked before tooShort`() {
        assertEquals(AreaChoice.Problem.LETTERS, AreaChoice.check("@@@@"))
        assertEquals(AreaChoice.Problem.LETTERS, AreaChoice.check("12345"))
        assertEquals(AreaChoice.Problem.LETTERS, AreaChoice.check("@"))
        assertEquals(AreaChoice.Problem.TOO_SHORT, AreaChoice.check("A5"))
        assertEquals(AreaChoice.Problem.TOO_SHORT, AreaChoice.check("س"))
    }

    @Test
    fun `the catch-all names are reserved in any casing or script`() {
        assertEquals(AreaChoice.Problem.RESERVED, AreaChoice.check("Other"))
        assertEquals(AreaChoice.Problem.RESERVED, AreaChoice.check(" OTHERS "))
        assertEquals(AreaChoice.Problem.RESERVED, AreaChoice.check("other."))
        assertEquals(AreaChoice.Problem.RESERVED, AreaChoice.check("أخرى"))
        assertEquals(AreaChoice.Problem.RESERVED, AreaChoice.check("اخري"))
        assertNull(AreaChoice.check("Other side"))
    }

    @Test
    fun `real place names in any script pass`() {
        assertNull(AreaChoice.check("Siwa"))
        assertNull(AreaChoice.check("Marsa Alam"))
        assertNull(AreaChoice.check("سيوة"))
        assertNull(AreaChoice.check("Fayoum 2"))
        assertTrue(AreaChoice.isValidName("Luxor"))
        assertFalse(AreaChoice.isValidName("@@"))
    }

    @Test
    fun `normalize collapses whitespace, strips invisibles and caps at 60`() {
        assertEquals("Marsa Alam", AreaChoice.normalizeName("  Marsa ​  Alam \n"))
        assertNull(AreaChoice.normalizeName("   "))
        assertEquals(AreaChoice.MAX_NAME_LENGTH, AreaChoice.normalizeName("a".repeat(200))!!.length)
        assertEquals(60, AreaChoice.MAX_NAME_LENGTH)
        assertEquals(2, AreaChoice.MIN_NAME_LETTERS)
    }

    @Test
    fun `resolve sends the chip or the cleaned typed name`() {
        assertEquals("Dahab", AreaChoice.resolve("Dahab", "ignored"))
        assertEquals("Siwa", AreaChoice.resolve(AreaChoice.OTHER, "  Siwa "))
        assertNull(AreaChoice.resolve(AreaChoice.OTHER, ""))
        assertNull(AreaChoice.resolve(AreaChoice.OTHER, "other"))
        assertNull(AreaChoice.resolve(null, "Siwa"))
    }

    @Test
    fun `blocker only speaks for Other`() {
        assertNull(AreaChoice.blocker("Dahab", ""))
        assertNull(AreaChoice.blocker(null, ""))
        assertEquals(AreaChoice.Problem.REQUIRED, AreaChoice.blocker(AreaChoice.OTHER, " "))
        assertNull(AreaChoice.blocker(AreaChoice.OTHER, "Siwa"))
    }

    @Test
    fun `seed preselects Other with the text for a non-curated region`() {
        assertEquals("North Coast" to "", AreaChoice.seed("north coast", curated))
        assertEquals(AreaChoice.OTHER to "Siwa", AreaChoice.seed(" Siwa ", curated))
        assertEquals(null to "", AreaChoice.seed(null, curated))
        assertEquals(null to "", AreaChoice.seed("  ", curated))
        assertTrue(AreaChoice.isCurated("cairo", curated))
        assertFalse(AreaChoice.isCurated("Siwa", curated))
    }
}
