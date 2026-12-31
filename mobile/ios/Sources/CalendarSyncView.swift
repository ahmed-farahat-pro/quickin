import SwiftUI

/// Calendar sync (iCal) for one listing: the link other sites import from us,
/// and the calendars we import from them. The native port of the web's
/// `calendar-sync.tsx`, presented as a sheet from `HostCalendarView`.
///
/// The server owns every rule — what a valid link is, how many are allowed,
/// when to refresh — and answers each action with the full settings, so nothing
/// here is patched locally.
struct CalendarSyncView: View {
    let listingID: String
    /// Imported nights may have changed; the calendar underneath should reload.
    let onChanged: () -> Void

    @EnvironmentObject private var loc: LocalizationManager
    @Environment(\.dismiss) private var dismiss

    @State private var settings: CalendarSyncSettings?
    @State private var isBusy = false
    @State private var errorMessage: String?
    @State private var urlText = ""
    @State private var nameText = ""
    @State private var copied = false
    @State private var confirmingReset = false
    @State private var removing: CalendarSyncFeed?

    var body: some View {
        NavigationStack {
            Form {
                Section {
                    Text(loc.t("calendarSync.intro"))
                        .font(.system(size: 14))
                        .foregroundStyle(Theme.muted)
                    if let errorMessage {
                        Text(errorMessage)
                            .font(.system(size: 13, weight: .semibold))
                            .foregroundStyle(Color(hex: 0xB3261E))
                    }
                }
                if let settings {
                    exportSection(settings)
                    feedsSection(settings)
                    addSection
                } else if isBusy {
                    ProgressView().frame(maxWidth: .infinity)
                } else {
                    Button(loc.t("calendarSync.syncNow")) { run { try await $0.calendarSync(listingID: listingID) } }
                }
            }
            .scrollContentBackground(.hidden)
            .background(Theme.cream.ignoresSafeArea())
            .tint(Theme.burgundy)
            .navigationTitle(loc.t("calendarSync.title"))
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button(loc.t("common.done")) { dismiss() }
                }
            }
        }
        // A sheet does not inherit the app's language direction.
        .environment(\.layoutDirection, loc.lang.layoutDirection)
        .task { run { try await $0.calendarSync(listingID: listingID) } }
        .task(id: copied) {
            guard copied else { return }
            try? await Task.sleep(for: .seconds(2.5))
            copied = false
        }
    }

    private func exportSection(_ settings: CalendarSyncSettings) -> some View {
        Section {
            Text(settings.exportURL)
                .font(.system(size: 13, design: .monospaced))
                .lineLimit(2)
                .truncationMode(.middle)
                .textSelection(.enabled)
                .environment(\.layoutDirection, .leftToRight)
            Button(loc.t(copied ? "calendarSync.copied" : "calendarSync.copy")) {
                UIPasteboard.general.string = settings.exportURL
                copied = true
            }
            Button(loc.t("calendarSync.reset"), role: .destructive) { confirmingReset = true }
                .disabled(isBusy)
                .confirmationDialog(
                    loc.t("calendarSync.resetConfirm"), isPresented: $confirmingReset, titleVisibility: .visible
                ) {
                    Button(loc.t("calendarSync.reset"), role: .destructive) {
                        run { try await $0.calendarSync(listingID: listingID, action: .reset) }
                    }
                    Button(loc.t("calendarSync.cancel"), role: .cancel) {}
                }
        } header: {
            Text(loc.t("calendarSync.exportTitle"))
        } footer: {
            Text(loc.t("calendarSync.exportHint"))
        }
    }

    private func feedsSection(_ settings: CalendarSyncSettings) -> some View {
        Section {
            if settings.feeds.isEmpty {
                Text(loc.t("calendarSync.empty")).foregroundStyle(Theme.muted)
            }
            ForEach(settings.feeds) { feedRow($0) }
            if !settings.feeds.isEmpty {
                Button(loc.t(isBusy ? "calendarSync.working" : "calendarSync.syncNow")) {
                    run(changesNights: true) { try await $0.calendarSync(listingID: listingID, action: .sync) }
                }
                .disabled(isBusy)
            }
        } header: {
            Text(loc.t("calendarSync.importTitle"))
        }
        .confirmationDialog(
            loc.t("calendarSync.removeConfirm").replacingOccurrences(of: "{name}", with: removing?.name ?? ""),
            isPresented: Binding(get: { removing != nil }, set: { if !$0 { removing = nil } }),
            titleVisibility: .visible,
            presenting: removing
        ) { feed in
            Button(loc.t("calendarSync.remove"), role: .destructive) {
                run(changesNights: true) { try await $0.calendarSync(listingID: listingID, action: .remove(feedID: feed.id)) }
            }
            Button(loc.t("calendarSync.cancel"), role: .cancel) {}
        }
    }

    private func feedRow(_ feed: CalendarSyncFeed) -> some View {
        HStack(alignment: .top, spacing: 12) {
            VStack(alignment: .leading, spacing: 3) {
                Text(feed.name).font(.system(size: 15, weight: .semibold)).foregroundStyle(Theme.ink)
                Text(feed.site)
                Text(loc.t("calendarSync.blocks").replacingOccurrences(of: "{count}", with: "\(feed.blocks)"))
                if let date = feed.lastSyncedDate {
                    Text(loc.t("calendarSync.lastSynced").replacingOccurrences(of: "{time}", with: timeLabel(date)))
                }
                if let code = feed.lastError {
                    Text(describe(code)).foregroundStyle(Theme.goldDeep)
                }
            }
            .font(.system(size: 12.5))
            .foregroundStyle(Theme.muted)
            Spacer(minLength: 8)
            // Borderless, or the whole form row would become the button.
            Button(loc.t("calendarSync.remove")) { removing = feed }
                .buttonStyle(.borderless)
                .font(.system(size: 13, weight: .semibold))
                .disabled(isBusy)
        }
    }

    private var addSection: some View {
        Section {
            TextField(loc.t("calendarSync.urlLabel"), text: $urlText)
                .keyboardType(.URL)
                .textInputAutocapitalization(.never)
                .autocorrectionDisabled()
            TextField(loc.t("calendarSync.nameLabel"), text: $nameText)
            Button(loc.t(isBusy ? "calendarSync.working" : "calendarSync.add")) {
                let url = urlText, name = nameText
                run(changesNights: true) {
                    let result = try await $0.calendarSync(listingID: listingID, action: .add(url: url, name: name))
                    urlText = ""
                    nameText = ""
                    return result
                }
            }
            .disabled(isBusy || urlText.trimmingCharacters(in: .whitespaces).isEmpty)
        } header: {
            Text(loc.t("calendarSync.importHint")).textCase(nil)
        } footer: {
            Text(loc.t("calendarSync.delay"))
        }
    }

    /// Run one request and show whatever settings the server answers with.
    private func run(
        changesNights: Bool = false,
        _ request: @escaping @MainActor (BookingService) async throws -> CalendarSyncSettings
    ) {
        guard !isBusy else { return }
        isBusy = true
        errorMessage = nil
        Task { @MainActor in
            defer { isBusy = false }
            do {
                settings = try await request(BookingService.shared)
                if changesNights { onChanged() }
            } catch BookingError.notSignedIn {
                errorMessage = loc.t("calendar.errors.signIn")
            } catch let error as CalendarSyncError {
                errorMessage = describe(error.code)
            } catch {
                errorMessage = describe(nil)
            }
        }
    }

    /// A code this version doesn't know reads as the general failure.
    private func describe(_ code: String?) -> String {
        guard let code else { return loc.t("calendarSync.errors.failed") }
        let key = "calendarSync.errors.\(code)"
        let text = loc.t(key)
        return text == key ? loc.t("calendarSync.errors.failed") : text
    }

    private func timeLabel(_ date: Date) -> String {
        date.formatted(Date.FormatStyle(date: .abbreviated, time: .shortened, locale: Locale(identifier: loc.lang.rawValue)))
    }
}
