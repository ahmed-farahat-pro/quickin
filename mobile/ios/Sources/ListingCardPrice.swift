import Foundation

/// The nightly figure a listing CARD shows — "From 3,300 EGP / night".
///
/// The backend's search and wishlist reads carry `from_price`: the lowest guest nightly
/// price over the searched stay or the next 12 months, available nights first (backend
/// `from-price-core.ts`). A read without it (an older backend, a single-listing read)
/// falls back to the base `price_per_night`, which is what cards showed before.
///
/// Pure, so `Tests/run.sh` can build it without the app. Twin of web `lib/card-price.ts`
/// and Android `ListingCardPrice.kt`.
enum ListingCardPrice {
    static func value(fromPrice: Double?, base: Double) -> Double {
        if let from = fromPrice, from.isFinite, from > 0 { return from }
        return base
    }

    /// "From {price}" with the formatted price put in; `template` is the localized string.
    static func label(_ template: String, price: String) -> String {
        template.replacingOccurrences(of: "{price}", with: price)
    }
}
