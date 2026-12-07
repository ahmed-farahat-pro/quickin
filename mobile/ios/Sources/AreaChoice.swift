import Foundation

/// The listing's AREA answer when it is not one of the 12 curated regions —
/// the "Other" chip at the end of the area picker, and the name the host types
/// with it (Siwa, Fayoum, Marsa Alam…).
///
/// The typed name is sent as the SAME `region` field the chips send, on create
/// and on PATCH; the server cleans it, folds spellings onto an existing area
/// and refuses bad names with a 400. This is the Swift translation of the
/// naming half of the backend's `src/lib/local/area-core.ts`
/// (`normalizeAreaName` / `areaKey` / `checkAreaName`), so a name the app lets
/// through is one the API accepts. [maxNameLength], [minNameLetters], the
/// reserved names and the ORDER of the checks are the things to keep in step.
///
/// Pure Foundation — `Tests/run.sh` compiles it on its own. The localized
/// sentence for a problem lives beside the form (`AreaChoice.message`).
enum AreaChoice {

    /// Longest area name stored. Real places are short; this stops paste accidents.
    static let maxNameLength = 60

    /// Enough letters to be a place name. `A5` is a building, not an area.
    static let minNameLetters = 2

    /// Invisible characters people paste in without meaning to — the same set
    /// the backend (and `ResortChoice`) strips.
    private static let invisibles = CharacterSet(charactersIn: "\u{00AD}\u{180E}\u{200B}\u{200C}\u{200D}\u{200E}\u{200F}\u{202A}\u{202B}\u{202C}\u{202D}\u{202E}\u{2060}\u{2061}\u{2062}\u{2063}\u{2064}\u{FEFF}")

    /// Why a typed area was refused. The raw values are the codes the API uses.
    enum ProblemCode: String {
        case required
        case letters
        case tooShort
        case reserved
    }

    struct Problem: Equatable {
        let code: ProblemCode
    }

    /// Clean a typed area for display and sending: drop invisibles, collapse
    /// whitespace, trim, cap the length. Capitalisation is kept. Nil when blank.
    static func normalizeName(_ input: String?) -> String? {
        guard let input else { return nil }
        let stripped = String(String.UnicodeScalarView(input.unicodeScalars.filter { !invisibles.contains($0) }))
        let collapsed = stripped
            .components(separatedBy: .whitespacesAndNewlines)
            .filter { !$0.isEmpty }
            .joined(separator: " ")
        let capped = String(collapsed.prefix(maxNameLength)).trimmingCharacters(in: .whitespaces)
        return capped.isEmpty ? nil : capped
    }

    /// `\p{L}` — a letter in any script.
    private static func isLetter(_ scalar: Unicode.Scalar) -> Bool {
        switch scalar.properties.generalCategory {
        case .uppercaseLetter, .lowercaseLetter, .titlecaseLetter, .modifierLetter, .otherLetter:
            return true
        default:
            return false
        }
    }

    /// The match key: two spellings with the same key are one area. Mirrors the
    /// backend's `areaKey` — accents dropped, Arabic hamza/taa-marbuta/alef-maqsura
    /// variants folded, case folded, everything that isn't a letter or digit a dash.
    static func key(_ name: String?) -> String {
        let stripped = String(String.UnicodeScalarView((name ?? "").unicodeScalars.filter { !invisibles.contains($0) }))
        var out = String.UnicodeScalarView()
        for scalar in stripped.decomposedStringWithCompatibilityMapping.unicodeScalars {
            let v = scalar.value
            if (0x0300...0x036F).contains(v) { continue }                    // Latin combining marks
            if (0x064B...0x0670).contains(v) || v == 0x0640 { continue }     // tashkeel + tatweel
            switch v {
            case 0x0622, 0x0623, 0x0625, 0x0671: out.append("\u{0627}")      // آ أ إ ٱ → ا
            case 0x0629: out.append("\u{0647}")                              // ة → ه
            case 0x0649: out.append("\u{064A}")                              // ى → ي
            default: out.append(scalar)
            }
        }
        var result = ""
        var pendingDash = false
        for scalar in String(out).lowercased().unicodeScalars {
            let keep = isLetter(scalar) || scalar.properties.numericType != nil
            if keep {
                if pendingDash && !result.isEmpty { result.append("-") }
                pendingDash = false
                result.unicodeScalars.append(scalar)
            } else {
                pendingDash = true
            }
        }
        return result
    }

    /// Keys a host may never type: they would collide with the catch-all
    /// "Other" entry on the explore rail.
    private static let reservedKeys: Set<String> = ["other", "others", key("أخرى")]

    /// Decide a typed area. Returns the first problem, or nil when it is fine.
    /// `letters` before `tooShort`, so `@@@@` is told to use words.
    static func check(_ input: String?) -> Problem? {
        guard let value = normalizeName(input) else { return Problem(code: .required) }
        let letters = value.unicodeScalars.reduce(into: 0) { n, s in if isLetter(s) { n += 1 } }
        if letters == 0 { return Problem(code: .letters) }
        if letters < minNameLetters { return Problem(code: .tooShort) }
        if reservedKeys.contains(key(value)) { return Problem(code: .reserved) }
        return nil
    }

    static func isValidName(_ input: String?) -> Bool { check(input) == nil }

    /// The curated region a stored value names (any case), or nil for a typed area.
    static func curatedMatch(_ value: String?, curated: [String]) -> String? {
        let trimmed = value?.trimmingCharacters(in: .whitespacesAndNewlines) ?? ""
        guard !trimmed.isEmpty else { return nil }
        return curated.first { $0.caseInsensitiveCompare(trimmed) == .orderedSame }
    }

    /// How the editor opens for a listing's stored region: a curated region
    /// selects its chip; anything else selects "Other" with the text prefilled;
    /// nothing stored selects nothing.
    static func seed(stored: String?, curated: [String]) -> (region: String?, isOther: Bool, typed: String) {
        if let hit = curatedMatch(stored, curated: curated) { return (hit, false, "") }
        if let typed = normalizeName(stored) { return (nil, true, typed) }
        return (nil, false, "")
    }

    /// The `region` value to send: the chip, or the cleaned typed name.
    static func regionValue(chip: String?, isOther: Bool, typedName: String) -> String? {
        isOther ? normalizeName(typedName) : chip
    }
}
