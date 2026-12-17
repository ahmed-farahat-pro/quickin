import SwiftUI

/// "You're booking a private room in a shared home" — shown to a guest on a Room
/// listing (ListingRoomPolicy): on the listing page, in the booking review sheet
/// and on the reservation detail. Pass the listing's property type and amenities;
/// renders nothing for any other type.
struct RoomNoticeView: View {
    let propertyType: String?
    let amenities: [String]

    var body: some View {
        if ListingRoomPolicy.isRoom(propertyType) {
            HStack(alignment: .top, spacing: 10) {
                Image(systemName: "door.left.hand.open")
                    .foregroundStyle(Color.qkBurgundy)
                    .font(.system(size: 17, weight: .semibold))
                VStack(alignment: .leading, spacing: 2) {
                    Text(L.t("room.notice"))
                        .font(.subheadline.weight(.semibold))
                        .foregroundStyle(Color.qkInk)
                        .fixedSize(horizontal: false, vertical: true)
                    if let bath = ListingRoomPolicy.bathroom(in: amenities) {
                        Text(L.t(bath == .private ? "room.privateBathroomNote" : "room.sharedBathroomNote"))
                            .font(.footnote)
                            .foregroundStyle(Color.qkMuted)
                            .fixedSize(horizontal: false, vertical: true)
                    }
                }
                Spacer(minLength: 0)
            }
            .padding(12)
            .background(
                RoundedRectangle(cornerRadius: 14, style: .continuous)
                    .fill(Color.qkBurgundy.opacity(0.06))
            )
            .overlay(
                RoundedRectangle(cornerRadius: 14, style: .continuous)
                    .stroke(Color.qkBurgundy.opacity(0.16), lineWidth: 1)
            )
            .accessibilityElement(children: .combine)
        }
    }
}

/// The short card/label text for a Room: "Private room · Shared bathroom".
/// nil for any other type.
@MainActor
func roomTypeLabel(propertyType: String?, amenities: [String]) -> String? {
    guard ListingRoomPolicy.isRoom(propertyType) else { return nil }
    var parts = [L.t("room.privateRoom")]
    if let bath = ListingRoomPolicy.bathroom(in: amenities) {
        parts.append(L.t(bath == .private ? "room.bathroom.private" : "room.bathroom.shared"))
    }
    return parts.joined(separator: " · ")
}
