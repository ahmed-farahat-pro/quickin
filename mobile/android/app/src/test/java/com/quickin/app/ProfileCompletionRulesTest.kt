package com.quickin.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Kotlin mirror of the backend's test/unit/profile-completion-core.test.mjs (client half). */
class ProfileCompletionRulesTest {

    @Test
    fun `an older backend reads as complete`() {
        val p = ProfileCompletion.from(null, null)
        assertTrue(p.complete)
        assertFalse(p.needsCompletion)
        assertTrue(p.missing.isEmpty())
    }

    @Test
    fun `missing comes back in form order with unknown names dropped`() {
        val p = ProfileCompletion.from(false, listOf("payout", "weird", "phone", "full_name"))
        assertTrue(p.needsCompletion)
        assertEquals(listOf(ProfileField.FULL_NAME, ProfileField.PHONE, ProfileField.PAYOUT), p.missing)
        assertTrue(p.wants(ProfileField.PHONE))
        assertFalse(p.wants(ProfileField.ID_DOCUMENT))
    }

    @Test
    fun `the cache round-trips through a csv`() {
        val p = ProfileCompletion.from(false, listOf("id_document", "full_name"))
        assertEquals(p, ProfileCompletion.fromCsv(false, p.missingCsv()))
        assertEquals(ProfileCompletion(), ProfileCompletion.fromCsv(true, null))
    }

    @Test
    fun `the 403 is recognised by code only`() {
        assertTrue(ProfileIncompleteBlock.matches(403, "profile_incomplete"))
        assertFalse(ProfileIncompleteBlock.matches(400, "profile_incomplete"))
        assertFalse(ProfileIncompleteBlock.matches(403, "identity_incomplete"))
    }

    @Test
    fun `the Google identity flow wins over the profile one`() {
        val incomplete = ProfileCompletion(false, listOf(ProfileField.PHONE))
        assertEquals(CompletionScreen.ACCOUNT, CompletionScreen.owed(true, incomplete))
        assertEquals(CompletionScreen.PROFILE, CompletionScreen.owed(false, incomplete))
        assertNull(CompletionScreen.owed(false, ProfileCompletion()))
    }
}
