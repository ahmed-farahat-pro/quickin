package com.quickin.app

/**
 * The nightly figure a listing CARD shows — "From 3,300 EGP / night".
 *
 * The backend's search and wishlist reads carry `from_price`: the lowest guest nightly price over
 * the searched stay or the next 12 months, available nights first (backend `from-price-core.ts`).
 * A read without it (an older backend, a single-listing read) falls back to the base
 * `price_per_night`, which is what cards showed before.
 *
 * Pure, so the JVM unit tests can cover it. Twin of web `lib/card-price.ts` and iOS
 * `ListingCardPrice.swift`.
 */
object ListingCardPrice {
    fun value(fromPrice: Double?, base: Double): Double =
        if (fromPrice != null && fromPrice.isFinite() && fromPrice > 0) fromPrice else base

    /** `from_price` off the wire: null when absent, junk or non-positive. */
    fun parse(raw: Double): Double? = raw.takeIf { it.isFinite() && it > 0 }
}
