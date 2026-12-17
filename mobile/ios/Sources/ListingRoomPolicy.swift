import Foundation

/// A host may list ONE private room in a home they share, as the property type
/// "Room" (added 2026-12-16). Hand mirror of the backend's
/// `listing-room-policy.ts` and Android's `ListingRoomPolicy.kt`:
///
/// - a Room has exactly 1 bedroom (`ListingCapacityPolicy`'s table: room 1);
/// - a Room must say whether its bathroom is private or shared, stored as ONE
///   of two amenity tags ("Private bathroom" / "Shared bathroom");
/// - any other type carries neither tag.
///
/// Pure Foundation so `Tests/run.sh` can compile it on its own.
enum ListingRoomPolicy {
    static let propertyType = "Room"
    static let privateBathroom = "Private bathroom"
    static let sharedBathroom = "Shared bathroom"

    enum Bathroom: String, CaseIterable { case `private`, shared }

    private static func fold(_ s: String?) -> String {
        (s ?? "").trimmingCharacters(in: .whitespacesAndNewlines)
            .split(whereSeparator: { $0.isWhitespace }).joined(separator: " ").lowercased()
    }

    /// True when the property type is a private room (any casing).
    static func isRoom(_ propertyType: String?) -> Bool {
        fold(propertyType) == fold(Self.propertyType)
    }

    /// True when an amenity is one of the two bathroom tags.
    static func isBathroomTag(_ amenity: String) -> Bool {
        let a = fold(amenity)
        return a == fold(privateBathroom) || a == fold(sharedBathroom)
    }

    /// The bathroom the amenities say, or nil for neither — or both.
    static func bathroom<S: Sequence>(in amenities: S) -> Bathroom? where S.Element == String {
        var priv = false, shared = false
        for a in amenities {
            let f = fold(a)
            if f == fold(privateBathroom) { priv = true } else if f == fold(sharedBathroom) { shared = true }
        }
        if priv == shared { return nil }
        return priv ? .private : .shared
    }

    static func tag(for bathroom: Bathroom) -> String {
        bathroom == .private ? privateBathroom : sharedBathroom
    }

    /// The amenities with the bathroom tag replaced (nil removes it).
    static func with(_ bathroom: Bathroom?, in amenities: [String]) -> [String] {
        var out = amenities.filter { !isBathroomTag($0) }
        if let bathroom { out.append(tag(for: bathroom)) }
        return out
    }

    /// What to send for a listing of this type: a Room keeps its one tag in
    /// canonical spelling, any other type drops both.
    static func normalized(_ amenities: [String], propertyType: String?) -> [String] {
        guard isRoom(propertyType) else { return with(nil, in: amenities) }
        guard let b = bathroom(in: amenities) else { return amenities }
        return with(b, in: amenities)
    }

    /// True when a Room still owes the bathroom answer (always false for other types).
    static func needsBathroom<S: Sequence>(propertyType: String?, amenities: S) -> Bool where S.Element == String {
        isRoom(propertyType) && bathroom(in: amenities) == nil
    }
}
