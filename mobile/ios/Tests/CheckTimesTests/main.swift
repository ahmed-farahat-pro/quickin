// Unit tests for Sources/CheckTimes.swift — the Swift mirror of quickin-backend's
// check-times-core.ts (listing check-in / check-out times).
//
//     cd mobile/ios && ./Tests/run.sh
import Foundation

var failures = 0
var checks = 0

func check(_ condition: Bool, _ label: String) {
    checks += 1
    if condition { print("  PASS \(label)") } else { print("  FAIL \(label)"); failures += 1 }
}

print("Defaults")
check(CheckTimes.defaultCheckIn == "14:00", "check-in defaults to 14:00")
check(CheckTimes.defaultCheckOut == "12:00", "check-out defaults to 12:00")

print("normalize")
check(CheckTimes.normalize("14:00") == "14:00", "HH:MM passes")
check(CheckTimes.normalize("9:05") == "09:05", "H:MM is padded")
check(CheckTimes.normalize("23:59:00") == "23:59", "seconds dropped")
check(CheckTimes.normalize("00:00") == "00:00", "midnight")
for bad in ["24:00", "12:60", "", "noon", "1200", "12:5", "2:00 PM", "-1:00"] {
    check(CheckTimes.normalize(bad) == nil, "refuses \"\(bad)\"")
}
check(CheckTimes.normalize(nil) == nil, "refuses nil")

print("components / value")
check(CheckTimes.components("15:30", fallback: "14:00") == (15, 30), "reads hour and minute")
check(CheckTimes.components("garbage", fallback: "12:00") == (12, 0), "falls back")
check(CheckTimes.value(hour: 7, minute: 5) == "07:05", "pads")
var cal = Calendar(identifier: .gregorian)
cal.timeZone = TimeZone(identifier: "UTC")!
check(CheckTimes.value(from: CheckTimes.date("16:45", fallback: "14:00", calendar: cal), calendar: cal) == "16:45", "date round-trips")

print("display")
let en = CheckTimes.display("14:00", fallback: "14:00", localeIdentifier: "en_US")
check(en.contains("2:00") && en.uppercased().contains("PM"), "en_US is 12-hour (\(en))")
let fr = CheckTimes.display("14:00", fallback: "14:00", localeIdentifier: "fr_FR")
check(fr.contains("14"), "fr_FR is 24-hour (\(fr))")
let fb = CheckTimes.display(nil, fallback: "12:00", localeIdentifier: "en_US")
check(fb.contains("12:00"), "nil shows the fallback (\(fb))")

print("\n\(checks - failures)/\(checks) checks passed")
exit(failures == 0 ? 0 : 1)
