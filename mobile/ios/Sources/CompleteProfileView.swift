import SwiftUI

/// "Complete your profile" (2026-12-02) — the blocking screen for an account
/// that is missing mandatory information (`ProfileCompletionRules`): full name,
/// phone, an ID document, and — approved hosts only — a payout destination.
/// Shows ONLY the missing fields and posts them to
/// `POST /api/local/account/profile-completion`; the `/api/auth/me` re-read
/// that follows lifts the screen once nothing is owed.
///
/// A "My trips" / "My reservations" link opens the user's existing bookings in
/// a sheet, so work already in flight (paying, accepting a request) keeps going.
struct CompleteProfileView: View {
    @EnvironmentObject private var auth: AuthStore
    @EnvironmentObject private var loc: LocalizationManager
    @StateObject private var draft = IdentityDocumentDraft()
    @State private var fullName = ""
    @State private var nameError: String?
    @State private var payout = PayoutService.Draft()
    @State private var payoutError: String?
    @State private var errorMessage: String?
    @State private var isSubmitting = false
    @State private var showingBookings = false

    private var profile: ProfileCompletion { auth.user?.profile ?? .complete }
    private var isHost: Bool { auth.user?.isHost == true }

    var body: some View {
        ZStack {
            LinearGradient.qkPageWash.ignoresSafeArea()
            ScrollView {
                VStack(alignment: .leading, spacing: 20) {
                    VStack(alignment: .leading, spacing: 8) {
                        Image(systemName: "person.crop.circle.badge.exclamationmark")
                            .font(.system(size: 30, weight: .semibold))
                            .foregroundStyle(Color.qkBurgundy)
                        Text(loc.t("profileGate.title"))
                            .font(.system(.title2, design: .serif).weight(.bold))
                            .foregroundStyle(Color.qkInk)
                        Text(loc.t("profileGate.message"))
                            .font(.subheadline)
                            .foregroundStyle(Color.qkMuted)
                            .fixedSize(horizontal: false, vertical: true)
                    }

                    if profile.wants(.fullName) {
                        nameField
                            .padding(18)
                            .qkCard(lifts: false)
                    }

                    if profile.wants(.phone) || profile.wants(.idDocument) {
                        IdentityDocumentFields(
                            draft: draft,
                            showPhone: profile.wants(.phone),
                            showDocument: profile.wants(.idDocument),
                            disabled: isSubmitting
                        )
                        .padding(18)
                        .qkCard(lifts: false)
                    }

                    if profile.wants(.payout) {
                        VStack(alignment: .leading, spacing: 8) {
                            Text(loc.t("profileGate.payoutTitle"))
                                .font(.headline)
                                .foregroundStyle(Color.qkInk)
                            PayoutDraftForm(draft: $payout, onMethodChange: { payoutError = nil })
                            if let payoutError {
                                Text(payoutError)
                                    .font(.footnote)
                                    .foregroundStyle(Color.qkBurgundy)
                            }
                        }
                    }

                    if let errorMessage {
                        Text(errorMessage)
                            .font(.footnote)
                            .foregroundStyle(Color.qkBurgundy)
                            .frame(maxWidth: .infinity, alignment: .leading)
                    }

                    Button {
                        Task { await submit() }
                    } label: {
                        QKPrimaryButtonLabel(title: loc.t("profileGate.submit"), isLoading: isSubmitting)
                    }
                    .buttonStyle(QKPressStyle())
                    .disabled(isSubmitting)

                    HStack {
                        linkButton(loc.t(isHost ? "profileGate.escapeHost" : "profileGate.escapeGuest")) {
                            showingBookings = true
                        }
                        linkButton(loc.t("complete.signOut")) { auth.logout() }
                    }
                }
                .padding(.horizontal, 24)
                .padding(.top, 48)
                .padding(.bottom, 32)
                .frame(maxWidth: 480)
                .frame(maxWidth: .infinity)
            }
            .scrollDismissesKeyboard(.interactively)
        }
        .tint(.qkBurgundy)
        .onAppear {
            if fullName.isEmpty { fullName = auth.user?.fullName ?? "" }
        }
        .sheet(isPresented: $showingBookings) {
            Group {
                if isHost { HostReservationsTab() } else { NavigationStack { ReservationsView() } }
            }
            .environmentObject(auth)
            .environmentObject(loc)
        }
    }

    private var nameField: some View {
        VStack(alignment: .leading, spacing: 6) {
            Text(loc.t("profileGate.fullName"))
                .font(.caption).fontWeight(.semibold)
                .foregroundStyle(Color.qkMuted)
            TextField(loc.t("profileGate.fullName"), text: $fullName)
                .textContentType(.name)
                .textInputAutocapitalization(.words)
                .autocorrectionDisabled(true)
                .padding(.horizontal, 14)
                .padding(.vertical, 12)
                .background(Color.qkCream)
                .clipShape(RoundedRectangle(cornerRadius: 14, style: .continuous))
                .overlay(
                    RoundedRectangle(cornerRadius: 14, style: .continuous)
                        .stroke(nameError == nil ? Color.clear : Color.qkBurgundy, lineWidth: 1)
                )
                .onChange(of: fullName) { _, _ in nameError = nil }
            if let nameError {
                Text(nameError).font(.footnote).foregroundStyle(Color.qkBurgundy)
            }
        }
    }

