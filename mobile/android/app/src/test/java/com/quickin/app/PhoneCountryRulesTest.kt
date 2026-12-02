package com.quickin.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

/**
 * Unit tests for [PhoneCountryRules] — the Kotlin twin of the web's phone-country-core
 * (quickin-frontend test/unit/phone-country-core.test.mjs). The picker must never change what is
 * stored: [PhoneCountryRules.join] has to normalize, through [PhoneRules], to the same value a
 * fully typed number would. Pure JVM — `./gradlew :app:testDebugUnitTest`.
 */
class PhoneCountryRulesTest {
    private val r = PhoneCountryRules

    @Test
    fun `the list covers the world, once per country`() {
        assertTrue(r.COUNTRIES.size >= 230)
        assertEquals(r.COUNTRIES.size, r.COUNTRIES.map { it.iso }.toSet().size)
        r.COUNTRIES.forEach {
            assertTrue(it.iso, it.iso.matches(Regex("[A-Z]{2}")))
            assertTrue(it.dial, it.dial.matches(Regex("[1-9]\\d{0,3}")))
        }
    }

    @Test
    fun `Egypt is the default and the neighbours have the right codes`() {
        assertEquals("EG", PhoneCountryRules.DEFAULT_ISO)
        mapOf("EG" to "20", "SA" to "966", "AE" to "971", "KW" to "965", "GB" to "44", "US" to "1", "MA" to "212")
            .forEach { (iso, dial) -> assertEquals(iso, dial, r.country(iso)?.dial) }
        assertEquals("🇪🇬", r.flag("EG"))
    }

    @Test
    fun `an Egyptian mobile stores exactly as before, with or without the trunk 0`() {
        for (national in listOf("1012345678", "01012345678", "10 1234 5678", "١٠١٢٣٤٥٦٧٨")) {
            assertEquals(national, "01012345678", PhoneRules.normalize(r.join("EG", national)))
        }
    }

    @Test
    fun `a number abroad keeps its country code`() {
        assertEquals("+966 501234567", r.join("SA", "0501234567"))
        assertEquals("+966501234567", PhoneRules.normalize(r.join("SA", "0501234567")))
        assertEquals("+447700900123", PhoneRules.normalize(r.join("GB", "07700 900123")))
        assertEquals("+39 0612345678", r.join("IT", "06 1234 5678"))
        assertEquals("", r.join("EG", ""))
    }

    @Test
    fun `split reads stored and pasted values back`() {
        assertEquals("EG" to "", r.split(""))
        assertEquals("SA" to "", r.split(null, "SA"))
        assertEquals("EG" to "01012345678", r.split("01012345678"))
        assertEquals("SA" to "501234567", r.split("+966501234567"))
        assertEquals("AE" to "501234567", r.split("00971 50 123 4567"))
        assertEquals("US", r.split("+14165550100").first)
        assertEquals("CA", r.split("+14165550100", "CA").first)
        assertEquals("AG", r.split("+12685551234").first)
        assertEquals("MA", r.matchDialPrefix("212612345678")?.first?.iso)
        for (v in listOf("+966501234567", "+447700900123", "+12025550100")) {
            val (iso, national) = r.split(v)
            assertEquals(v, PhoneRules.normalize(r.join(iso, national)))
        }
    }

    @Test
    fun `search by name in either language, code or ISO`() {
        val list = listOf(
            PhoneCountryRules.Named(r.country("EG")!!, "مصر", "Egypt"),
            PhoneCountryRules.Named(r.country("AE")!!, "الإمارات العربية المتحدة", "United Arab Emirates"),
            PhoneCountryRules.Named(r.country("GB")!!, "المملكة المتحدة", "United Kingdom"),
            PhoneCountryRules.Named(r.country("US")!!, "الولايات المتحدة", "United States"),
            PhoneCountryRules.Named(r.country("CI")!!, "ساحل العاج", "Côte d'Ivoire"),
            PhoneCountryRules.Named(r.country("SA")!!, "المملكة العربية السعودية", "Saudi Arabia"),
        )
        fun isos(q: String) = r.search(list, q).map { it.country.iso }
        assertEquals(list.size, isos("").size)
        assertEquals(listOf("EG"), isos("egy"))
        assertEquals(listOf("AE"), isos("الامارات"))
        assertEquals(listOf("CI"), isos("cote"))
        assertEquals(listOf("AE", "GB", "US"), isos("united"))
        assertEquals(listOf("SA"), isos("+966"))
        assertEquals(listOf("AE"), isos("97"))
        assertEquals("GB", isos("gb").first())
        assertTrue(isos("zzzz").isEmpty())
        val real = r.named(Locale.ENGLISH)
        assertEquals("EG", real.first().country.iso)
        assertEquals("SA", r.search(real, "saudi").first().country.iso)
    }
}
