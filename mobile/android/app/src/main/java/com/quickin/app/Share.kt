package com.quickin.app

import android.content.Context
import android.content.Intent
import android.net.Uri

/**
 * Builds the public, shareable web URLs for Quick In entities. Every URL is rooted at
 * [Config.SHARE_WEB_BASE_URL] (the website origin), so a recipient without the app installed
 * lands on the site; with the app installed, the App Links intent-filters in AndroidManifest.xml
 * open the app directly (see [DeepLink] for the inbound parse).
 *
 * The path scheme mirrors the website's routes and the manifest's `pathPrefix`es:
 *   /explore/{id}      → a listing
 *   /reservation/{id}  → a reservation
 *
 * The retired Services feature's `/services/{id}` links are no longer built or honored.
 */
object ShareLinks {
    private val base: String get() = Config.SHARE_WEB_BASE_URL.trimEnd('/')

    fun listing(id: String): String = "$base/explore/${Uri.encode(id)}"
    fun reservation(id: String): String = "$base/reservation/${Uri.encode(id)}"

    /**
     * The public stay-pass page for a reservation, keyed by its human reservation CODE (not the
     * internal id), e.g. `https://www.quickin-eg.com/stay/QK-AB12CD`. This is what the
     * in-app QR encodes so a scan (or a tap on the card) opens the deployed pass page.
     *
     * Returns **null** when there is no usable code. A reservation only gets a code once the host
     * approves it, so an unconfirmed booking has none — and a stay URL must never be fabricated
     * from a missing one (that is what produced the reported `/stay/null`). Blank codes and the
     * literal string `"null"` are both rejected here, at the source, so no caller can build the
     * broken URL even if a bad value slips past [optStringOrNull]. Callers hide the QR / stay link
     * entirely when this is null.
     */
    fun stay(reservationCode: String?): String? {
        val code = reservationCode?.trim()
        if (code.isNullOrEmpty() || code.equals("null", ignoreCase = true)) return null
        return "$base/stay/${Uri.encode(code)}"
    }
}

/**
 * Fires the system share sheet (chooser) to send [text] as `text/plain` from [context].
 * [subject] is carried as `EXTRA_SUBJECT` (used by email / some targets as a title); the
 * [chooserTitle] labels the chooser itself. Best-effort: a missing share target is swallowed
 * so a tap can never crash the app.
 */
fun shareText(
    context: Context,
    text: String,
    subject: String? = null,
    chooserTitle: String? = null
) {
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
        if (!subject.isNullOrBlank()) putExtra(Intent.EXTRA_SUBJECT, subject)
    }
    runCatching { context.startActivity(Intent.createChooser(send, chooserTitle)) }
}

/**
 * Opens [url] in whatever handles it (browser, or Quick In itself for our own App Links).
 * Best-effort and null-tolerant: a blank/absent URL or a device with no handler is a silent no-op,
 * so a tap can never crash the app. Used for the stay pass and for host-supplied place links.
 */
fun openLink(context: Context, url: String?) {
    val target = url?.trim().orEmpty()
    if (target.isEmpty()) return
    runCatching {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(target)))
    }
}

/**
 * An inbound deep link resolved from an incoming `VIEW` intent — either an App Link
 * (`https://www.quickin-eg.com/explore/{id}`, or `/l/{id}` from an ad) or the custom-scheme fallback
 * (`quickin://explore/{id}`). Parsing is forgiving: anything we don't recognize yields `null`
 * so the caller can simply open the app normally (no crash on a garbage link).
 */
sealed interface DeepLink {
    val id: String

    /** [focusComments]: the link ended in `#comments` (a comment / reply notification). */
    data class Listing(override val id: String, val focusComments: Boolean = false) : DeepLink
    data class Reservation(override val id: String) : DeepLink
    /** A bare tab route with no entity id, used by app shortcuts / Assistant (e.g. quickin://profile). */
    data class Tab(val key: String) : DeepLink { override val id: String get() = key }

    companion object {
        /**
         * Parses [uri] into a [DeepLink], or returns null when it isn't one of ours. Accepts both
         * the verified https App Links (host must be in [Config.SHARE_WEB_HOSTS]) and the custom
         * [Config.DEEP_LINK_SCHEME] scheme. The first path segment selects the kind; the second
         * is the entity id (e.g. `/explore/{id}`, or `quickin://explore/{id}` where "explore" is
         * the URI host).
         */
        fun parse(uri: Uri?): DeepLink? {
            if (uri == null) return null
            val scheme = uri.scheme?.lowercase()

            // Bare tab routes (no entity id) from app shortcuts / Google Assistant, e.g.
            // quickin://explore, quickin://reservations, quickin://profile.
            if (scheme == Config.DEEP_LINK_SCHEME) {
                val host = uri.host?.takeIf { it.isNotBlank() }?.lowercase()
                val segs = uri.pathSegments.orEmpty().filter { it.isNotBlank() }
                val bare = host ?: segs.firstOrNull()?.lowercase()
                val hasId = if (host != null) segs.isNotEmpty() else segs.size > 1
                if (bare != null && bare in TAB_KEYS && !hasId) return Tab(bare)
            }

            // Path segments after the leading "/". For the custom scheme the route key can arrive
            // as the URI authority (quickin://explore/{id}) rather than a path segment, so fold the
            // host in as a leading segment when it names a route.
            val segments = uri.pathSegments.orEmpty().filter { it.isNotBlank() }.toMutableList()

            val (kind, id) = when (scheme) {
                "https", "http" -> {
                    // Only our website host is honored; foreign https links aren't deep links.
                    if (uri.host?.lowercase() !in Config.SHARE_WEB_HOSTS) return null
                    if (segments.firstOrNull()?.lowercase() in Config.WEB_LOCALES) segments.removeAt(0)
                    val kind = segments.getOrNull(0)?.lowercase() ?: return null
                    val id = segments.getOrNull(1) ?: return null
                    kind to id
                }
                Config.DEEP_LINK_SCHEME -> {
                    // quickin://explore/{id}  → host="explore", segment[0]="{id}"
                    // (also tolerate quickin:///explore/{id} where host is empty and both are paths)
                    val host = uri.host?.takeIf { it.isNotBlank() }?.lowercase()
                    if (host != null && host in ROUTE_KEYS) {
                        val id = segments.getOrNull(0) ?: return null
                        host to id
                    } else {
                        val kind = segments.getOrNull(0)?.lowercase() ?: return null
                        val id = segments.getOrNull(1) ?: return null
                        kind to id
                    }
                }
                else -> return null
            }

            if (id.isBlank()) return null
            return when (kind) {
                "explore", "listing", "listings", "l" -> Listing(
                    id,
                    focusComments = CommentRules.wantsComments(
                        uri.fragment,
                        runCatching { uri.getQueryParameter("focus") }.getOrNull()
                    )
                )
                "reservation", "reservations" -> Reservation(id)
                // Includes the retired `/services/{id}` links: null opens the app on home.
                else -> null
            }
        }

        private val ROUTE_KEYS = setOf(
            "explore", "listing", "listings",
            "reservation", "reservations"
        )

        /**
         * Bare tab destinations (no id) addressable by app shortcuts / Assistant, plus the
         * notification-only one ([NotificationLinkRules]): `host` (dashboard). The retired
         * `services` / `subscriptions` tabs are gone, so those bare links fall through to null.
         */
        internal val TAB_KEYS = setOf(
            "explore", "reservations", "trips", "profile",
            NotificationLinkRules.TAB_HOST
        )
    }
}
