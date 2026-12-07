import Foundation

/// Check-in / check-out times a host sets on a listing — the Swift mirror of
/// quickin-backend's `check-times-core.ts`.
///
/// Stored and sent as 24-hour `"HH:MM"` text; the backend defaults them to
/// 14:00 / 12:00 for every listing. Pure Foundation (no SwiftUI), so
/// `Tests/run.sh` can compile it on its own.
enum CheckTimes {
    static let defaultCheckIn = "14:00"
    static let defaultCheckOut = "12:00"

    /// `"HH:MM"` (hour padded, seconds dropped), or `nil` when not a valid time.
    static func normalize(_ raw: String?) -> String? {
        guard let raw else { return nil }
        let parts = raw.trimmingCharacters(in: .whitespaces).split(separator: ":", omittingEmptySubsequences: false)
        guard parts.count == 2 || parts.count == 3 else { return nil }
        guard (1...2).contains(parts[0].count), parts[1].count == 2,
              parts.count == 2 || parts[2].count == 2,
              parts.allSatisfy({ $0.allSatisfy { $0.isASCII && $0.isNumber } }),
              let h = Int(parts[0]), let m = Int(parts[1]) else { return nil }
        let s = parts.count == 3 ? Int(parts[2]) ?? 99 : 0
        guard h <= 23, m <= 59, s <= 59 else { return nil }
        return String(format: "%02d:%02d", h, m)
    }

    /// Hour and minute of a stored value, falling back to `fallback` when unreadable.
    static func components(_ raw: String?, fallback: String) -> (hour: Int, minute: Int) {
        let v = normalize(raw) ?? fallback
        let p = v.split(separator: ":").compactMap { Int($0) }
        return (p.first ?? 0, p.count > 1 ? p[1] : 0)
    }

    /// `"HH:MM"` from an hour and minute.
    static func value(hour: Int, minute: Int) -> String {
        String(format: "%02d:%02d", max(0, min(23, hour)), max(0, min(59, minute)))
    }

    /// A `Date` today at that time, for a SwiftUI `DatePicker(.hourAndMinute)`.
    static func date(_ raw: String?, fallback: String, calendar: Calendar = .current) -> Date {
        let c = components(raw, fallback: fallback)
        return calendar.date(bySettingHour: c.hour, minute: c.minute, second: 0, of: Date()) ?? Date()
    }

    /// The `"HH:MM"` a `DatePicker` date stands for.
    static func value(from date: Date, calendar: Calendar = .current) -> String {
        let c = calendar.dateComponents([.hour, .minute], from: date)
        return value(hour: c.hour ?? 0, minute: c.minute ?? 0)
    }

    /// The time in the reader's locale — "2:00 PM" in en_US, "14:00" in fr_FR.
    static func display(_ raw: String?, fallback: String, localeIdentifier: String) -> String {
        let c = components(raw, fallback: fallback)
        var cal = Calendar(identifier: .gregorian)
        cal.timeZone = TimeZone(identifier: "UTC")!
        let date = cal.date(from: DateComponents(year: 2000, month: 1, day: 1, hour: c.hour, minute: c.minute)) ?? Date()
        let f = DateFormatter()
        f.locale = Locale(identifier: localeIdentifier)
        f.timeZone = cal.timeZone
        f.setLocalizedDateFormatFromTemplate("jmm")
        return f.string(from: date)
    }
}
