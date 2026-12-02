import SwiftUI

/// A phone field with a country-code button in front of it: flag + `+20`, and
/// tapping it opens a searchable sheet of every country with its flag and code.
///
/// Used by sign-up (Guest and Host), "Complete your account", the host
/// application and profile settings — the same picker the website shows. The
/// bound `phone` is one string, `+<dial> <national>` (`PhoneCountryRules.join`),
/// so every form keeps validating and sending exactly what it did before.
///
/// The number itself always reads left-to-right, also under Arabic RTL.
struct PhoneCountryField: View {
    @EnvironmentObject private var loc: LocalizationManager

    let title: String
    var systemImage: String = "phone.fill"
    @Binding var phone: String
    var isInvalid: Bool = false
    /// Card rows use a `Label` title; the sign-up form uses plain caption text.
    var labelStyle: LabelStyleKind = .label

    enum LabelStyleKind { case label, plain }

    @State private var iso: String
    @State private var national: String
    /// What this field last handed the form, so its own echo through `phone`
    /// isn't mistaken for the form changing the value.
    @State private var lastEmitted: String?
    @State private var showSheet = false
    @FocusState private var numberFocused: Bool

    init(
        title: String,
        systemImage: String = "phone.fill",
        phone: Binding<String>,
        isInvalid: Bool = false,
        labelStyle: LabelStyleKind = .label
    ) {
        self.title = title
        self.systemImage = systemImage
        self._phone = phone
        self.isInvalid = isInvalid
        self.labelStyle = labelStyle
        let parts = PhoneCountryRules.split(phone.wrappedValue)
        _iso = State(initialValue: parts.iso)
        _national = State(initialValue: parts.national)
    }

    private var selected: PhoneCountryRules.DialCountry {
        PhoneCountryRules.country(iso) ?? PhoneCountryRules.country(PhoneCountryRules.defaultISO)!
    }

    private var selectedName: String {
        Locale(identifier: loc.lang.localeIdentifier).localizedString(forRegionCode: selected.iso) ?? selected.iso
    }

    var body: some View {
        VStack(alignment: .leading, spacing: 6) {
            switch labelStyle {
            case .label:
                Label(title, systemImage: systemImage)
                    .font(.caption.weight(.semibold))
                    .foregroundStyle(Color.qkMuted)
            case .plain:
                Text(title)
                    .font(.caption).fontWeight(.semibold)
                    .foregroundStyle(Color.qkMuted)
            }

            HStack(spacing: 0) {
                Button {
                    showSheet = true
                } label: {
                    HStack(spacing: 6) {
                        Text(PhoneCountryRules.flag(selected.iso)).font(.system(size: 20))
                        Text("+\(selected.dial)")
                            .monospacedDigit()
                            .foregroundStyle(Color.qkInk)
                        Image(systemName: "chevron.down")
                            .font(.system(size: 11, weight: .semibold))
                            .foregroundStyle(Color.qkMuted)
                    }
                    .padding(.horizontal, 12)
                    .frame(maxHeight: .infinity)
                    .contentShape(Rectangle())
                }
                .buttonStyle(.plain)
                .accessibilityLabel(loc.t("phoneCountry.label"))
                .accessibilityValue("\(selectedName), +\(selected.dial)")
                .accessibilityHint(loc.t("phoneCountry.change"))

                Rectangle()
                    .fill(Color.qkInk.opacity(0.1))
                    .frame(width: 1)
                    .padding(.vertical, 10)

                // Every keystroke goes through `onNationalTyped` in the setter, not
                // an `onChange` that writes the text back: rewriting a focused
                // field from its own change handler makes UIKit drop the next
                // characters while someone is still typing.
                TextField(
                    iso == "EG" ? "10 1234 5678" : "",
                    text: Binding(get: { national }, set: { onNationalTyped($0) })
                )
                    .textContentType(.telephoneNumber)
                    .keyboardType(.phonePad)
                    .textInputAutocapitalization(.never)
                    .autocorrectionDisabled(true)
                    .focused($numberFocused)
                    .foregroundStyle(Color.qkInk)
                    .multilineTextAlignment(.leading)
                    .padding(.horizontal, 12)
                    .accessibilityLabel(title)
            }
            .environment(\.layoutDirection, .leftToRight)
            .frame(height: 48)
            .background(Color.qkCream)
            .clipShape(RoundedRectangle(cornerRadius: 14, style: .continuous))
            .overlay(
                RoundedRectangle(cornerRadius: 14, style: .continuous)
                    .strokeBorder(
                        isInvalid ? Color.qkBurgundy : Color.qkInk.opacity(0.1),
                        lineWidth: isInvalid ? 1.5 : 1
                    )
            )
        }
        .onChange(of: phone) { _, newValue in
            // The form changed the value itself (profile loaded, reset): re-read
            // it — but not our own echo, which would undo a trunk 0 still shown.
            if newValue != lastEmitted, newValue != composed() {
                let parts = PhoneCountryRules.split(newValue, fallback: iso)
                iso = parts.iso
                national = parts.national
            }
        }
        .onChange(of: numberFocused) { _, focused in
            // Tidy `+971 50…` down to `50…` once the field is left — never while
            // it has focus, where rewriting the text makes UIKit drop keystrokes.
            if !focused, let parts = typedInternational() {
                national = parts.national
                emit()
            }
        }
        .sheet(isPresented: $showSheet) {
            PhoneCountrySheet(selectedISO: iso) { picked in
                // A code typed into the box loses to one picked from the list.
                if typedInternational() != nil {
                    national = PhoneCountryRules.digits(national)
                    national = String(national.dropFirst(PhoneCountryRules.country(iso)?.dial.count ?? 0))
                }
                iso = picked
                emit()
                showSheet = false
                numberFocused = true
            }
            .environmentObject(loc)
        }
    }

