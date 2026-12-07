import Foundation

/// Countries and their dialing codes, for the country-code picker in front of
/// every phone field: sign-up (Guest and Host), "Complete your account", the
/// host application and profile settings.
///
/// The Swift twin of the web's `src/lib/local/phone-country-core.ts` — same
/// table, same split/join, same search ranking. The picker never changes what
/// is stored: the field still hands its form one string, `+<dial> <national>`,
/// and the backend's `normalizePhone` decides what that becomes (an Egyptian
/// mobile lands as `01012345678` exactly as if it had been typed in full).
///
/// Pure value logic (Foundation only) so `Tests/run.sh` can compile it without
/// a simulator, like `PhoneRules` and `NameRules`.
enum PhoneCountryRules {
    struct DialCountry: Equatable, Hashable {
        /// ISO 3166-1 alpha-2, e.g. "EG".
        let iso: String
        /// Dialing code without the `+`. NANP members carry their area code
        /// ("1268" for Antigua) so a typed `+1 268…` finds the right flag.
        let dial: String
    }

    /// Pinned to the top of the list and selected on an empty field.
    static let defaultISO = "EG"

    // swiftlint:disable line_length
    private static let table: [(String, String)] = [
        ("AF", "93"), ("AX", "358"), ("AL", "355"), ("DZ", "213"), ("AS", "1684"), ("AD", "376"),
        ("AO", "244"), ("AI", "1264"), ("AG", "1268"), ("AR", "54"), ("AM", "374"), ("AW", "297"),
        ("AU", "61"), ("AT", "43"), ("AZ", "994"), ("BS", "1242"), ("BH", "973"), ("BD", "880"),
        ("BB", "1246"), ("BY", "375"), ("BE", "32"), ("BZ", "501"), ("BJ", "229"), ("BM", "1441"),
        ("BT", "975"), ("BO", "591"), ("BQ", "599"), ("BA", "387"), ("BW", "267"), ("BR", "55"),
        ("IO", "246"), ("VG", "1284"), ("BN", "673"), ("BG", "359"), ("BF", "226"), ("BI", "257"),
        ("KH", "855"), ("CM", "237"), ("CA", "1"), ("CV", "238"), ("KY", "1345"), ("CF", "236"),
        ("TD", "235"), ("CL", "56"), ("CN", "86"), ("CX", "61"), ("CC", "61"), ("CO", "57"),
        ("KM", "269"), ("CG", "242"), ("CD", "243"), ("CK", "682"), ("CR", "506"), ("CI", "225"),
        ("HR", "385"), ("CU", "53"), ("CW", "599"), ("CY", "357"), ("CZ", "420"), ("DK", "45"),
        ("DJ", "253"), ("DM", "1767"), ("DO", "1809"), ("EC", "593"), ("EG", "20"), ("SV", "503"),
        ("GQ", "240"), ("ER", "291"), ("EE", "372"), ("SZ", "268"), ("ET", "251"), ("FK", "500"),
        ("FO", "298"), ("FJ", "679"), ("FI", "358"), ("FR", "33"), ("GF", "594"), ("PF", "689"),
        ("GA", "241"), ("GM", "220"), ("GE", "995"), ("DE", "49"), ("GH", "233"), ("GI", "350"),
        ("GR", "30"), ("GL", "299"), ("GD", "1473"), ("GP", "590"), ("GU", "1671"), ("GT", "502"),
        ("GG", "44"), ("GN", "224"), ("GW", "245"), ("GY", "592"), ("HT", "509"), ("VA", "39"),
        ("HN", "504"), ("HK", "852"), ("HU", "36"), ("IS", "354"), ("IN", "91"), ("ID", "62"),
        ("IR", "98"), ("IQ", "964"), ("IE", "353"), ("IM", "44"), ("IL", "972"), ("IT", "39"),
        ("JM", "1876"), ("JP", "81"), ("JE", "44"), ("JO", "962"), ("KZ", "7"), ("KE", "254"),
        ("KI", "686"), ("XK", "383"), ("KW", "965"), ("KG", "996"), ("LA", "856"), ("LV", "371"),
        ("LB", "961"), ("LS", "266"), ("LR", "231"), ("LY", "218"), ("LI", "423"), ("LT", "370"),
        ("LU", "352"), ("MO", "853"), ("MG", "261"), ("MW", "265"), ("MY", "60"), ("MV", "960"),
        ("ML", "223"), ("MT", "356"), ("MH", "692"), ("MQ", "596"), ("MR", "222"), ("MU", "230"),
        ("YT", "262"), ("MX", "52"), ("FM", "691"), ("MD", "373"), ("MC", "377"), ("MN", "976"),
        ("ME", "382"), ("MS", "1664"), ("MA", "212"), ("MZ", "258"), ("MM", "95"), ("NA", "264"),
        ("NR", "674"), ("NP", "977"), ("NL", "31"), ("NC", "687"), ("NZ", "64"), ("NI", "505"),
        ("NE", "227"), ("NG", "234"), ("NU", "683"), ("NF", "672"), ("KP", "850"), ("MK", "389"),
        ("MP", "1670"), ("NO", "47"), ("OM", "968"), ("PK", "92"), ("PW", "680"), ("PS", "970"),
        ("PA", "507"), ("PG", "675"), ("PY", "595"), ("PE", "51"), ("PH", "63"), ("PL", "48"),
        ("PT", "351"), ("PR", "1787"), ("QA", "974"), ("RE", "262"), ("RO", "40"), ("RU", "7"),
        ("RW", "250"), ("BL", "590"), ("SH", "290"), ("KN", "1869"), ("LC", "1758"), ("MF", "590"),
        ("PM", "508"), ("VC", "1784"), ("WS", "685"), ("SM", "378"), ("ST", "239"), ("SA", "966"),
        ("SN", "221"), ("RS", "381"), ("SC", "248"), ("SL", "232"), ("SG", "65"), ("SX", "1721"),
        ("SK", "421"), ("SI", "386"), ("SB", "677"), ("SO", "252"), ("ZA", "27"), ("KR", "82"),
        ("SS", "211"), ("ES", "34"), ("LK", "94"), ("SD", "249"), ("SR", "597"), ("SJ", "47"),
        ("SE", "46"), ("CH", "41"), ("SY", "963"), ("TW", "886"), ("TJ", "992"), ("TZ", "255"),
        ("TH", "66"), ("TL", "670"), ("TG", "228"), ("TK", "690"), ("TO", "676"), ("TT", "1868"),
        ("TN", "216"), ("TR", "90"), ("TM", "993"), ("TC", "1649"), ("TV", "688"), ("VI", "1340"),
        ("UG", "256"), ("UA", "380"), ("AE", "971"), ("GB", "44"), ("US", "1"), ("UY", "598"),
        ("UZ", "998"), ("VU", "678"), ("VE", "58"), ("VN", "84"), ("WF", "681"), ("EH", "212"),
        ("YE", "967"), ("ZM", "260"), ("ZW", "263"),
    ]
    // swiftlint:enable line_length

