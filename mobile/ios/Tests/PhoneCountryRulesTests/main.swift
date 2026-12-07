// Unit tests for Sources/PhoneCountryRules.swift — the Swift twin of the web's
// phone-country-core (quickin-frontend test/unit/phone-country-core.test.mjs).
//
// The picker must never change what is stored: `join` has to produce a string
// PhoneRules accepts and the backend normalizes exactly as a typed number.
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

typealias R = PhoneCountryRules

print("\nThe country list")
check(R.countries.count >= 230, "covers the world (\(R.countries.count))")
check(Set(R.countries.map(\.iso)).count == R.countries.count, "one row per country")
check(R.country("eg")?.dial == "20", "Egypt is +20")
check(R.defaultISO == "EG", "Egypt is the default")
for (iso, dial) in [("SA", "966"), ("AE", "971"), ("KW", "965"), ("GB", "44"), ("US", "1"), ("MA", "212")] {
    check(R.country(iso)?.dial == dial, "\(iso) is +\(dial)")
}
check(R.flag("EG") == "🇪🇬", "flag emoji")

print("\njoin — what the form submits")
for national in ["1012345678", "01012345678", "10 1234 5678", "١٠١٢٣٤٥٦٧٨"] {
    let joined = R.join(iso: "EG", national: national)
    check(joined == "+20 1012345678", "EG \(national) → \(joined)")
    check(PhoneRules.isValidAccountPhone(joined), "EG \(national) passes the account rule")
}
check(R.join(iso: "SA", national: "0501234567") == "+966 501234567", "trunk 0 dropped abroad")
check(PhoneRules.isValidAccountPhone(R.join(iso: "GB", national: "07700 900123")), "UK number valid")
check(R.join(iso: "IT", national: "06 1234 5678") == "+39 0612345678", "Italy keeps its 0")
check(R.join(iso: "EG", national: "") == "", "empty stays empty")

print("\nsplit — reading a stored value back")
check(R.split("") == ("EG", ""), "empty → Egypt")
check(R.split(nil, fallback: "SA") == ("SA", ""), "empty → fallback")
check(R.split("01012345678") == ("EG", "01012345678"), "local Egyptian form")
check(R.split("+201012345678") == ("EG", "1012345678"), "+20 form")
check(R.split("+966501234567") == ("SA", "501234567"), "Saudi E.164")
check(R.split("00971 50 123 4567") == ("AE", "501234567"), "00-prefixed")
check(R.split("+14165550100").iso == "US", "+1 → US by default")
check(R.split("+14165550100", fallback: "CA").iso == "CA", "+1 keeps Canada when picked")
check(R.split("+12685551234").iso == "AG", "NANP area code")
check(R.matchDialPrefix("212612345678")?.country.iso == "MA", "longest code wins")

print("\nsearch")
let list: [R.Named] = [
    .init(country: R.country("EG")!, name: "مصر", englishName: "Egypt"),
    .init(country: R.country("AE")!, name: "الإمارات العربية المتحدة", englishName: "United Arab Emirates"),
    .init(country: R.country("GB")!, name: "المملكة المتحدة", englishName: "United Kingdom"),
    .init(country: R.country("US")!, name: "الولايات المتحدة", englishName: "United States"),
    .init(country: R.country("CI")!, name: "ساحل العاج", englishName: "Côte d’Ivoire"),
    .init(country: R.country("SA")!, name: "المملكة العربية السعودية", englishName: "Saudi Arabia"),
]
func isos(_ q: String) -> [String] { R.search(list, q).map(\.country.iso) }
check(isos("").count == list.count, "empty query → all")
check(isos("egy") == ["EG"], "English name")
check(isos("الامارات") == ["AE"], "Arabic without hamza")
check(isos("cote") == ["CI"], "accent-free")
check(isos("united") == ["AE", "GB", "US"], "prefix matches")
check(isos("+966") == ["SA"], "by +code")
check(isos("97") == ["AE"], "by code prefix")
check(isos("gb").first == "GB", "by ISO")
check(isos("zzzz").isEmpty, "no match")
let real = R.named(localeIdentifier: "en_US")
check(real.first?.country.iso == "EG", "Egypt pinned first")
check(R.search(real, "saudi").first?.country.iso == "SA", "real names searchable")

print("\ncountryForPhone — the flag beside a number we show")
func cfp(_ v: String?) -> String? { R.countryForPhone(v)?.iso }
for (v, want) in [
    ("01012345678", "EG"), ("0223456789", "EG"), ("010 1234 5678", "EG"),
    ("+201012345678", "EG"), ("00201012345678", "EG"), ("+20 100 123 4567", "EG"),
    ("+966501234567", "SA"), ("+971501234567", "AE"), ("+447911123456", "GB"),
    ("+212612345678", "MA"), ("+35312345678", "IE"),
    ("+12125551234", "US"), ("+14165551234", "US"), ("+12685551234", "AG"), ("+79161234567", "RU"),
    ("٠١٠١٢٣٤٥٦٧٨", "EG"), ("+٩٦٦٥٠١٢٣٤٥٦٧", "SA"),
] {
    check(cfp(v) == want, "\(v) → \(want)")
}
for v in [nil, "", "   ", "+", "+20", "1012345678", "asdf", "+999123456789",
          "+••••••••5678", "•••••••5678", "0••••••5678"] as [String?] {
    check(cfp(v) == nil, "\(v ?? "nil") → none")
}
check(R.countryLabel(forPhone: "01012345678", localeIdentifier: "en_US") == "🇪🇬 Egypt", "English label")
check(R.countryLabel(forPhone: "01012345678", localeIdentifier: "ar") == "🇪🇬 مصر", "Arabic label")
check(R.countryLabel(forPhone: "+33612345678", localeIdentifier: "fr_FR") == "🇫🇷 France", "French label")
check(R.countryLabel(forPhone: "garbage", localeIdentifier: "en_US") == nil, "no label when unknown")

print("\n\(checks - failures)/\(checks) passed")
if failures > 0 { exit(1) }
