package com.quickin.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * [ListingCardPrice] — the figure a listing card prints as "From X / night". Mirror of the web's
 * `test/unit/card-price.test.mjs` and iOS `Tests/ListingCardPriceTests`.
 *
 * Plain JVM, no emulator: `./gradlew testDebugUnitTest`.
 */
class ListingCardPriceTest {
    @Test fun lowestNightWinsOverTheBaseRate() =
        assertEquals(3300.0, ListingCardPrice.value(3300.0, 5500.0), 0.0)

    @Test fun noFromPriceFallsBackToTheBaseRate() =
        assertEquals(5500.0, ListingCardPrice.value(null, 5500.0), 0.0)

    @Test fun junkFromPriceIsNotAPrice() {
        assertEquals(5500.0, ListingCardPrice.value(0.0, 5500.0), 0.0)
        assertEquals(5500.0, ListingCardPrice.value(Double.NaN, 5500.0), 0.0)
    }

    @Test fun parseDropsAbsentAndJunk() {
        assertNull(ListingCardPrice.parse(Double.NaN)) // optDouble's "missing"
        assertNull(ListingCardPrice.parse(0.0))
        assertNull(ListingCardPrice.parse(-1.0))
        assertEquals(3300.0, ListingCardPrice.parse(3300.0)!!, 0.0)
    }
    // parseListing itself isn't exercised here: org.json is an unmocked stub on the plain JVM.
}