    static let countries: [DialCountry] = table.map { DialCountry(iso: $0.0, dial: $0.1) }

    private static let byISO: [String: DialCountry] =
        Dictionary(uniqueKeysWithValues: countries.map { ($0.iso, $0) })

    /// Which country a shared code means when the number alone can't tell.
    private static let primaryForDial: [String: String] = [
        "1": "US", "7": "RU", "39": "IT", "44": "GB", "47": "NO", "61": "AU",
        "212": "MA", "262": "RE", "358": "FI", "590": "GP", "599": "CW",
    ]

    /// National numbers that keep their leading 0 after the code; elsewhere a
    /// leading 0 is the trunk prefix and is dropped (`+20` + `010…` → `+20 10…`).
    private static let keepsLeadingZero: Set<String> = ["IT", "SM", "VA", "CI", "CG"]

    static func country(_ iso: String?) -> DialCountry? {
        guard let iso else { return nil }
        return byISO[iso.uppercased()]
    }

    /// The flag emoji for an ISO code: two regional-indicator letters.
    static func flag(_ iso: String) -> String {
        var out = ""
        for scalar in iso.uppercased().unicodeScalars where ("A"..."Z").contains(scalar) {
            if let flagScalar = Unicode.Scalar(0x1F1E6 + scalar.value - 65) {
                out.unicodeScalars.append(flagScalar)
            }
        }
        return out
    }