    /// The box holds a full international number (`+971…` / `00971…`) whose
    /// code we recognise: the country it names and the number after the code.
    private func typedInternational() -> (iso: String, national: String)? {
        let compact = national.replacingOccurrences(of: " ", with: "")
        guard compact.hasPrefix("+") || compact.hasPrefix("00") else { return nil }
        let parts = PhoneCountryRules.split(national, fallback: iso)
        return parts.national != PhoneCountryRules.digits(national) ? parts : nil
    }

    /// The value the form gets: the picked code + the number, or — while a full
    /// international number sits in the box — that number in its own right.
    private func composed() -> String {
        if let parts = typedInternational() {
            return PhoneCountryRules.join(iso: parts.iso, national: parts.national)
        }
        return PhoneCountryRules.join(iso: iso, national: national)
    }

    private func onNationalTyped(_ raw: String) {
        // Only ever store what was typed (minus anything that isn't part of a
        // phone number): the text is never rewritten under the cursor.
        national = PhoneRules.filterAccountInput(raw)
        // A full international number typed or pasted picks its own country, so
        // `+966 50…` shows Saudi Arabia's flag instead of being read as `+20 966…`.
        if let parts = typedInternational() { iso = parts.iso }
        emit()
    }

    private func emit() {
        let joined = composed()
        lastEmitted = joined
        if joined != phone { phone = joined }
    }
}

/// The searchable list behind `PhoneCountryField`: flag, name in the app's
/// language, and dialing code. Search matches either language, the ISO code or
/// the code itself.
private struct PhoneCountrySheet: View {
    @EnvironmentObject private var loc: LocalizationManager
    @Environment(\.dismiss) private var dismiss

    let selectedISO: String
    let onPick: (String) -> Void
    @State private var query = ""

    private var all: [PhoneCountryRules.Named] {
        PhoneCountryRules.named(localeIdentifier: loc.lang.localeIdentifier)
    }

    var body: some View {
        let results = PhoneCountryRules.search(all, query)
        NavigationStack {
            ScrollViewReader { proxy in
                List {
                    ForEach(results) { item in
                        Button {
                            onPick(item.country.iso)
                        } label: {
                            HStack(spacing: 12) {
                                Text(PhoneCountryRules.flag(item.country.iso)).font(.system(size: 22))
                                Text(item.name)
                                    .foregroundStyle(Color.qkInk)
                                    .fontWeight(item.country.iso == selectedISO ? .semibold : .regular)
                                    .lineLimit(1)
                                Spacer(minLength: 8)
                                Text("+\(item.country.dial)")
                                    .monospacedDigit()
                                    .foregroundStyle(Color.qkMuted)
                                    .environment(\.layoutDirection, .leftToRight)
                                if item.country.iso == selectedISO {
                                    Image(systemName: "checkmark")
                                        .font(.system(size: 14, weight: .semibold))
                                        .foregroundStyle(Color.qkBurgundy)
                                }
                            }
                            .frame(minHeight: 32)
                            .contentShape(Rectangle())
                        }
                        .buttonStyle(.plain)
                        .id(item.country.iso)
                        .listRowBackground(Color.qkSurface)
                    }
                    if results.isEmpty {
                        Text(loc.t("phoneCountry.noResults"))
                            .foregroundStyle(Color.qkMuted)
                            .listRowBackground(Color.clear)
                    }
                }
                .onAppear { proxy.scrollTo(selectedISO, anchor: .center) }
            }
            .scrollContentBackground(.hidden)
            .background(LinearGradient.qkPageWash.ignoresSafeArea())
            .searchable(
                text: $query,
                placement: .navigationBarDrawer(displayMode: .always),
                prompt: loc.t("phoneCountry.search")
            )
            .navigationTitle(loc.t("phoneCountry.label"))
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button(loc.t("common.cancel")) { dismiss() }
                        .tint(.qkBurgundy)
                }
            }
            .tint(.qkBurgundy)
        }
        .presentationDetents([.medium, .large])
    }
}
