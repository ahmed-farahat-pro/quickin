import Foundation

var failures = 0
func check(_ condition: Bool, _ label: String) {
    if condition { print("  ✓ \(label)") } else { failures += 1; print("  ✗ \(label)") }
}
func decode(_ json: String) -> ProfileCompletion? {
    try? JSONDecoder().decode(ProfileCompletion.self, from: Data(json.utf8))
}

print("\nProfileCompletion — tolerant decoding")
check(decode(#"{"id":"u1"}"#) == ProfileCompletion.complete, "an older backend reads as complete")
check(decode(#"{"profile_complete":null}"#)?.needsCompletion == false, "a null flag never locks anyone out")
let owed = decode(#"{"profile_complete":false,"profile_missing":["payout","weird","phone","full_name"]}"#)
check(owed?.needsCompletion == true, "profile_complete:false needs completion")
check(owed?.missing == [.fullName, .phone, .payout], "missing comes back in form order, unknown dropped")
check(owed?.wants(.idDocument) == false && owed?.wants(.phone) == true, "wants() reads the list")
if let o = owed, let data = try? JSONEncoder().encode(o) {
    check(try! JSONDecoder().decode(ProfileCompletion.self, from: data) == o, "encode → decode round-trips (the qk_user cache)")
}

print("\nProfileIncompleteBlock — switches on code only")
let body = Data(#"{"error":"Please complete your profile","code":"profile_incomplete","missing":["phone"]}"#.utf8)
check(ProfileIncompleteBlock.parse(status: 403, data: body) == "Please complete your profile", "403 + code → the message")
check(ProfileIncompleteBlock.parse(status: 400, data: body) == nil, "another status is not the refusal")
check(ProfileIncompleteBlock.parse(status: 403, data: Data(#"{"error":"profile_incomplete"}"#.utf8)) == nil, "the message is never parsed")

print("\nCompletionScreen — which screen holds the user")
let incomplete = ProfileCompletion(complete: false, missing: [.phone])
check(CompletionScreen.owed(identityNeedsCompletion: true, profile: incomplete) == .account, "the Google flow wins")
check(CompletionScreen.owed(identityNeedsCompletion: false, profile: incomplete) == .profile, "a legacy account gets the profile screen")
check(CompletionScreen.owed(identityNeedsCompletion: false, profile: .complete) == nil, "nothing owed → no screen")

if failures > 0 { print("\n\(failures) failed"); exit(1) }
print("\nAll passed")
