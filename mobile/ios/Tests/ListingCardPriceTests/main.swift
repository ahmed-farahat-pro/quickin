// Unit tests for Sources/ListingCardPrice.swift — the figure a listing card prints as
// "From X / night". Twin of web test/unit/card-price.test.mjs.
//
//     cd mobile/ios && ./Tests/run.sh
import Foundation

var failures = 0
var checks = 0

func check(_ condition: Bool, _ label: String) {
    checks += 1
    if condition {
        print("  PASS \(label)")
    } else {
        print("  FAIL \(label)")
        failures += 1
    }
}

check(ListingCardPrice.value(fromPrice: 3300, base: 5500) == 3300, "the lowest night wins over the base rate")
check(ListingCardPrice.value(fromPrice: nil, base: 5500) == 5500, "no from_price → base rate")
check(ListingCardPrice.value(fromPrice: 0, base: 5500) == 5500, "a zero from_price is not a price")
check(ListingCardPrice.value(fromPrice: .nan, base: 5500) == 5500, "a NaN from_price is not a price")
check(ListingCardPrice.label("From {price}", price: "EGP 3,300") == "From EGP 3,300", "the template takes the price")
check(ListingCardPrice.label("من {price}", price: "3,300") == "من 3,300", "Arabic template too")

print("\n\(checks - failures)/\(checks) passed")
if failures > 0 { exit(1) }
