import Foundation

/// What a host may type into a seasonal price field — the weekend nightly rate,
/// and the twelve per-month rates under it.
///
/// The Swift twin of `checkWeekendPrice` / `checkMonthlyPrices` in
/// `listing-pricing-core.ts`, the file the website's host forms and the API both
/// run. `WeekendSchedule` (Models.swift) is the twin of the other half of that
/// file — which DAYS the weekend rate is charged on — and the two are asked
/// together on every save.
///
/// The rule is one sentence: **an empty field clears the rate, and a rate the
/// host actually typed has to be money.**
///
/// Both halves matter. Empty is how weekend pricing is turned off and how a
/// month goes back to the base nightly price, so it can never be an error. `0`
/// is the opposite — it is a typo or a misread field, and it used to be coerced
/// into the first: `parseWeekend` answered `nil` for anything ≤ 0, the request
/// went out with `weekend_price: null`, and the API's own `cleanPrice` would
/// have dropped it anyway. The listing saved, the screen reopened blank, and
/// nothing anywhere said the rate had gone. Refusing is the only honest answer.
///
/// Pure: no SwiftUI, no network, no formatting. The screens turn a `Problem`
/// into a localized sentence; this decides only what is wrong.
enum ListingPricingRules {
    /// How a typed rate can fail. Screens switch on this, not on text.
    enum Problem: Error {
        /// Not a number at all — `abc`, `1,500`, `--`.
        case notANumber
        /// A number, but not a price — `0`, `-200`.
        case notPositive

        /// The localization key for this problem on the WEEKEND field.
        var weekendKey: String {
            self == .notPositive ? "pricing.weekendPrice.notPositive" : "pricing.weekendPrice.notANumber"
        }

        /// The localization key for this problem on a MONTH field. The message
        /// takes the month's name, so the host is told which of twelve to fix.
        var monthKey: String {
            self == .notPositive ? "pricing.monthPrice.notPositive" : "pricing.monthPrice.notANumber"
        }
    }

    /// A rejected month, as the month itself (`1`…`12`) and what is wrong with it.
    struct MonthFailure: Error {
        let month: Int
        let problem: Problem
    }

    /// A typed price with its Arabic-keyboard characters written the ASCII way,
    /// because `Double(_:)` only reads ASCII: Arabic-Indic (٠-٩) and Persian
    /// (۰-۹) digits folded, `٫` read as the decimal point, and `٬` dropped where
    /// it groups thousands. The twin of `toAsciiPrice` in `listing-pricing-core.ts`.
    static func toAsciiPrice(_ text: String) -> String {
        var out = String.UnicodeScalarView()
        for scalar in text.unicodeScalars {
            switch scalar.value {
            case 0x0660...0x0669, 0x06F0...0x06F9: out.append(Unicode.Scalar(UInt8(0x30 + (scalar.value & 0xF))))
            case 0x066B: out.append(".")
            default: out.append(scalar)
            }
        }
        return String(out).replacingOccurrences(
            of: "(?<=[0-9])\\u066C(?=[0-9]{3}(?![0-9]))", with: "", options: .regularExpression
        )
    }

    /// Judge one typed rate.
    ///
    /// - `.success(nil)` — the field is empty, i.e. no rate. This is what CLEARS
    ///   a stored one, and it is the resting state of most listings.
    /// - `.success(rate)` — a real nightly rate, rounded to whole EGP the way
    ///   the server stores it.
    /// - `.failure` — the host typed something that is not a price.
    static func checkPrice(_ text: String) -> Result<Double?, Problem> {
        let trimmed = toAsciiPrice(text).trimmingCharacters(in: .whitespaces)
        if trimmed.isEmpty { return .success(nil) }
        guard let value = Double(trimmed), value.isFinite else { return .failure(.notANumber) }
        guard value > 0 else { return .failure(.notPositive) }
        return .success(value.rounded())
    }

    /// Judge the twelve month fields together, in calendar order.
    ///
    /// Answers only the months the host actually priced — a blank month has no
    /// opinion and falls through to the base nightly price, so it is dropped
    /// rather than reported. Keys outside 1…12 are dropped too: the pricing
    /// ladder can never reach them, so there is nothing to tell the host.
    ///
    /// Ordered so the month reported back is the FIRST bad one on the screen
    /// rather than whichever the dictionary happened to enumerate first — the
    /// host reads their form top to bottom.
    static func checkMonths(_ months: [String: String]) -> Result<[String: Double], MonthFailure> {
        var out: [String: Double] = [:]
        for month in 1...12 {
            let key = String(month)
            guard let text = months[key] else { continue }
            switch checkPrice(text) {
            case .failure(let problem):
                return .failure(MonthFailure(month: month, problem: problem))
            case .success(let value):
                if let value { out[key] = value }
            }
        }
        return .success(out)
    }

    /// Any one weekend rate the host charges, or nil when there is none: what
    /// `WeekendSchedule.resolve` needs as its price, since the days matter as soon
    /// as EITHER the flat rate or a single month's weekend rate is set. Twin of
    /// `anyWeekendRate` in `listing-pricing-core.ts`.
    static func anyWeekendRate(_ flat: Double?, _ months: [String: Double]) -> Double? {
        if let flat, flat > 0 { return flat }
        return months.values.first { $0 > 0 }
    }

    /// Which month, if any, the host has to fix right now — the question the
    /// month rows ask themselves as they render, so a bad field is marked where
    /// it is rather than only when Save is pressed.
    static func failingMonth(_ months: [String: String]) -> MonthFailure? {
        if case .failure(let failure) = checkMonths(months) { return failure }
        return nil
    }
}