    private func linkButton(_ title: String, action: @escaping () -> Void) -> some View {
        Button(action: action) {
            Text(title)
                .fontWeight(.semibold)
                .frame(maxWidth: .infinity)
                .padding(.vertical, 10)
                .foregroundStyle(Color.qkInk)
                .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
        .disabled(isSubmitting)
    }

    private var payoutIsBlank: Bool {
        payout.method == .instapay
            ? payout.instapayPhone.trimmingCharacters(in: .whitespaces).isEmpty
            : payout.iban.trimmingCharacters(in: .whitespaces).isEmpty
                && payout.accountNumber.trimmingCharacters(in: .whitespaces).isEmpty
    }

    private func validate() -> Bool {
        var ok = true
        if profile.wants(.fullName), let problem = NameRules.problem(with: fullName) {
            nameError = loc.t(problem.messageKey)
            ok = false
        }
        if profile.wants(.phone) || profile.wants(.idDocument) {
            if !draft.validate(includePhone: profile.wants(.phone), includeDocument: profile.wants(.idDocument)) { ok = false }
        }
        if profile.wants(.payout), payoutIsBlank {
            payoutError = loc.t("profileGate.payoutRequired")
            ok = false
        }
        return ok
    }

    private func submit() async {
        errorMessage = nil
        guard validate() else { return }
        var body: [String: Any] = [:]
        if profile.wants(.fullName) { body["full_name"] = NameRules.normalized(fullName) }
        if profile.wants(.phone) { body["phone"] = draft.phone.trimmingCharacters(in: .whitespacesAndNewlines) }
        if profile.wants(.idDocument) {
            guard let payload = draft.makePayload() else {
                errorMessage = loc.t("complete.error")
                return
            }
            for (k, v) in payload.body where k != IdentityField.phone.rawValue { body[k] = v }
        }
        if profile.wants(.payout) { body["payout"] = payout.jsonBody }

        isSubmitting = true
        defer { isSubmitting = false }
        switch await ProfileCompletionService.submit(body: body) {
        case .saved:
            _ = await auth.refreshSession()
        case .notSignedIn:
            auth.logout()
        case .invalid(let message, let fields):
            if let name = fields["full_name"] { nameError = name }
            if let p = fields["payout"] { payoutError = p }
            var idErrors: [IdentityField: String] = [:]
            for (key, text) in fields { if let f = IdentityField(rawValue: key) { idErrors[f] = text } }
            if !idErrors.isEmpty { draft.errors = idErrors }
            if fields.isEmpty { errorMessage = message }
        case .failed(let message):
            errorMessage = message.isEmpty ? loc.t("complete.error") : message
        }
    }
}

/// `POST /api/local/account/profile-completion`.
enum ProfileCompletionService {
    enum Result {
        case saved
        case notSignedIn
        case invalid(message: String, fields: [String: String])
        case failed(String)
    }

    static func submit(body: [String: Any]) async -> Result {
        guard let token = UserDefaults.standard.string(forKey: AuthStore.tokenKey), !token.isEmpty else { return .notSignedIn }
        guard let url = URL(string: Config.apiBaseURL + "/api/local/account/profile-completion") else { return .failed("Invalid server URL.") }
        var request = URLRequest(url: url)
        request.httpMethod = "POST"
        request.timeoutInterval = 60
        request.setValue("application/json", forHTTPHeaderField: "Content-Type")
        request.setValue("application/json", forHTTPHeaderField: "Accept")
        request.setValue("Bearer \(token)", forHTTPHeaderField: "Authorization")
        request.httpBody = try? JSONSerialization.data(withJSONObject: body)
        do {
            let (data, response) = try await URLSession.shared.data(for: request)
            let status = (response as? HTTPURLResponse)?.statusCode ?? 0
            let object = (try? JSONSerialization.jsonObject(with: data) as? [String: Any]) ?? [:]
            let message = (object["error"] as? String) ?? ""
            switch status {
            case 200, 409: return .saved
            case 401: return .notSignedIn
            case 400:
                let fields = (object["fields"] as? [String: Any] ?? [:]).compactMapValues { $0 as? String }
                return .invalid(message: message, fields: fields)
            case 413: return .failed(await MainActor.run { L.t("profileGate.tooLarge") })
            default: return .failed(message.isEmpty ? "Couldn't save your details (\(status))." : message)
            }
        } catch {
            return .failed(error.localizedDescription)
        }
    }
}