    /// ASCII digits only, with Arabic-Indic and Persian digits folded in.
    static func digits(_ s: String) -> String {
        var out = ""
        for scalar in s.unicodeScalars {
            switch scalar.value {
            case 0x30...0x39: out.unicodeScalars.append(scalar)
            case 0x0660...0x0669: out.unicodeScalars.append(Unicode.Scalar(0x30 + scalar.value - 0x0660)!)
            case 0x06F0...0x06F9: out.unicodeScalars.append(Unicode.Scalar(0x30 + scalar.value - 0x06F0)!)
            default: break
            }
        }
        return out
    }

    /// The country a full international digit string starts with, longest code
    /// first. `prefer` wins a tie, so a Canadian who picked Canada stays there.
    static func matchDialPrefix(_ digits: String, prefer: String? = nil) -> (country: DialCountry, rest: String)? {
        var length = min(4, digits.count)
        while length >= 1 {
            let head = String(digits.prefix(length))
            let owners = countries.filter { $0.dial == head }
            if !owners.isEmpty {
                let chosen = owners.first(where: { $0.iso == prefer })
                    ?? owners.first(where: { $0.iso == primaryForDial[head] })
                    ?? owners[0]
                return (chosen, String(digits.dropFirst(length)))
            }
            length -= 1
        }
        return nil
    }

    /// Split a stored or typed phone value into the picker's two halves.
    /// `+…`/`00…` are matched against the codes; a bare `0…` is Egyptian (what
    /// the backend stores for Egypt); anything else belongs to `fallback`.
    static func split(_ value: String?, fallback: String = defaultISO) -> (iso: String, national: String) {
        let raw = (value ?? "").trimmingCharacters(in: .whitespacesAndNewlines)
        let fb = country(fallback)?.iso ?? defaultISO
        guard !raw.isEmpty else { return (fb, "") }
        let all = digits(raw)
        if raw.hasPrefix("+") || raw.hasPrefix("00") {
            let intl = raw.hasPrefix("00") ? String(all.dropFirst(2)) : all
            if let match = matchDialPrefix(intl, prefer: fb) { return (match.country.iso, match.rest) }
            return (fb, all)
        }
        if all.hasPrefix("0") { return (defaultISO, all) }
        return (fb, all)
    }

    /// The single string the form submits: `+<dial> <national>`, or "" when no
    /// number has been typed (so "required" still means required).
    static func join(iso: String, national: String) -> String {
        var nationalDigits = digits(national)
        guard !nationalDigits.isEmpty else { return "" }
        guard let country = country(iso) else { return nationalDigits }
        if !keepsLeadingZero.contains(country.iso), nationalDigits.hasPrefix("0") {
            nationalDigits.removeFirst()
        }
        return "+\(country.dial) \(nationalDigits)"
    }

    /// The country a phone number we SHOW belongs to — the flag and name beside
    /// the guest's number on a host's booking, the host's number on a paid stay
    /// and the profile on the host application. Twin of the web's
    /// `countryForPhone` (phone-country-core.ts); same cases, same answers:
    /// - `+…` / `00…` → the longest dialing code; a shared code reads as its
    ///   primary country (`+1` → US unless a Caribbean area code, `+44` → UK).
    /// - `0…` → Egypt: the backend stores only Egyptian numbers in local form.
    /// - anything else — bare digits, a masked `••••5678`, garbage → nil, and
    ///   the number is shown alone (a wrong flag is worse than none).
    static func countryForPhone(_ value: String?) -> DialCountry? {
        let raw = (value ?? "").trimmingCharacters(in: .whitespacesAndNewlines)
        guard !raw.isEmpty else { return nil }
        // Every character must be a digit or a separator: a masked number has
        // lost its code, and its visible tail must not be read as one.
        let allowed = CharacterSet(charactersIn: "0123456789٠١٢٣٤٥٦٧٨٩۰۱۲۳۴۵۶۷۸۹ ().+-")
        guard raw.unicodeScalars.allSatisfy({ allowed.contains($0) }) else { return nil }
        let all = digits(raw)
        if raw.hasPrefix("+") || raw.hasPrefix("00") {
            let intl = raw.hasPrefix("00") ? String(all.dropFirst(2)) : all
            guard intl.count >= 4 else { return nil } // a code alone is not a number
            return matchDialPrefix(intl)?.country
        }
        if all.count >= 2, all.hasPrefix("0"), all.dropFirst().first != "0" { return country(defaultISO) }
        return nil
    }

