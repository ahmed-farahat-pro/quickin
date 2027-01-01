import SwiftUI

/// Makes its label open one of the host's own listings, for the host screens that
/// only know the listing's id: a booking card and an earnings row. The listing
/// opens as a guest sees it, the same preview `HostListingRow` offers.
///
/// Without an id (an older backend) the label is shown as is and does nothing.
struct HostListingLink<Label: View>: View {
    // Held to hand on to the sheet, whose `ListingDetailView` reads all of them.
    @EnvironmentObject private var loc: LocalizationManager
    @EnvironmentObject private var auth: AuthStore
    @EnvironmentObject private var wishlist: WishlistStore
    @EnvironmentObject private var currency: CurrencyManager
    let listingID: String?
    @ViewBuilder let label: () -> Label

    @State private var preview: Listing?
    @State private var isLoading = false
    @State private var failed = false

    var body: some View {
        if let listingID, !listingID.isEmpty {
            Button {
                Task { await open(listingID) }
            } label: {
                label()
                    .opacity(isLoading ? 0.5 : 1)
                    .overlay {
                        if isLoading { ProgressView().tint(.qkBurgundy) }
                    }
                    .contentShape(Rectangle())
            }
            .buttonStyle(.qkTap)
            .disabled(isLoading)
            .accessibilityHint(loc.t("preview.guest.action"))
            .alert(loc.t("preview.guest.failed"), isPresented: $failed) {
                Button(loc.t("common.done"), role: .cancel) {}
            }
            .sheet(item: $preview) { listing in
                NavigationStack {
                    ListingDetailView(listing: listing, previewAsGuest: true)
                        .navigationDestination(for: Listing.self) {
                            ListingDetailView(listing: $0, previewAsGuest: true)
                        }
                        .toolbar {
                            ToolbarItem(placement: .cancellationAction) {
                                Button(loc.t("common.done")) { preview = nil }
                                    .tint(.qkBurgundy)
                            }
                        }
                        .environmentObject(loc)
                        .environmentObject(auth)
                        .environmentObject(wishlist)
                        .environmentObject(currency)
                }
            }
        } else {
            label()
        }
    }

    private func open(_ id: String) async {
        isLoading = true
        defer { isLoading = false }
        do {
            preview = try await SupabaseService.shared.fetchListing(id: id)
        } catch {
            failed = true
        }
    }
}

/// A listing's cover photo at the size the host's booking and earnings rows use.
struct HostListingThumb: View {
    let url: String?

    var body: some View {
        ListingImageView(url: url, placeholderLabel: "", placeholderIconSize: 18)
            .frame(width: 56, height: 56)
            .clipShape(RoundedRectangle(cornerRadius: 12, style: .continuous))
            .accessibilityHidden(true)
    }
}
