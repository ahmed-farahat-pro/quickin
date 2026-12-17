package com.quickin.app

/**
 * A host may list ONE private room in a home they share, as the property type "Room"
 * (added 2026-12-16). Hand mirror of the backend's `listing-room-policy.ts` and iOS's
 * `ListingRoomPolicy.swift`:
 *
 *  - a Room has exactly 1 bedroom ([ListingCapacityPolicy]'s table: room 1);
 *  - a Room must say whether its bathroom is private or shared, stored as ONE of two
 *    amenity tags ("Private bathroom" / "Shared bathroom");
 *  - any other type carries neither tag.
 *
 * Pure Kotlin, so `ListingRoomPolicyTest` runs it on the JVM.
 */
object ListingRoomPolicy {
    const val PROPERTY_TYPE = "Room"
    const val PRIVATE_BATHROOM = "Private bathroom"
    const val SHARED_BATHROOM = "Shared bathroom"

    enum class Bathroom { PRIVATE, SHARED }

    private fun fold(s: String?): String =
        (s ?: "").trim().split(Regex("\\s+")).filter { it.isNotEmpty() }.joinToString(" ").lowercase()

    /** True when the property type is a private room (any casing). */
    fun isRoom(propertyType: String?): Boolean = fold(propertyType) == fold(PROPERTY_TYPE)

    /** True when an amenity is one of the two bathroom tags. */
    fun isBathroomTag(amenity: String): Boolean =
        fold(amenity).let { it == fold(PRIVATE_BATHROOM) || it == fold(SHARED_BATHROOM) }

    /** The bathroom the amenities say, or null for neither — or both. */
    fun bathroom(amenities: Collection<String>): Bathroom? {
        val priv = amenities.any { fold(it) == fold(PRIVATE_BATHROOM) }
        val shared = amenities.any { fold(it) == fold(SHARED_BATHROOM) }
        if (priv == shared) return null
        return if (priv) Bathroom.PRIVATE else Bathroom.SHARED
    }

    fun tag(bathroom: Bathroom): String =
        if (bathroom == Bathroom.PRIVATE) PRIVATE_BATHROOM else SHARED_BATHROOM

    /** The amenities with the bathroom tag replaced (null removes it); order kept. */
    fun with(bathroom: Bathroom?, amenities: List<String>): List<String> {
        val out = amenities.filterNot(::isBathroomTag).toMutableList()
        if (bathroom != null) out += tag(bathroom)
        return out
    }

    /** What to send for a listing of this type: a Room keeps its one tag, any other drops both. */
    fun normalized(amenities: List<String>, propertyType: String?): List<String> {
        if (!isRoom(propertyType)) return with(null, amenities)
        val b = bathroom(amenities) ?: return amenities
        return with(b, amenities)
    }

    /** True when a Room still owes the bathroom answer (always false for other types). */
    fun needsBathroom(propertyType: String?, amenities: Collection<String>): Boolean =
        isRoom(propertyType) && bathroom(amenities) == null
}
