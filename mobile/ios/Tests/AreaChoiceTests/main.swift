// Unit tests for Sources/AreaChoice.swift — the "Other" answer to the Add / Edit
// Listing AREA question (a typed area such as Siwa), mirroring the backend's
// checkAreaName in src/lib/local/area-core.ts.
//
//     cd mobile/ios && ./Tests/run.sh
//
// Exits non-zero if any check fails.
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

let curated = ["North Coast", "Ain Sokhna", "Dahab"]

print("Cleaning a typed area")
check(AreaChoice.normalizeName("  Siwa   Oasis ") == "Siwa Oasis", "whitespace collapsed + trimmed")
check(AreaChoice.normalizeName("\u{200B}Siwa\u{FEFF}") == "Siwa", "invisible characters stripped")
check(AreaChoice.normalizeName("   ") == nil && AreaChoice.normalizeName(nil) == nil, "blank → nil")
check(AreaChoice.normalizeName(String(repeating: "a", count: 80))?.count == 60, "capped at 60")
check(AreaChoice.normalizeName("siwa") == "siwa", "capitalisation kept")

print("\nProblems, in order")
check(AreaChoice.check("")?.code == .required, "blank → required")
check(AreaChoice.check("\u{200B} ")?.code == .required, "only invisibles → required")
check(AreaChoice.check("@@@@")?.code == .letters, "symbols → letters")
check(AreaChoice.check("12345")?.code == .letters, "digits → letters")
check(AreaChoice.check("A5")?.code == .tooShort, "one letter → tooShort")
check(AreaChoice.check("Other")?.code == .reserved, "Other → reserved")
check(AreaChoice.check(" OTHERS ")?.code == .reserved, "OTHERS → reserved")
check(AreaChoice.check("أخرى")?.code == .reserved, "أخرى → reserved")
check(AreaChoice.check("اخري")?.code == .reserved, "Arabic spelling variant of أخرى → reserved")
check(AreaChoice.check("other.")?.code == .reserved, "punctuation ignored for the reserved match")
check(AreaChoice.check("Siwa") == nil, "Siwa is fine")
check(AreaChoice.check("سيوة") == nil, "Arabic name is fine")
check(AreaChoice.check("Marsa Alam 2") == nil, "digits beside letters are fine")
check(AreaChoice.check("Other Bay") == nil, "a name merely containing Other is fine")

print("\nMatch key")
check(AreaChoice.key("Café  Bay!") == "cafe-bay", "accents + punctuation folded")
check(AreaChoice.key("سيوة") == AreaChoice.key("سيوه"), "ة and ه are one key")

print("\nSeeding the editor from a stored region")
let a = AreaChoice.seed(stored: "Dahab", curated: curated)
check(a.region == "Dahab" && !a.isOther && a.typed.isEmpty, "curated → its chip")
let b = AreaChoice.seed(stored: "north coast", curated: curated)
check(b.region == "North Coast" && !b.isOther, "curated in another case → canonical chip")
let c = AreaChoice.seed(stored: " Siwa ", curated: curated)
check(c.region == nil && c.isOther && c.typed == "Siwa", "typed → Other with text prefilled")
let d = AreaChoice.seed(stored: nil, curated: curated)
check(d.region == nil && !d.isOther && d.typed.isEmpty, "nothing stored → nothing selected")

print("\nThe region value sent")
check(AreaChoice.regionValue(chip: "Dahab", isOther: false, typedName: "Siwa") == "Dahab", "chip → chip")
check(AreaChoice.regionValue(chip: nil, isOther: true, typedName: "  Siwa ") == "Siwa", "Other → cleaned text")
check(AreaChoice.regionValue(chip: nil, isOther: true, typedName: " ") == nil, "Other with blank → nil")

print("\n\(checks - failures)/\(checks) checks passed")
exit(failures == 0 ? 0 : 1)
