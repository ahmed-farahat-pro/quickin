// Tests for Sources/ListingRoomPolicy.swift — mirrors the backend suite
// test/unit/listing-room-policy.test.mjs. Run via Tests/run.sh.
import Foundation

var failures = 0
func check(_ cond: Bool, _ name: String) {
    if cond { print("  ✓ \(name)") } else { print("  ✗ \(name)"); failures += 1 }
}

check(ListingRoomPolicy.isRoom("Room") && ListingRoomPolicy.isRoom(" room ") && ListingRoomPolicy.isRoom("ROOM"), "Room matches in any casing")
check(!ListingRoomPolicy.isRoom("Apartment") && !ListingRoomPolicy.isRoom("Rooms") && !ListingRoomPolicy.isRoom(nil), "other types are not rooms")
check(ListingRoomPolicy.bathroom(in: ["Wifi", "Private bathroom"]) == .private, "reads a private bathroom")
check(ListingRoomPolicy.bathroom(in: ["shared  BATHROOM"]) == .shared, "reads a shared bathroom in any casing")
check(ListingRoomPolicy.bathroom(in: ["Wifi"]) == nil, "no tag is no answer")
check(ListingRoomPolicy.bathroom(in: ["Private bathroom", "Shared bathroom"]) == nil, "both tags is no answer")
check(ListingRoomPolicy.with(.private, in: ["Wifi", "Shared bathroom", "Pool"]) == ["Wifi", "Pool", "Private bathroom"], "replacing keeps other amenities in order")
check(ListingRoomPolicy.with(nil, in: ["Wifi", "private bathroom"]) == ["Wifi"], "nil removes the tag")
check(ListingRoomPolicy.normalized(["Wifi", "Shared bathroom"], propertyType: "Apartment") == ["Wifi"], "non-room drops the tag")
check(ListingRoomPolicy.normalized(["Wifi", "private BATHROOM"], propertyType: "Room") == ["Wifi", "Private bathroom"], "room keeps canonical tag")
check(ListingRoomPolicy.needsBathroom(propertyType: "Room", amenities: ["Wifi"]), "a room without an answer is blocked")
check(!ListingRoomPolicy.needsBathroom(propertyType: "Room", amenities: ["Shared bathroom"]), "a room with an answer passes")
check(!ListingRoomPolicy.needsBathroom(propertyType: "Villa", amenities: []), "other types always pass")

if failures > 0 { print("\n\(failures) failure(s)"); exit(1) }
print("\nAll ListingRoomPolicy tests passed")
