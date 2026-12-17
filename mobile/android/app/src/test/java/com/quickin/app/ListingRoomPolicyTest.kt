package com.quickin.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Mirrors the backend's test/unit/listing-room-policy.test.mjs. */
class ListingRoomPolicyTest {
    @Test fun roomMatchesAnyCasing() {
        assertTrue(ListingRoomPolicy.isRoom("Room"))
        assertTrue(ListingRoomPolicy.isRoom(" ROOM "))
        assertFalse(ListingRoomPolicy.isRoom("Rooms"))
        assertFalse(ListingRoomPolicy.isRoom("Apartment"))
        assertFalse(ListingRoomPolicy.isRoom(null))
    }

    @Test fun roomHasExactlyOneBedroom() {
        assertEquals(1, ListingCapacityPolicy.maxBedrooms("Room"))
    }

    @Test fun readsTheBathroomAnswer() {
        assertEquals(ListingRoomPolicy.Bathroom.PRIVATE, ListingRoomPolicy.bathroom(listOf("Wifi", "Private bathroom")))
        assertEquals(ListingRoomPolicy.Bathroom.SHARED, ListingRoomPolicy.bathroom(listOf("shared  BATHROOM")))
        assertNull(ListingRoomPolicy.bathroom(listOf("Wifi")))
        assertNull(ListingRoomPolicy.bathroom(listOf("Private bathroom", "Shared bathroom")))
    }

    @Test fun replacingKeepsOtherAmenitiesInOrder() {
        assertEquals(
            listOf("Wifi", "Pool", "Private bathroom"),
            ListingRoomPolicy.with(ListingRoomPolicy.Bathroom.PRIVATE, listOf("Wifi", "Shared bathroom", "Pool"))
        )
        assertEquals(listOf("Wifi"), ListingRoomPolicy.with(null, listOf("Wifi", "private bathroom")))
    }

    @Test fun normalizesForTheType() {
        assertEquals(listOf("Wifi"), ListingRoomPolicy.normalized(listOf("Wifi", "Shared bathroom"), "Apartment"))
        assertEquals(listOf("Wifi", "Private bathroom"), ListingRoomPolicy.normalized(listOf("Wifi", "private BATHROOM"), "Room"))
    }

    @Test fun roomMustAnswer() {
        assertTrue(ListingRoomPolicy.needsBathroom("Room", listOf("Wifi")))
        assertFalse(ListingRoomPolicy.needsBathroom("Room", listOf("Shared bathroom")))
        assertFalse(ListingRoomPolicy.needsBathroom("Villa", emptyList()))
    }
}
