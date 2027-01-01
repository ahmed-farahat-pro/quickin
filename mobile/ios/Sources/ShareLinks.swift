import Foundation

/// Central builder for the web/share URLs and incoming deep-link parsing.
///
/// Shared links always point at the **web domain** (`www.quickin-eg.com`)
/// so they open the website when the app isn't installed, and open the **app**
/// (Universal Link) when it is. We also accept the custom `quickin://` scheme as
/// a no-server-config fallback (e.g. `quickin://explore/<id>`).
///
/// Every share URL is derived from a single `webBase` constant so the domain
/// lives in exactly one place.
enum AppLinks {
    /// The public website base. No trailing slash.
    static let webBase = "https://www.quickin-eg.com"

    /// Every host whose links open the app; each `www`/vercel host needs its own
    /// `applinks:` entry in project.yml. The vercel.app address is what links
    /// shared from older versions carry. The bare domain only redirects to
    /// `www`, so iOS cannot verify it, but it still parses.
    static let webHosts: Set<String> = ["www.quickin-eg.com", "quickin-eg.com", "quickin-frontend.vercel.app"]

    /// Locale prefixes the website puts in front of its paths (`/en/explore/<id>`).
    static let webLocales: Set<String> = ["en", "ar", "fr", "es"]

    /// The custom URL scheme registered in the Info.plist (`CFBundleURLTypes`).
    /// Used for the `quickin://…` fallback that needs no server-side AASA file.
    static let customScheme = "quickin"

    // MARK: - Outgoing share URLs

    /// Web URL for a listing: `https://…/explore/{id}`.
    static func listing(_ id: String) -> URL {
        url(path: "explore", id: id)
    }

    /// Web URL for a reservation: `https://…/reservation/{id}`.
    static func reservation(_ id: String) -> URL {
        url(path: "reservation", id: id)
    }

    /// Build a web URL from `webBase`, a path segment and an id. The id is
    /// percent-encoded so unusual ids never produce a malformed URL. Falls back
    /// to the bare `webBase` if (somehow) the encoded string can't form a URL.
    private static func url(path: String, id: String) -> URL {
        let encoded = id.addingPercentEncoding(withAllowedCharacters: .urlPathAllowed) ?? id
        return URL(string: "\(webBase)/\(path)/\(encoded)") ?? URL(string: webBase)!
    }

    // MARK: - Incoming link parsing

    /// A destination parsed from an incoming Universal Link or custom-scheme URL.
    enum Destination: Equatable {
        case listing(id: String)
        case reservation(id: String)
    }

    /// Leading keywords of links to the retired Services (experiences)
    /// feature: `/services/<id>`, `/service/<id>` and `/subscriptions`. Old
    /// shares, Universal Links and notifications may still carry them; they no
    /// longer resolve to anything and open Explore instead.
    static let retiredKeywords: Set<String> = ["services", "service", "subscriptions"]

    /// True for one of OUR links that points at a retired feature (see
    /// `retiredKeywords`) — the caller sends the user to Explore.
    static func isRetired(_ url: URL) -> Bool {
        guard let first = pathTokens(from: url)?.first else { return false }
        return retiredKeywords.contains(first.lowercased())
    }

    /// Parse an incoming URL into a `Destination`, or `nil` for anything we don't
    /// recognise (so the caller can just open the app normally — no crash).
    ///
    /// Handles both shapes:
    ///   • Universal Link  — `https://www.quickin-eg.com/explore/<id>`
    ///   • Ad link         — `https://www.quickin-eg.com/l/<id>`
    ///   • Custom scheme   — `quickin://explore/<id>` (host = "explore", path = "/<id>")
    ///
    /// The leading keyword may appear as either the first path component (web) or
    /// the URL host (custom scheme), so we normalise both into a token list.
    static func destination(from url: URL) -> Destination? {
        guard let tokens = pathTokens(from: url) else { return nil }
        guard tokens.count >= 2 else { return nil }
        let keyword = tokens[0].lowercased()
        let id = tokens[1].removingPercentEncoding ?? tokens[1]
        guard !id.isEmpty else { return nil }

        switch keyword {
        case "explore", "listings", "listing", "l":
            return .listing(id: id)
        case "reservation", "reservations":
            return .reservation(id: id)
        default:
            return nil
        }
    }

    /// The ordered, non-empty path tokens of one of OUR links, or `nil` for a
    /// URL that isn't ours (another host, another scheme — e.g. the Google OAuth
    /// redirect handled elsewhere).
    ///
    /// The leading keyword may appear as either the first path component (web)
    /// or the URL host (custom scheme), so both are normalised into one list:
    ///   • `https://www.quickin-eg.com/explore/<id>`         → ["explore", "<id>"]
    ///   • `https://www.quickin-eg.com/en/explore/<id>`      → ["explore", "<id>"]
    ///   • `quickin://explore/<id>`                            → ["explore", "<id>"]
    ///   • `quickin://host`                                    → ["host"]
    ///
    /// Shared with `NotificationLinkRules`, which also routes keyword-only
    /// links (`/host`, `/account`) that carry no id.
    static func pathTokens(from url: URL) -> [String]? {
        let scheme = url.scheme?.lowercased()
        let isWeb = (scheme == "https" || scheme == "http")
            && webHosts.contains(url.host?.lowercased() ?? "")
        let isCustom = scheme == customScheme
        guard isWeb || isCustom else { return nil }

        var tokens: [String] = []
        if isCustom, let host = url.host, !host.isEmpty {
            tokens.append(host)
        }
        tokens.append(contentsOf: url.pathComponents.filter { $0 != "/" && !$0.isEmpty })
        if isWeb, let first = tokens.first, webLocales.contains(first.lowercased()) {
            tokens.removeFirst()
        }
        return tokens
    }
}
