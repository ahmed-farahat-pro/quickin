import Foundation

/// Profile completion (2026-12-02) — the Swift side of the backend's
/// `profile-completion-core.ts`. EVERY account, whenever it was created, must
/// have a full name, a phone, an ID on file (pending counts) and — approved
/// hosts only — a payout destination. Until then the app holds the user on the
/// blocking "Complete your profile" screen (only the missing fields, plus a way
/// out to their existing bookings), and the API refuses booking, listing
/// create/republish, comments and host applications with
/// `403 { code: "profile_incomplete", missing }`.
///
/// Pure value logic (Foundation only) so `Tests/run.sh` can compile it alone.

enum ProfileField: String, CaseIterable, Hashable {
    case fullName = "full_name"
    case phone
    case idDocument = "id_document"
    case payout
}

/// `profile_complete` + `profile_missing` off an auth user payload. Decoded
/// TOLERANTLY: an older backend sends neither, and that account must read as
/// complete so nobody is locked out by a missing field.
struct ProfileCompletion: Codable, Equatable {
    var complete: Bool
    /// In form order (`ProfileField.allCases`), unknown values dropped.
    var missing: [ProfileField]

    static let complete = ProfileCompletion(complete: true, missing: [])

    enum CodingKeys: String, CodingKey {
        case complete = "profile_complete"
        case missing = "profile_missing"
    }

    init(complete: Bool, missing: [ProfileField]) {
        self.complete = complete
        self.missing = ProfileCompletion.ordered(missing)
    }

    init(from decoder: Decoder) throws {
        let c = try decoder.container(keyedBy: CodingKeys.self)
        complete = (try? c.decodeIfPresent(Bool.self, forKey: .complete)) ?? true
        let raw = (try? c.decodeIfPresent([String].self, forKey: .missing)) ?? []
        missing = ProfileCompletion.ordered(raw.compactMap(ProfileField.init(rawValue:)))
    }

    func encode(to encoder: Encoder) throws {
        var c = encoder.container(keyedBy: CodingKeys.self)
        try c.encode(complete, forKey: .complete)
        try c.encode(missing.map(\.rawValue), forKey: .missing)
    }

    private static func ordered(_ fields: [ProfileField]) -> [ProfileField] {
        ProfileField.allCases.filter(fields.contains)
    }

    /// The blocking "Complete your profile" screen is owed.
    var needsCompletion: Bool { !complete }

    func wants(_ field: ProfileField) -> Bool { missing.contains(field) }
}

/// The API's refusal of a gated action: `403 { error, code: "profile_incomplete", missing }`.
enum ProfileIncompleteBlock {
    static let code = "profile_incomplete"

    /// The server's message, or nil when this wasn't the profile refusal.
    static func parse(status: Int, data: Data) -> String? {
        guard status == 403,
              let object = try? JSONSerialization.jsonObject(with: data) as? [String: Any],
              object["code"] as? String == code else { return nil }
        return (object["error"] as? String)?.trimmingCharacters(in: .whitespacesAndNewlines) ?? ""
    }
}

/// Which completion screen (if any) the app root holds the user on. The Google
/// "Complete your account" flow (role + identity) wins over the profile one.
enum CompletionScreen: Equatable {
    case account
    case profile

    static func owed(identityNeedsCompletion: Bool, profile: ProfileCompletion) -> CompletionScreen? {
        if identityNeedsCompletion { return .account }
        if profile.needsCompletion { return .profile }
        return nil
    }
}

extension Notification.Name {
    /// Posted when an API answered `403 { code: "profile_incomplete" }`.
    static let qkProfileIncomplete = Notification.Name("qkProfileIncomplete")
}