    /// "🇪🇬 Egypt" — the flag and the country's name in `localeIdentifier`, or
    /// nil when the number's country can't be read.
    static func countryLabel(forPhone value: String?, localeIdentifier: String) -> String? {
        guard let c = countryForPhone(value) else { return nil }
        let name = Locale(identifier: localeIdentifier).localizedString(forRegionCode: c.iso)
            ?? Locale(identifier: "en_US").localizedString(forRegionCode: c.iso)
            ?? c.iso
        return "\(flag(c.iso)) \(name)"
    }

    /// Lower-case, accent-free, Arabic letter variants folded, so "cote" finds
    /// "Côte d'Ivoire" and "امارات" finds "الإمارات".
    static func fold(_ s: String) -> String {
        var t = s.folding(options: [.caseInsensitive, .diacriticInsensitive], locale: nil)
        for (from, to) in [("أ", "ا"), ("إ", "ا"), ("آ", "ا"), ("ة", "ه"), ("ى", "ي")] {
            t = t.replacingOccurrences(of: from, with: to)
        }
        t.unicodeScalars.removeAll { (0x064B...0x065F).contains($0.value) || $0.value == 0x0670 }
        return t.lowercased().trimmingCharacters(in: .whitespacesAndNewlines)
    }

    struct Named: Equatable, Hashable, Identifiable {
        let country: DialCountry
        /// Name in the app's language.
        let name: String
        /// English name, searched as well.
        let englishName: String
        var id: String { country.iso }
    }

    /// Every country with its names for `localeIdentifier`, sorted by that
    /// name, Egypt pinned first.
    static func named(localeIdentifier: String) -> [Named] {
        let ui = Locale(identifier: localeIdentifier)
        let english = Locale(identifier: "en_US")
        var list = countries.map { c in
            let en = english.localizedString(forRegionCode: c.iso) ?? c.iso
            return Named(country: c, name: ui.localizedString(forRegionCode: c.iso) ?? en, englishName: en)
        }
        list.sort { a, b in
            if a.country.iso == defaultISO { return true }
            if b.country.iso == defaultISO { return false }
            return a.name.compare(b.name, locale: ui) == .orderedAscending
        }
        return list
    }

    /// Countries matching `query` by name (either language), ISO code or dialing
    /// code; a name starting with the query ranks before one merely containing it.
    static func search(_ list: [Named], _ query: String) -> [Named] {
        let q = fold(query)
        guard !q.isEmpty else { return list }
        var codeQuery = q
        if codeQuery.hasPrefix("+") { codeQuery.removeFirst() } else if codeQuery.hasPrefix("00") { codeQuery.removeFirst(2) }
        let isCode = !codeQuery.isEmpty && codeQuery.allSatisfy { $0.isASCII && $0.isNumber }
        let separators = CharacterSet(charactersIn: " -'’(),.")

        var scored: [(Named, Int, Int)] = []
        for (index, item) in list.enumerated() {
            var score = -1
            if isCode {
                if item.country.dial == codeQuery { score = 0 } else if item.country.dial.hasPrefix(codeQuery) { score = 1 }
            } else {
                let names = [fold(item.name), fold(item.englishName)]
                if item.country.iso.lowercased() == q { score = 0 }
                else if names.contains(where: { $0.hasPrefix(q) }) { score = 1 }
                else if names.contains(where: { $0.components(separatedBy: separators).contains { $0.hasPrefix(q) } }) { score = 2 }
                else if names.contains(where: { $0.contains(q) }) { score = 3 }
            }
            if score >= 0 { scored.append((item, score, index)) }
        }
        return scored.sorted { $0.1 != $1.1 ? $0.1 < $1.1 : $0.2 < $1.2 }.map(\.0)
    }
}
