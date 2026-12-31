package com.quickin.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EventBusy
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.IosShare
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Bathtub
import androidx.compose.material.icons.filled.BeachAccess
import androidx.compose.material.icons.filled.Bed
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.FreeBreakfast
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.HotTub
import androidx.compose.material.icons.filled.Kitchen
import androidx.compose.material.icons.filled.LocalLaundryService
import androidx.compose.material.icons.filled.LocalParking
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.OutdoorGrill
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.Pool
import androidx.compose.material.icons.filled.Sell
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.Button
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.quickin.app.AvatarImage
import com.quickin.app.Booking
import com.quickin.app.R
import com.quickin.app.Listing
import com.quickin.app.ListingReviewsUiState
import com.quickin.app.ReserveUiState
import com.quickin.app.StayQuote
import com.quickin.app.SupabaseService
import com.quickin.app.Review
import com.quickin.app.ShareLinks
import com.quickin.app.shareText
import com.quickin.app.ui.theme.Burgundy
import com.quickin.app.ui.theme.Cream
import com.quickin.app.ui.theme.CreamPage
import com.quickin.app.ui.theme.Gold
import com.quickin.app.ui.theme.GoldDeep
import com.quickin.app.ui.theme.Ink
import com.quickin.app.ui.theme.Muted
import com.quickin.app.ui.theme.Tan
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val ErrorRed = Color(0xFFB3261E)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ListingDetailScreen(
    listing: Listing,
    onBack: () -> Unit,
    reserveState: ReserveUiState = ReserveUiState(),
    /**
     * Shown right above the reserve panel when set — the "Your ID was not approved" notice, since a
     * rejected ID stops new bookings until a new one is uploaded.
     */
    reserveNotice: (@Composable () -> Unit)? = null,
    onReserve: (checkIn: String, checkOut: String, adults: Int, children: Int, infants: Int, pets: Int) -> Unit = { _, _, _, _, _, _ -> },
    onSignIn: () -> Unit = {},
    onResetReserve: () -> Unit = {},
    /** "View my bookings" on the Request sent card — closes this screen onto the Trips tab. */
    onOpenBookings: () -> Unit = {},
    isSaved: Boolean = false,
    onToggleSaved: () -> Unit = {},
    reviewsState: ListingReviewsUiState = ListingReviewsUiState(),
    /** The host's other listings (for the "More from this host" rail). The current listing is excluded here. */
    hostListings: List<Listing> = emptyList(),
    /** Opens another of the host's listings in its own detail screen. */
    onOpenListing: (Listing) -> Unit = {},
    /** Opens the host's public profile (reviews + their other listings) from the "Hosted by" row. */
    onOpenHostProfile: () -> Unit = {},
    /** This listing's public "Questions & comments" (replaced host ⇄ guest messaging). */
    commentsState: com.quickin.app.ListingCommentsUiState = com.quickin.app.ListingCommentsUiState(),
    /** Signed in at all — signed out gets the "Sign in to ask a question" prompt. */
    isSignedIn: Boolean = false,
    onRetryComments: () -> Unit = {},
    onPostComment: (body: String) -> Unit = {},
    onDeleteComment: (commentId: String) -> Unit = {},
    onSaveCommentReply: (commentId: String, body: String) -> Unit = { _, _ -> },
    onDeleteCommentReply: (commentId: String) -> Unit = {},
    onAcknowledgeCommentWarning: () -> Unit = {},
    onDismissCommentError: () -> Unit = {},
    /** Scroll to the comments section once (a comment / reply notification opened this). */
    focusComments: Boolean = false,
    onCommentsFocused: () -> Unit = {},
    /** Booked + host-blocked spans for this listing; greys out those days in the reserve picker. */
    unavailableRanges: List<com.quickin.app.AvailabilityRange> = emptyList(),
    /**
     * True when the signed-in user is this listing's host. Shows a "Manage availability" entry
     * that opens the host block/unblock sheet instead of the guest reserve panel's picker.
     */
    isOwnHost: Boolean = false,
    /** Host availability manager state (blocks + booked spans), driven by AvailabilityViewModel. */
    hostAvailabilityState: com.quickin.app.HostAvailabilityUiState = com.quickin.app.HostAvailabilityUiState(),
    /** Loads the host's availability for this listing (called when the manager sheet opens). */
    onLoadHostAvailability: () -> Unit = {},
    /** Host-only: opens the pricing calendar (per-day rates + day-level blocking). */
    onOpenCalendar: () -> Unit = {},
    /** Host blocks [start, end) (yyyy-MM-dd, half-open) on this listing. */
    onAddBlock: (start: String, end: String, note: String?) -> Unit = { _, _, _ -> },
    /** Host removes a block by id. */
    onRemoveBlock: (blockId: String) -> Unit = {},
    /**
     * Opens the full listing editor (every field + photos) for the owning host. Saving there sends
     * the listing back for review, so the editor warns before it commits.
     */
    onEditListing: () -> Unit = {},
    /**
     * Host-only cancellation-policy editor state (`PATCH /api/local/listings/:id`), driven by
     * HostViewModel. Lets the owning host change the policy from the detail screen.
     */
    cancellationPolicyState: com.quickin.app.CancellationPolicyUiState = com.quickin.app.CancellationPolicyUiState(),
    /** Host saves a new cancellation policy ("flexible"|"moderate"|"strict") for this listing. */
    onSaveCancellationPolicy: (policy: String) -> Unit = {},
    /**
     * The host's fetched trust badges (Superhost / New host / verified) from their public profile.
     * Augments the lightweight Verified chip read from [Listing.hostVerified]; empty until fetched.
     */
    hostBadges: com.quickin.app.TrustBadges = com.quickin.app.TrustBadges(),
    /**
     * State for the "Report this listing" sheet (in-flight / error / submitted / needs-sign-in),
     * driven by TrustViewModel.
     */
    reportState: com.quickin.app.ReportUiState = com.quickin.app.ReportUiState(),
    /** Files a report on this listing: (reason code, optional details). */
    onSubmitReport: (reason: String, details: String?) -> Unit = { _, _ -> },
    /** Resets the report state (sheet dismiss / after success / leaving the screen). */
    onResetReport: () -> Unit = {},
    /**
     * Renders this screen as a **guest preview** for the listing's own host — the host
     * dashboard's "See it as a guest".
     *
     * Two effects. A banner above the photo says what this is and, when the listing is not
     * live, why a guest could not reach it. And every guest action (reserve, save, comment,
     * report) becomes inert: a preview that could file a booking request, post a question on
     * your own listing or report your own place is not a preview.
     *
     * The caller also passes `isOwnHost = false` here, so the guest reserve panel renders in
     * place of the host-only editor / calendar / availability shortcuts — the whole point being
     * to see the guest's side. [listing] must be the GUEST projection; see
     * [com.quickin.app.GuestPreviewUiState].
     */
    previewAsGuest: Boolean = false
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    // The host's *other* stays — exclude the one we're viewing; the rail hides when empty.
    val moreFromHost = remember(hostListings, listing.id) {
        hostListings.filter { it.id != listing.id }
    }
    // True while the "Report this listing" bottom sheet is open.
    var showReportSheet by remember { mutableStateOf(false) }
    // True while the "Preview only" note is up — a guest action tapped inside the preview.
    var showPreviewNotice by remember { mutableStateOf(false) }

    /** Runs [action], or swallows it and says why when this is a preview. */
    fun guestAction(action: () -> Unit) {
        if (previewAsGuest) showPreviewNotice = true else action()
    }

    val listState = androidx.compose.foundation.lazy.rememberLazyListState()
    // Opened from a comment / reply notification: bring "Questions & comments" into view once.
    // Items before it: the optional preview banner, the hero, the main content column.
    LaunchedEffect(focusComments, listing.id) {
        if (focusComments) {
            val index = (if (previewAsGuest) 1 else 0) + 2
            runCatching { listState.animateScrollToItem(index) }
            onCommentsFocused()
        }
    }

    // A signed-out report attempt routes to sign-in (closing the sheet + resetting state first).
    androidx.compose.runtime.LaunchedEffect(reportState.needsSignIn) {
        if (reportState.needsSignIn) {
            showReportSheet = false
            onResetReport()
            onSignIn()
        }
    }
    // On a successful report, close the sheet — the "thanks" dialog (below) takes over.
    androidx.compose.runtime.LaunchedEffect(reportState.submitted) {
        if (reportState.submitted) showReportSheet = false
    }

    Scaffold(
        containerColor = CreamPage,
        // The page-title bar. iOS names this page in its navigation bar
        // (`ListingDetailView`: `.navigationTitle(listing.title)`, inline) — this screen used
        // to open straight onto the
        // photo with only frosted overlay controls, so nothing said which stay you were on.
        // Back / share / save move up here with the title rather than floating on the hero.
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        listing.title,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = Ink,
                        fontWeight = FontWeight.SemiBold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
                            tint = Ink
                        )
                    }
                },
                actions = {
                    // Share this stay's public web link via the system chooser.
                    IconButton(onClick = {
                        shareText(
                            context = context,
                            text = ShareLinks.listing(listing.id),
                            subject = context.getString(R.string.share_subject, listing.title),
                            chooserTitle = context.getString(R.string.share_chooser_title)
                        )
                    }) {
                        Icon(
                            Icons.Filled.IosShare,
                            contentDescription = stringResource(R.string.cd_share),
                            tint = Burgundy
                        )
                    }
                    IconButton(onClick = { guestAction(onToggleSaved) }) {
                        Icon(
                            Icons.Filled.Favorite,
                            contentDescription = stringResource(R.string.cd_save),
                            // Same filled-heart / two-tint convention as `HeartButton`.
                            tint = if (isSaved) Burgundy else Ink
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = CreamPage)
            )
        }
    ) { padding ->
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(CreamPage)
        ) {
            // What this screen is, and — when the listing is not live — why a guest could not
            // reach it today. Keyed on isPublished, which is false for every listing still in
            // the review queue. Only the owner is ever standing here (the API 404s an
            // unpublished listing to everyone else), so it needs no ownership check of its own.
            if (previewAsGuest) {
                item { GuestPreviewBanner(listing = listing) }
            }
            // Ken Burns hero (a swipeable pager when the stay has several photos), sitting
            // under the title bar. Tapping a photo opens the full-screen lightbox.
            item { DetailHero(listing) }
            item {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            listing.title,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            fontStyle = FontStyle.Italic,
                            fontFamily = FontFamily.Serif,
                            color = Ink
                        )
                        // Real rating (gold ★ + value · count) or a "New" tag when no reviews yet.
                        val reviewCountLabel = androidx.compose.ui.res.pluralStringResource(
                            R.plurals.reviews_count, listing.reviewCount, listing.reviewCount
                        )
                        RatingOrNew(
                            rating = listing.rating,
                            reviewCount = listing.reviewCount,
                            starSize = 16.dp,
                            fontSize = 14.sp,
                            countText = { "· $reviewCountLabel" }
                        )
                        if (listing.location != null) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.LocationOn, null, tint = Muted, modifier = Modifier.height(18.dp))
                                Text(listing.location, color = Muted, fontSize = 14.sp)
                            }
                        }
                        // Property type (e.g. "Apartment", "Villa") as a small labeled chip near the specs.
                        val propertyType = listing.propertyType
                        if (!propertyType.isNullOrBlank()) {
                            PropertyTypeChip(type = propertyType)
                        }
                        if (listing.isGuestFavorite) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.Star, null, tint = Gold, modifier = Modifier.height(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(stringResource(R.string.listing_guest_favorite), color = GoldDeep, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                    // "Hosted by {host}" — gold avatar (host initial) + name + trust badges.
                    // Tappable (chevron) when we have a host id, opening the host's public profile.
                    if (!listing.hostName.isNullOrBlank()) {
                        HostedByRow(
                            hostName = listing.hostName,
                            hostVerified = listing.hostVerified,
                            hostBadges = hostBadges,
                            onClick = if (!listing.hostId.isNullOrBlank()) onOpenHostProfile else null
                        )
                    }
                    // Owner sees a clear "this is your listing" banner instead of guest actions.
                    if (isOwnHost) {
                        Surface(
                            color = Tan,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(stringResource(R.string.detail_own_listing), color = Burgundy, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                Text(stringResource(R.string.detail_own_listing_hint), color = Muted, fontSize = 13.sp)
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        StatChip(Icons.Filled.People, "${listing.maxGuests ?: 0}", stringResource(R.string.detail_guests), modifier = Modifier.weight(1f))
                        StatChip(Icons.Filled.Bed, "${listing.bedrooms ?: 0}", stringResource(R.string.detail_bedrooms), modifier = Modifier.weight(1f))
                        StatChip(Icons.Filled.Bed, "${listing.beds ?: 0}", stringResource(R.string.detail_beds), modifier = Modifier.weight(1f))
                        StatChip(Icons.Filled.Bathtub, "${listing.bathrooms ?: 0}", stringResource(R.string.detail_baths), modifier = Modifier.weight(1f))
                    }
                    if (!listing.description.isNullOrEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            SectionHeader(stringResource(R.string.detail_about_place))
                            Text(listing.description, color = Muted, fontSize = 15.sp, lineHeight = 22.sp)
                        }
                    }

                    if (listing.amenities.isNotEmpty()) {
                        AmenitiesSection(listing.amenities)
                    }

                    // The effective policy: a freshly-saved value (for this listing) wins over the
                    // listing's own field so the row updates right after the host edits it.
                    val effectivePolicy =
                        if (cancellationPolicyState.listingId == listing.id)
                            cancellationPolicyState.savedPolicy ?: listing.cancellationPolicy
                        else listing.cancellationPolicy

                    // "Cancellation policy" row — name + one-line explanation (every viewer sees it).
                    CancellationPolicySection(policy = effectivePolicy)

                    // "Check-in & check-out" — the host-set times in the reader's locale.
                    CheckTimesSection(checkIn = listing.checkInTime, checkOut = listing.checkOutTime)

                    if (reserveNotice != null && !isOwnHost) reserveNotice()

                    ReservePanel(
                        listing = listing,
                        state = reserveState,
                        onReserve = onReserve,
                        onSignIn = onSignIn,
                        onResetReserve = onResetReserve,
                        unavailableRanges = unavailableRanges,
                        isOwnHost = isOwnHost,
                        hostAvailabilityState = hostAvailabilityState,
                        onLoadHostAvailability = onLoadHostAvailability,
                        onOpenCalendar = onOpenCalendar,
                        onAddBlock = onAddBlock,
                        onRemoveBlock = onRemoveBlock,
                        onEditListing = onEditListing,
                        cancellationPolicy = effectivePolicy,
                        cancellationPolicyState = cancellationPolicyState,
                        onSaveCancellationPolicy = onSaveCancellationPolicy,
                        previewAsGuest = previewAsGuest,
                        onPreviewBlocked = { showPreviewNotice = true },
                        onOpenBookings = onOpenBookings
                    )

                    // Guest reviews for this stay (real, from GET /api/local/reviews?listing_id=).
                    ReviewsSection(listing = listing, state = reviewsState)
                }
            }
            // "Questions & comments" — its own item so a comment notification can scroll to it.
            item(key = "comments") {
                ListingCommentsSection(
                    state = commentsState,
                    isSignedIn = isSignedIn,
                    onSignIn = onSignIn,
                    onRetry = onRetryComments,
                    onPost = onPostComment,
                    onDelete = onDeleteComment,
                    onSaveReply = onSaveCommentReply,
                    onDeleteReply = onDeleteCommentReply,
                    onAcknowledgeWarning = onAcknowledgeCommentWarning,
                    onDismissError = onDismissCommentError,
                    guestAction = { action -> guestAction(action) },
                    modifier = Modifier.padding(horizontal = 20.dp).padding(bottom = 20.dp)
                )
            }
            item {
                // "Report this listing" — opens the report bottom sheet (Trust & Safety).
                Box(Modifier.padding(horizontal = 20.dp).padding(bottom = 20.dp)) {
                    ReportListingRow(onClick = { guestAction { showReportSheet = true } })
                }
            }
            // "More from this host" — a horizontal rail of the host's other stays. Full-bleed
            // (its own item, outside the padded content) so cards can edge-scroll. Hidden when none.
            if (moreFromHost.isNotEmpty()) {
                item {
                    MoreFromHostSection(
                        listings = moreFromHost,
                        onOpenListing = onOpenListing,
                        modifier = Modifier.padding(bottom = 24.dp)
                    )
                }
            }
        }

        // "Report this listing" bottom sheet — reason single-select + optional details + submit.
        if (showReportSheet) {
            ReportListingSheet(
                isSubmitting = reportState.isSubmitting,
                error = reportState.error,
                onSubmit = { reason, details -> onSubmitReport(reason, details) },
                onDismiss = {
                    showReportSheet = false
                    onResetReport()
                }
            )
        }

        // "Thanks for reporting" confirmation — shown once the report POST succeeds.
        if (reportState.submitted) {
            ReportThanksDialog(onDismiss = onResetReport)
        }

        // Every guest action in preview lands here instead of writing anything.
        if (showPreviewNotice) {
            AlertDialog(
                onDismissRequest = { showPreviewNotice = false },
                title = {
                    Text(stringResource(R.string.preview_guest_blocked_title), fontWeight = FontWeight.Bold, color = Ink)
                },
                text = { Text(stringResource(R.string.preview_guest_blocked_body), color = Muted) },
                confirmButton = {
                    TextButton(onClick = { showPreviewNotice = false }) {
                        Text(stringResource(R.string.action_done), color = Burgundy, fontWeight = FontWeight.SemiBold)
                    }
                },
                containerColor = CreamPage
            )
        }
    }
}

/**
 * The "Guest preview" banner above the photo, shown only when a host is looking at their own
 * listing through "See it as a guest".
 *
 * The second line is the one that earns the banner: a listing still in the review queue, or one
 * the host took down, renders here exactly as it would when live, and without being told a host
 * would have no way to know guests cannot reach it. Mirrors the web listing page's
 * `hiddenPreview` notice and the iOS `guestPreviewBanner`.
 */
@Composable
private fun GuestPreviewBanner(listing: Listing) {
    Surface(
        color = Tan,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Visibility, contentDescription = null, tint = Burgundy, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    stringResource(R.string.preview_guest_title),
                    color = Burgundy,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
            }
            Text(stringResource(R.string.preview_guest_body), color = Muted, fontSize = 13.sp, lineHeight = 18.sp)
            if (!listing.isPublished) {
                Text(
                    stringResource(
                        if (listing.isPendingApproval) R.string.preview_guest_under_review
                        else R.string.preview_guest_hidden
                    ),
                    color = Ink,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    lineHeight = 18.sp
                )
            }
        }
    }
}

/**
 * "Hosted by {name}" — a gold [GradientAvatar] bearing the host's initial next to the host's
 * name, with the host's trust badges beneath. The Verified chip lights immediately from
 * [hostVerified] (the listing's own flag); [hostBadges] adds Superhost / New host once the host's
 * public profile is fetched. RTL-safe: the Row lays out start→end so the avatar leads in both
 * reading directions.
 *
 * When [onClick] is non-null the whole row is tappable and shows a trailing chevron, opening the
 * host's public profile (their reviews + other listings).
 */
@Composable
private fun HostedByRow(
    hostName: String,
    hostVerified: Boolean = false,
    hostBadges: com.quickin.app.TrustBadges = com.quickin.app.TrustBadges(),
    onClick: (() -> Unit)? = null
) {
    val initial = hostName.trim().firstOrNull()?.uppercase() ?: "?"
    val rowModifier = Modifier
        .fillMaxWidth()
        .padding(top = 2.dp)
        .let { if (onClick != null) it.clickable(onClick = onClick) else it }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = rowModifier
    ) {
        GradientAvatar(initials = initial, size = 36.dp)
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                stringResource(R.string.detail_hosted_by, hostName),
                color = Ink,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
            // Trust badges: Verified is lit from the listing flag right away; Superhost / New host
            // appear once the host's public profile loads. Renders nothing when no badge applies.
            TrustBadgeRow(
                badges = hostBadges,
                verifiedOverride = hostVerified,
                modifier = Modifier.padding(top = 6.dp)
            )
        }
        // A trailing chevron hints the row is tappable → the host's profile (auto-mirrors in RTL).
        if (onClick != null) {
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = stringResource(R.string.host_profile_view),
                tint = Muted,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

/**
 * A small labeled pill showing the listing's property type (e.g. "Apartment", "Villa"), shown near
 * the title/specs. RTL-safe — a leading home icon then the label follows the layout direction.
 */
@Composable
private fun PropertyTypeChip(type: String) {
    Surface(
        shape = RoundedCornerShape(50),
        color = Tan.copy(alpha = 0.6f)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            Icon(Icons.Filled.Home, contentDescription = null, tint = Burgundy, modifier = Modifier.size(15.dp))
            Spacer(Modifier.width(6.dp))
            Text(type, color = Ink, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

/**
 * "More from this host" — a section header above a horizontal [LazyRow] of the host's other
 * listings as the redesigned boutique cards. Each card opens its own detail. The header is
 * inset to match the page padding while the rail itself bleeds to the screen edges.
 */
@Composable
private fun MoreFromHostSection(
    listings: List<Listing>,
    onOpenListing: (Listing) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        SectionHeader(
            stringResource(R.string.detail_more_from_host),
            modifier = Modifier.padding(horizontal = 20.dp)
        )
        LazyRow(
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            items(listings, key = { it.id }) { item ->
                HostListingCard(
                    listing = item,
                    onClick = { onOpenListing(item) }
                )
            }
        }
    }
}

/**
 * A compact, fixed-width version of the explore listing card for the "More from this host"
 * rail: a Ken Burns cover, title, location and price. Tapping opens the listing's detail.
 */
@Composable
private fun HostListingCard(
    listing: Listing,
    onClick: () -> Unit
) {
    BoutiqueCard(
        modifier = Modifier.width(220.dp),
        onClick = onClick,
        shadow = 8.dp
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp)
            ) {
                KenBurnsImage(
                    url = listing.sortedImageUrls.firstOrNull(),
                    contentDescription = listing.title,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.verticalGradient(
                                0f to Color.Transparent,
                                0.55f to Color.Transparent,
                                1f to Ink.copy(alpha = 0.45f)
                            )
                        )
                )
            }
            Column(modifier = Modifier.padding(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        listing.title,
                        fontWeight = FontWeight.Bold,
                        color = Ink,
                        fontSize = 15.sp,
                        maxLines = 1,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Spacer(Modifier.width(6.dp))
                    RatingOrNew(rating = listing.rating, reviewCount = listing.reviewCount, fontSize = 12.sp, starSize = 12.dp)
                }
                if (listing.location != null) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 4.dp)) {
                        Icon(Icons.Filled.LocationOn, contentDescription = null, tint = Muted, modifier = Modifier.size(13.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(listing.location, color = Muted, fontSize = 13.sp, maxLines = 1)
                    }
                }
                Row(modifier = Modifier.padding(top = 8.dp), verticalAlignment = Alignment.Bottom) {
                    Text(com.quickin.app.CurrencyManager.format(listing.pricePerNight), fontWeight = FontWeight.Bold, color = Burgundy, fontSize = 15.sp)
                    Text(stringResource(R.string.listing_per_night), color = Muted, fontSize = 13.sp)
                }
            }
        }
    }
}

/**
 * "Reviews" block on the listing detail: a header with the average rating, then each guest's
 * star row + name + comment. Renders a quiet "no reviews yet" line when the stay is unreviewed,
 * and a small spinner row while loading.
 */
@Composable
private fun ReviewsSection(listing: Listing, state: ListingReviewsUiState) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SectionHeader(stringResource(R.string.reviews_title), modifier = Modifier.weight(1f))
            if (listing.reviewCount > 0 && listing.rating > 0.0) {
                GoldRatingRow(
                    rating = listing.ratingText,
                    starSize = 16.dp,
                    fontSize = 15.sp
                )
            }
        }

        when {
            state.isLoading && state.reviews.isEmpty() -> {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(color = Burgundy, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(10.dp))
                    Text(stringResource(R.string.reviews_loading), color = Muted, fontSize = 14.sp)
                }
            }
            state.reviews.isEmpty() -> {
                Text(stringResource(R.string.reviews_empty), color = Muted, fontSize = 14.sp)
            }
            else -> {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    state.reviews.forEach { review -> ReviewCard(review) }
                }
            }
        }
    }
}

/** One guest review: a gold star row with the rating, the reviewer's name, and their comment. */
@Composable
private fun ReviewCard(review: Review) {
    Surface(
        color = Color.White,
        shape = RoundedCornerShape(18.dp),
        shadowElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                StarRatingRow(rating = review.rating, starSize = 14.dp)
                Spacer(Modifier.width(10.dp))
                Text(
                    review.reviewerName?.takeUnless { it.isBlank() } ?: stringResource(R.string.profile_guest),
                    fontWeight = FontWeight.SemiBold,
                    color = Ink,
                    fontSize = 14.sp,
                    maxLines = 1
                )
            }
            if (!review.comment.isNullOrBlank()) {
                Text(review.comment, color = Muted, fontSize = 14.sp, lineHeight = 20.sp)
            }
            // Reviewer's attached photos as a horizontal thumbnail row (data: decoded, http via Coil).
            if (review.photos.isNotEmpty()) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(review.photos) { photo ->
                        ReviewPhotoThumbnail(
                            url = photo,
                            size = 92.dp,
                            contentDescription = stringResource(R.string.reviews_photo_desc)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Reserve section: check-in / check-out date pickers, guests, a live "nights × price" total,
 * and a Burgundy Reserve button. Renders inline feedback driven by [state]:
 *  • needsSignIn -> "Sign in to reserve" with a CTA,
 *  • error -> the server message (e.g. "Those dates are not available"),
 *  • confirmed -> a success confirmation.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReservePanel(
    listing: Listing,
    state: ReserveUiState,
    onReserve: (checkIn: String, checkOut: String, adults: Int, children: Int, infants: Int, pets: Int) -> Unit,
    onSignIn: () -> Unit,
    onResetReserve: () -> Unit,
    unavailableRanges: List<com.quickin.app.AvailabilityRange> = emptyList(),
    isOwnHost: Boolean = false,
    hostAvailabilityState: com.quickin.app.HostAvailabilityUiState = com.quickin.app.HostAvailabilityUiState(),
    onLoadHostAvailability: () -> Unit = {},
    onOpenCalendar: () -> Unit = {},
    onAddBlock: (start: String, end: String, note: String?) -> Unit = { _, _, _ -> },
    onRemoveBlock: (blockId: String) -> Unit = {},
    onEditListing: () -> Unit = {},
    cancellationPolicy: String = "moderate",
    cancellationPolicyState: com.quickin.app.CancellationPolicyUiState = com.quickin.app.CancellationPolicyUiState(),
    onSaveCancellationPolicy: (policy: String) -> Unit = {},
    /** True when the host is previewing their own listing — the Reserve button files nothing. */
    previewAsGuest: Boolean = false,
    /** Raises the "Preview only" note in place of a blocked reserve. */
    onPreviewBlocked: () -> Unit = {},
    /** "View my bookings" on the Request sent card. */
    onOpenBookings: () -> Unit = {}
) {
    var checkIn by remember { mutableStateOf("") }
    var checkOut by remember { mutableStateOf("") }
    var adults by remember { mutableStateOf(1) }
    var children by remember { mutableStateOf(0) }
    var infants by remember { mutableStateOf(0) }
    var pets by remember { mutableStateOf(0) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showReview by remember { mutableStateOf(false) }
    // Host-only: the "Manage availability" block/unblock sheet.
    var showAvailabilityManager by remember { mutableStateOf(false) }
    // Host-only: the "Edit cancellation policy" sheet.
    var showPolicyEditor by remember { mutableStateOf(false) }

    val nights = nightsBetween(checkIn, checkOut)
    // Base, client-side estimate (nights × nightly). The authoritative quote below replaces it once
    // both dates are chosen; this is the fallback shown while it loads or if the request fails.
    val estimateTotal = nights * listing.pricePerNight
    val canReserve = nights > 0 && !state.isSubmitting

    // Authoritative stay quote (honors weekend + monthly + length-of-stay discount). Fetched from
    // the public quote endpoint whenever both dates are set; debounced so rapid changes coalesce.
    // On any failure we keep [quote] null and fall back to [estimateTotal].
    var quote by remember(listing.id) { mutableStateOf<StayQuote?>(null) }
    var quoteLoading by remember(listing.id) { mutableStateOf(false) }
    var quoteFailed by remember(listing.id) { mutableStateOf(false) }
    LaunchedEffect(listing.id, checkIn, checkOut) {
        if (nights <= 0) {
            quote = null; quoteLoading = false; quoteFailed = false
            return@LaunchedEffect
        }
        quoteLoading = true
        quoteFailed = false
        // Debounce so dragging across the date picker doesn't fire a request per day.
        kotlinx.coroutines.delay(350)
        val result = SupabaseService.fetchStayQuote(listing.id, checkIn, checkOut)
        // Guard against a stale response: only apply if these are still the chosen dates.
        if (nightsBetween(checkIn, checkOut) == nights) {
            quote = result
            quoteFailed = result == null
            quoteLoading = false
        }
    }
    // The total used for display + the breakdown: the quote's authoritative total when present,
    // otherwise the local estimate.
    val displayTotal = quote?.total ?: estimateTotal

    if (showDatePicker) {
        DateRangePickerSheet(
            initialCheckIn = checkIn.ifBlank { null },
            initialCheckOut = checkOut.ifBlank { null },
            unavailableRanges = unavailableRanges,
            listingId = listing.id,
            onApply = { ci, co ->
                checkIn = ci ?: ""
                checkOut = co ?: ""
                showDatePicker = false
                // Picking new dates clears any stale error / sign-in prompt.
                if (state.error != null || state.needsSignIn) onResetReserve()
            },
            onDismiss = { showDatePicker = false }
        )
    }

    if (showAvailabilityManager) {
        AvailabilityManagerSheet(
            state = hostAvailabilityState,
            onAddBlock = onAddBlock,
            onRemoveBlock = onRemoveBlock,
            onDismiss = { showAvailabilityManager = false }
        )
    }

    // "Review your request" — the step between Reserve and sending. It closes itself once the
    // request lands (confirmation below) or the guest has to sign in first.
    LaunchedEffect(state.confirmed, state.needsSignIn) {
        if (state.confirmed != null || state.needsSignIn) showReview = false
    }
    if (showReview && nights > 0) {
        ReviewRequestSheet(
            listing = listing,
            checkIn = checkIn,
            checkOut = checkOut,
            nights = nights,
            adults = adults,
            children = children,
            infants = infants,
            pets = pets,
            quote = quote,
            displayTotal = displayTotal,
            cancellationPolicy = cancellationPolicy,
            isSubmitting = state.isSubmitting,
            error = state.error,
            onEditDates = { showReview = false; showDatePicker = true },
            onEditGuests = { showReview = false },
            onSend = { onReserve(checkIn, checkOut, adults, children, infants, pets) },
            onDismiss = { if (!state.isSubmitting) showReview = false }
        )
    }

    // A successful reservation surfaces a branded, on-brand confirmation modal over a
    // scrim. Bookings start as 'pending' — awaiting the host's confirmation.
    if (state.confirmed != null) {
        val b = state.confirmed
        ReservationConfirmationDialog(
            booking = b,
            listingTitle = listing.title,
            hostName = listing.hostName,
            nights = nights,
            onOpenBookings = onOpenBookings,
            onDismiss = onResetReserve
        )
    }

    Surface(
        color = Color.White,
        shape = RoundedCornerShape(22.dp),
        shadowElevation = 3.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(verticalAlignment = Alignment.Bottom) {
                Text(com.quickin.app.CurrencyManager.format(listing.pricePerNight), fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Ink)
                Text(stringResource(R.string.listing_per_night), fontSize = 14.sp, color = Muted)
            }

            // Length-of-stay discount note (e.g. "Weekly −10% · Monthly −20%"), shown when the host
            // offers one. The backend applies the discount to the total server-side.
            if (listing.hasStayDiscount) {
                StayDiscountNote(
                    weekly = listing.weeklyDiscount,
                    monthly = listing.monthlyDiscount
                )
            }

            // Seasonal pricing note — shown when the host set a weekend rate or any per-month price.
            // The quote endpoint resolves the exact total for the guest's chosen dates below.
            if (listing.hasSeasonalPricing) {
                SeasonalRatesNote()
            }

            // Guests can't book their own place — the booking form is only for non-owners.
            if (!isOwnHost) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                DateTapField(
                    label = stringResource(R.string.detail_check_in),
                    value = checkIn,
                    onClick = { showDatePicker = true },
                    modifier = Modifier.weight(1f)
                )
                DateTapField(
                    label = stringResource(R.string.detail_check_out),
                    value = checkOut,
                    onClick = { showDatePicker = true },
                    modifier = Modifier.weight(1f)
                )
            }

            val maxGuests = listing.maxGuests ?: 16
            Column(modifier = Modifier.fillMaxWidth()) {
                GuestStepperRow("Adults", "Age 13+", adults, 1, maxGuests) { adults = it }
                GuestStepperRow("Children", "Ages 2–12", children, 0, (maxGuests - adults).coerceAtLeast(0)) { children = it }
                GuestStepperRow("Infants", "Under 2", infants, 0, 5) { infants = it }
                GuestStepperRow("Pets", "Service animals welcome", pets, 0, 5) { pets = it }
            }

            // Price breakdown. With no dates: a "select your dates" hint. With dates: the
            // authoritative quote (nightlyAvg × nights, subtotal, any length-of-stay discount, and
            // the total) once it resolves, or the local estimate (nights × nightly) as a fallback.
            if (nights <= 0) {
                Text(
                    stringResource(R.string.detail_select_dates),
                    color = Muted,
                    fontSize = 14.sp
                )
            } else {
                val q = quote
                if (q != null) {
                    // Resolved seasonal quote: average nightly × nights, subtotal, optional discount.
                    QuoteLine(
                        label = stringResource(
                            R.string.pricing_nights,
                            com.quickin.app.CurrencyManager.format(q.nightlyAvg),
                            q.nights
                        ),
                        value = com.quickin.app.CurrencyManager.format(q.subtotal)
                    )
                    // The nightly prices behind that average, when they actually differ from one
                    // another. A stay at one flat rate reads better as the average line alone than
                    // as the same number repeated; a stay crossing the host's custom prices does
                    // not, and this is exactly where a guest would otherwise have no way to see
                    // where the total came from.
                    if (q.nightlyPricesVary) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(start = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            q.nightsBreakdown.forEach { night ->
                                QuoteLine(
                                    label = nightLabel(night.date),
                                    value = com.quickin.app.CurrencyManager.format(night.price),
                                    valueColor = if (night.source == com.quickin.app.PriceSource.CUSTOM) Ink else Muted
                                )
                            }
                        }
                    }
                    if (q.hasDiscount) {
                        QuoteLine(
                            label = stringResource(R.string.growth_discount_off_label, q.discountPercent),
                            value = "−" + com.quickin.app.CurrencyManager.format(q.subtotal - q.total),
                            valueColor = GoldDeep
                        )
                    }
                } else {
                    // Fallback estimate while the quote loads or after a failure (nights × nightly).
                    QuoteLine(
                        label = stringResource(
                            R.string.detail_nights,
                            com.quickin.app.CurrencyManager.format(listing.pricePerNight),
                            nights
                        ),
                        value = com.quickin.app.CurrencyManager.format(estimateTotal)
                    )
                }

                // A subtle note when an exact quote couldn't be fetched (estimate is shown instead).
                if (quoteFailed) {
                    Text(
                        stringResource(R.string.pricing_quote_error),
                        color = Muted,
                        fontSize = 12.sp
                    )
                }

                HorizontalDivider(color = Tan)

                // Total row — uses the quote total when present, otherwise the estimate.
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            stringResource(R.string.detail_total),
                            color = Ink,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.sp
                        )
                        if (quoteLoading) {
                            Spacer(Modifier.width(8.dp))
                            CircularProgressIndicator(
                                color = Burgundy,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                    Text(
                        com.quickin.app.CurrencyManager.format(displayTotal),
                        color = Ink,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                }
            }

            if (state.needsSignIn) {
                Text(stringResource(R.string.detail_sign_in_to_reserve), color = ErrorRed, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            } else if (state.error != null) {
                Text(state.error, color = ErrorRed, fontSize = 14.sp)
            }

            // No dates yet → no Reserve button at all; the "Select your dates" hint above is the
            // only call to action until the guest picks a stay.
            if (state.needsSignIn) {
                GradientButton(
                    onClick = { if (previewAsGuest) onPreviewBlocked() else onSignIn() },
                    modifier = Modifier.fillMaxWidth(),
                    height = 52.dp
                ) {
                    Text(stringResource(R.string.detail_sign_in_to_reserve), color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                }
            } else if (nights > 0) {
                // The primary CTA on this screen — burgundy gradient + pulsing ring (qkPulse).
                GradientButton(
                    onClick = {
                        // A preview never files a request. The backend refuses a host booking
                        // their own listing anyway, so without this the host's own preview would
                        // answer them with an error message a guest will never see.
                        // Otherwise Reserve opens "Review your request"; that sheet sends it.
                        if (previewAsGuest) onPreviewBlocked()
                        else {
                            if (state.error != null) onResetReserve()
                            showReview = true
                        }
                    },
                    enabled = canReserve,
                    pulse = canReserve,
                    modifier = Modifier.fillMaxWidth(),
                    height = 52.dp
                ) {
                    if (state.isSubmitting) {
                        CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.height(22.dp))
                    } else {
                        Text(stringResource(R.string.detail_reserve), color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                    }
                }
            }
            } // end !isOwnHost booking form

            // Host of this listing: the full editor (every field + photos). Saving there sends the
            // listing back for review, which the editor spells out before it commits.
            if (isOwnHost) {
                OutlinedButton(
                    onClick = onEditListing,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, Burgundy),
                    colors = ButtonDefaults.outlinedButtonColors(containerColor = Color.White, contentColor = Burgundy),
                    modifier = Modifier.fillMaxWidth().height(52.dp)
                ) {
                    Icon(Icons.Filled.Edit, contentDescription = null, tint = Burgundy, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.listing_edit_title), fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                }
            }

            // Host of this listing: the pricing calendar, where day-to-day rates and
            // availability are set. Listed above the range-based manager because pricing the
            // coming weekend is the errand a host opens their own listing to do.
            if (isOwnHost) {
                OutlinedButton(
                    onClick = onOpenCalendar,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, Burgundy),
                    colors = ButtonDefaults.outlinedButtonColors(containerColor = Color.White, contentColor = Burgundy),
                    modifier = Modifier.fillMaxWidth().height(52.dp)
                ) {
                    Icon(Icons.Filled.DateRange, contentDescription = null, tint = Burgundy, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.calendar_open), fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                }
            }

            // Host of this listing: a manager to block / unblock date RANGES. Opening it loads
            // the listing's current spans (booked read-only + blocked removable).
            if (isOwnHost) {
                OutlinedButton(
                    onClick = {
                        onLoadHostAvailability()
                        showAvailabilityManager = true
                    },
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, Burgundy),
                    colors = ButtonDefaults.outlinedButtonColors(containerColor = Color.White, contentColor = Burgundy),
                    modifier = Modifier.fillMaxWidth().height(52.dp)
                ) {
                    Icon(Icons.Filled.DateRange, contentDescription = null, tint = Burgundy, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.availability_manage), fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                }
            }
        }
    }
}

/**
 * "Sat 15 Aug" for a `yyyy-MM-dd` night, in the device's language. Parsed and formatted in UTC so
 * a device east or west of the listing can't name the day before.
 */
private fun nightLabel(date: String): String {
    val parser = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
        .apply { timeZone = java.util.TimeZone.getTimeZone("UTC") }
    val parsed = runCatching { parser.parse(date) }.getOrNull() ?: return date
    val out = java.text.SimpleDateFormat("EEE d MMM", java.util.Locale.getDefault())
        .apply { timeZone = java.util.TimeZone.getTimeZone("UTC") }
    return out.format(parsed)
}

/**
 * A small gold "length-of-stay discount" note shown under the nightly price when the host offers
 * one (e.g. "Weekly −10% · Monthly −20%"). Only the discount(s) that are set are shown; the
 * backend applies the discount to the total server-side (≥28 nights → monthly, ≥7 → weekly).
 * RTL-safe — a leading tag icon then a [Text] that follows the layout direction.
 */
@Composable
private fun StayDiscountNote(weekly: Int, monthly: Int) {
    val label = when {
        weekly > 0 && monthly > 0 -> stringResource(R.string.growth_discount_off, weekly, monthly)
        monthly > 0 -> stringResource(R.string.growth_discount_monthly_off, monthly)
        else -> stringResource(R.string.growth_discount_weekly_off, weekly)
    }
    Surface(
        color = Gold.copy(alpha = 0.16f),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Icon(Icons.Filled.Sell, contentDescription = null, tint = GoldDeep, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(8.dp))
            Text(label, color = GoldDeep, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

/**
 * A small gold "Weekend & seasonal rates apply" note shown under the nightly price when the host
 * set a weekend rate or any per-month price. The exact total for the guest's chosen dates is
 * resolved by the quote endpoint and shown in the breakdown below. RTL-safe.
 */
@Composable
private fun SeasonalRatesNote() {
    Surface(
        color = Gold.copy(alpha = 0.16f),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Icon(Icons.Filled.DateRange, contentDescription = null, tint = GoldDeep, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(8.dp))
            Text(
                stringResource(R.string.pricing_seasonal_note),
                color = GoldDeep,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

/**
 * One "label … value" line in the reserve panel's price breakdown (e.g. "EGP 1,200 × 3 nights"
 * on the start, the amount on the end). RTL-safe via [Arrangement.SpaceBetween]. [valueColor]
 * defaults to [Ink] but can be tinted (e.g. gold for a discount line).
 */
@Composable
private fun QuoteLine(label: String, value: String, valueColor: Color = Ink) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = Muted, fontSize = 14.sp, modifier = Modifier.weight(1f, fill = false))
        Spacer(Modifier.width(8.dp))
        Text(value, color = valueColor, fontSize = 14.sp, fontWeight = FontWeight.Medium)
    }
}

/**
 * On-brand "Request sent" confirmation modal shown after a successful (pending) reservation.
 * Rendered in a [Dialog] so it floats over a dimming scrim; [usePlatformDefaultWidth] is
 * disabled so we control the width to match Quick In's boutique card styling.
 */
@Composable
private fun ReservationConfirmationDialog(
    booking: Booking,
    listingTitle: String,
    hostName: String?,
    nights: Int,
    onOpenBookings: () -> Unit,
    onDismiss: () -> Unit
) {
    val host = hostName?.trim()?.split(" ")?.firstOrNull { it.isNotBlank() }
    val nightsText = pluralStringResource(R.plurals.review_nights, nights.coerceAtLeast(1), nights.coerceAtLeast(1))
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = Color.White,
            shape = RoundedCornerShape(28.dp),
            shadowElevation = 16.dp,
            modifier = Modifier
                .padding(24.dp)
                .fillMaxWidth()
                .widthIn(max = 360.dp)
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // qkDraw + qkPop — the green tick draws itself on inside a popping circle.
                PopIn { DrawCheckmark(size = 72.dp) }

                Text(
                    stringResource(R.string.sent_title),
                    color = Ink,
                    fontWeight = FontWeight.Bold,
                    fontSize = 22.sp,
                    textAlign = TextAlign.Center
                )

                Text(
                    if (!host.isNullOrBlank()) stringResource(R.string.sent_subtitle_host, host, nightsText, listingTitle)
                    else stringResource(R.string.sent_subtitle, nightsText, listingTitle),
                    color = Muted,
                    fontSize = 15.sp,
                    textAlign = TextAlign.Center,
                    lineHeight = 20.sp
                )

                Surface(
                    color = Tan,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            stringResource(R.string.detail_booking_summary, booking.checkIn, booking.checkOut, booking.guests),
                            color = Muted,
                            fontSize = 13.sp
                        )
                        HorizontalDivider(color = Ink.copy(alpha = 0.08f))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(stringResource(R.string.detail_total), color = Muted)
                            Text(booking.totalText, color = Burgundy, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                // What happens next — so a pending request doesn't feel like a dead end.
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(stringResource(R.string.sent_next_title), color = Muted, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    NextStep(1, stringResource(R.string.sent_step1))
                    NextStep(2, stringResource(R.string.sent_step2))
                    NextStep(3, stringResource(R.string.sent_step3))
                }

                Button(
                    onClick = { onDismiss(); onOpenBookings() },
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Burgundy,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    Text(stringResource(R.string.sent_view_bookings), fontWeight = FontWeight.SemiBold)
                }
                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.action_done), color = Burgundy, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

/** One numbered "What happens next" step on the Request sent card. */
@Composable
private fun NextStep(number: Int, text: String) {
    Row(verticalAlignment = Alignment.Top, modifier = Modifier.fillMaxWidth()) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(22.dp)
                .background(Burgundy, CircleShape)
        ) {
            Text("$number", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.width(10.dp))
        Text(text, color = Ink, fontSize = 14.sp, modifier = Modifier.weight(1f))
    }
}

/**
 * "Review your request" — the step between Reserve and sending: the place, the dates and guests
 * (each with an Edit link back), the price, a plain "you won't be charged yet", the cancellation
 * terms, and one "Send request" button. A LazyColumn so the sheet always scrolls on short screens.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReviewRequestSheet(
    listing: Listing,
    checkIn: String,
    checkOut: String,
    nights: Int,
    adults: Int,
    children: Int,
    infants: Int,
    pets: Int,
    quote: StayQuote?,
    displayTotal: Double,
    cancellationPolicy: String,
    isSubmitting: Boolean,
    error: String?,
    onEditDates: () -> Unit,
    onEditGuests: () -> Unit,
    onSend: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = true,
        confirmValueChange = { !isSubmitting }
    )
    val nightsText = pluralStringResource(R.plurals.review_nights, nights, nights)
    val guestParts = buildList {
        add("${stringResource(R.string.review_adults)} $adults")
        if (children > 0) add("${stringResource(R.string.review_children)} $children")
        if (infants > 0) add("${stringResource(R.string.review_infants)} $infants")
        if (pets > 0) add("${stringResource(R.string.review_pets)} $pets")
    }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = CreamPage,
        contentColor = Ink
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(stringResource(R.string.review_title), color = Ink, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    Text(stringResource(R.string.review_subtitle), color = Muted, fontSize = 14.sp)
                }
            }
            // The place
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    DataUrlAwareImage(
                        url = listing.sortedImageUrls.firstOrNull(),
                        contentDescription = null,
                        modifier = Modifier
                            .size(64.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Tan)
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(listing.title, color = Ink, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 2)
                        val host = listing.hostName?.trim().orEmpty()
                        if (host.isNotEmpty()) {
                            Text(stringResource(R.string.review_hosted_by, host), color = Muted, fontSize = 13.sp)
                        }
                    }
                }
            }
            // Your stay
            item {
                Surface(color = Color.White, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                    Column {
                        ReviewRow(
                            icon = Icons.Filled.DateRange,
                            label = stringResource(R.string.review_dates),
                            value = "$checkIn → $checkOut · $nightsText",
                            enabled = !isSubmitting,
                            onEdit = onEditDates
                        )
                        HorizontalDivider(color = Tan, modifier = Modifier.padding(start = 46.dp))
                        ReviewRow(
                            icon = Icons.Filled.People,
                            label = stringResource(R.string.review_guests),
                            value = guestParts.joinToString(" · "),
                            enabled = !isSubmitting,
                            onEdit = onEditGuests
                        )
                    }
                }
            }
            // Price
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.review_price), color = Ink, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                    if (quote != null) {
                        QuoteLine(
                            label = stringResource(
                                R.string.pricing_nights,
                                com.quickin.app.CurrencyManager.format(quote.nightlyAvg),
                                quote.nights
                            ),
                            value = com.quickin.app.CurrencyManager.format(quote.subtotal)
                        )
                        if (quote.hasDiscount) {
                            QuoteLine(
                                label = stringResource(R.string.growth_discount_off_label, quote.discountPercent),
                                value = "−" + com.quickin.app.CurrencyManager.format(quote.subtotal - quote.total),
                                valueColor = GoldDeep
                            )
                        }
                    } else {
                        QuoteLine(
                            label = stringResource(
                                R.string.detail_nights,
                                com.quickin.app.CurrencyManager.format(listing.pricePerNight),
                                nights
                            ),
                            value = com.quickin.app.CurrencyManager.format(displayTotal)
                        )
                    }
                    HorizontalDivider(color = Tan)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(stringResource(R.string.detail_total), color = Ink, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                        Text(com.quickin.app.CurrencyManager.format(displayTotal), color = Ink, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    }
                }
            }
            // Reassurance: nothing is charged now.
            item {
                Surface(color = Color(0xFF2E7D32).copy(alpha = 0.08f), shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.Top, modifier = Modifier.padding(14.dp)) {
                        Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = Color(0xFF2E7D32), modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(12.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(stringResource(R.string.review_no_charge_title), color = Ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                            Text(stringResource(R.string.review_no_charge_body), color = Muted, fontSize = 13.sp)
                        }
                    }
                }
            }
            item { CancellationPolicySection(policy = cancellationPolicy) }
            if (error != null) {
                item { Text(error, color = ErrorRed, fontSize = 14.sp) }
            }
            item {
                GradientButton(
                    onClick = onSend,
                    enabled = !isSubmitting,
                    modifier = Modifier.fillMaxWidth(),
                    height = 54.dp
                ) {
                    if (isSubmitting) {
                        CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.height(22.dp))
                    } else {
                        Text(stringResource(R.string.review_send), color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                    }
                }
            }
        }
    }
}

/** One "Dates / Guests" row of the review sheet, with an Edit link back. */
@Composable
private fun ReviewRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String,
    enabled: Boolean,
    onEdit: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 12.dp)
    ) {
        Icon(icon, contentDescription = null, tint = Burgundy, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(label, color = Muted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            Text(value, color = Ink, fontSize = 15.sp, fontWeight = FontWeight.Medium)
        }
        TextButton(onClick = onEdit, enabled = enabled) {
            Text(stringResource(R.string.review_edit), color = Burgundy, fontWeight = FontWeight.SemiBold)
        }
    }
}

/**
 * The boutique detail hero. A single-photo listing gets a slow Ken Burns drift; multi-photo
 * listings keep a swipeable pager with a "2 / 5" indicator. Either way a dark legibility
 * gradient is laid over the bottom so the photo counter reads. Back, share and save live in
 * the page-title bar above (see [ListingDetailScreen]), not floating on the photo.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DetailHero(listing: Listing) {
    val urls = listing.sortedImageUrls
    val heroHeight = 320.dp
    // Tapping a hero photo opens the full-screen, zoomable lightbox (below). Shared pager state so
    // the lightbox can open on the photo the guest is currently viewing.
    var lightboxOpen by remember { mutableStateOf(false) }
    val pagerState = rememberPagerState(pageCount = { urls.size })
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(heroHeight)
    ) {
        if (urls.size > 1) {
            HorizontalPager(state = pagerState, modifier = Modifier.fillMaxSize()) { page ->
                // Constrain the page image to the hero box explicitly (fixed height + width +
                // Crop + clip) so it can never lay out at the photo's intrinsic pixel size and
                // stretch the screen — the responsiveness fix. DataUrlAwareImage handles both
                // http(s) photos (Coil) and device-uploaded base64 `data:` photos (decoded).
                DataUrlAwareImage(
                    url = urls[page],
                    contentDescription = null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(heroHeight)
                        .clip(RoundedCornerShape(0.dp))
                        .background(Tan)
                        .clickable { lightboxOpen = true }
                )
            }
            Surface(
                shape = RoundedCornerShape(50),
                color = Ink.copy(alpha = 0.55f),
                modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp)
            ) {
                Text(
                    "${pagerState.currentPage + 1} / ${urls.size}",
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        } else {
            KenBurnsImage(
                url = urls.firstOrNull(),
                contentDescription = listing.title,
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(enabled = urls.isNotEmpty()) { lightboxOpen = true }
            )
        }
        // Legibility gradient along the bottom, so the "2 / 5" photo counter always reads.
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color.Transparent,
                        1f to Ink.copy(alpha = 0.40f)
                    )
                )
        )
    }

    // Full-screen, zoomable photo lightbox — opens on tapping a hero photo.
    if (lightboxOpen && urls.isNotEmpty()) {
        PhotoLightbox(
            urls = urls,
            initialIndex = if (urls.size > 1) pagerState.currentPage else 0,
            onClose = { lightboxOpen = false }
        )
    }
}

/**
 * A full-screen, dark, zoomable photo lightbox shown over the listing detail when a hero photo is
 * tapped. The photos live in a swipeable [HorizontalPager] (so paging between them still works);
 * each page supports pinch-to-zoom + double-tap-to-zoom (clamped ~1x–4x) with drag-to-pan while
 * zoomed. A close (X) button sits at the top-end and an "n / total" counter at the bottom.
 */
@Composable
private fun PhotoLightbox(
    urls: List<String>,
    initialIndex: Int,
    onClose: () -> Unit
) {
    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        val startPage = initialIndex.coerceIn(0, (urls.size - 1).coerceAtLeast(0))
        val pagerState = rememberPagerState(initialPage = startPage, pageCount = { urls.size })
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
        ) {
            HorizontalPager(state = pagerState, modifier = Modifier.fillMaxSize()) { page ->
                ZoomablePhoto(url = urls[page])
            }
            // Close (X) — frosted circle at the top end, below the status bar (RTL-mirrored).
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .padding(12.dp)
                    .size(42.dp)
                    .background(Color.White.copy(alpha = 0.18f), CircleShape)
                    .clickable(onClick = onClose),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Filled.Close,
                    contentDescription = stringResource(R.string.cd_back),
                    tint = Color.White,
                    modifier = Modifier.size(22.dp)
                )
            }
            // "n / total" counter pinned to the bottom.
            Surface(
                shape = RoundedCornerShape(50),
                color = Color.White.copy(alpha = 0.18f),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .statusBarsPadding()
                    .padding(bottom = 28.dp)
            ) {
                Text(
                    "${pagerState.currentPage + 1} / ${urls.size}",
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                )
            }
        }
    }
}

/**
 * One pinch/double-tap zoomable photo page inside [PhotoLightbox]. Scale is clamped to ~1x–4x; a
 * double-tap toggles between fit (1x) and a 2.5x zoom, and while zoomed dragging pans the image.
 * At 1x the offset is pinned to zero so horizontal swipes fall through to the pager.
 */
@Composable
private fun ZoomablePhoto(url: String) {
    var scale by remember { mutableStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectTapGestures(
                    onDoubleTap = {
                        if (scale > 1f) {
                            scale = 1f
                            offset = Offset.Zero
                        } else {
                            scale = 2.5f
                        }
                    }
                )
            }
            .pointerInput(Unit) {
                detectTransformGestures { _, pan, zoom, _ ->
                    scale = (scale * zoom).coerceIn(1f, 4f)
                    offset = if (scale > 1f) offset + pan else Offset.Zero
                }
            },
        contentAlignment = Alignment.Center
    ) {
        // Zoom/pan is applied via graphicsLayer to whichever image we draw (Fit scale preserved).
        val imageModifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                translationX = offset.x
                translationY = offset.y
            }
        if (AvatarImage.isDataUrl(url)) {
            // Device-uploaded photos are base64 `data:` URLs Coil can't fetch — decode off the main
            // thread and render, keeping the same Fit scale + zoom/pan transform.
            var bitmap by remember(url) { mutableStateOf<android.graphics.Bitmap?>(null) }
            LaunchedEffect(url) {
                bitmap = withContext(Dispatchers.IO) { AvatarImage.decodeDataUrlToBitmap(url) }
            }
            val bmp = bitmap
            if (bmp != null) {
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = imageModifier
                )
            }
        } else {
            AsyncImage(
                model = url,
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = imageModifier
            )
        }
    }
}

/**
 * "What this place offers" — the listing's amenities as an icon+label grid (two per row).
 * Each amenity maps to a representative Material icon, falling back to a generic check.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AmenitiesSection(amenities: List<String>) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        SectionHeader(stringResource(R.string.detail_what_offers))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            maxItemsInEachRow = 2,
            modifier = Modifier.fillMaxWidth()
        ) {
            amenities.forEach { amenity ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Tan.copy(alpha = 0.5f),
                    modifier = Modifier.fillMaxWidth(0.46f)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp)
                    ) {
                        Icon(
                            amenityIcon(amenity),
                            contentDescription = null,
                            tint = Burgundy,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(amenityLabel(amenity), color = Ink, fontSize = 14.sp, maxLines = 2)
                    }
                }
            }
        }
    }
}

/** "Cancellation policy" row — the host-set policy name + its one-line explanation.
 *  Every viewer sees it; copy + name follow the app locale (RTL-safe). */
@Composable
private fun CancellationPolicySection(policy: String) {
    val p = com.quickin.app.CancellationPolicy.from(policy)
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        SectionHeader(stringResource(R.string.cancel_policy))
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = Tan.copy(alpha = 0.5f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.Top,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp)
            ) {
                Icon(
                    Icons.Filled.EventBusy,
                    contentDescription = null,
                    tint = Burgundy,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(12.dp))
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(stringResource(p.labelRes), color = Ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    Text(stringResource(p.descRes), color = Ink.copy(alpha = 0.7f), fontSize = 13.sp)
                }
            }
        }
    }
}

/** "Check-in & check-out" — the listing's host-set times, formatted for the app locale. */
@Composable
private fun CheckTimesSection(checkIn: String, checkOut: String) {
    val locale = androidx.compose.ui.platform.LocalConfiguration.current.locales[0]
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        SectionHeader(stringResource(R.string.check_times_title))
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = Tan.copy(alpha = 0.5f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(24.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(stringResource(R.string.check_times_check_in), color = Ink.copy(alpha = 0.7f), fontSize = 13.sp)
                    Text(
                        com.quickin.app.CheckTimes.display(checkIn, com.quickin.app.CheckTimes.DEFAULT_CHECK_IN, locale),
                        color = Ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(stringResource(R.string.check_times_check_out), color = Ink.copy(alpha = 0.7f), fontSize = 13.sp)
                    Text(
                        com.quickin.app.CheckTimes.display(checkOut, com.quickin.app.CheckTimes.DEFAULT_CHECK_OUT, locale),
                        color = Ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

/** Maps an amenity label to a representative icon (case-insensitive), defaulting to a check. */
private fun amenityIcon(amenity: String): ImageVector = when (amenity.trim().lowercase()) {
    "wifi" -> Icons.Filled.Wifi
    "pool" -> Icons.Filled.Pool
    "kitchen" -> Icons.Filled.Kitchen
    "air conditioning" -> Icons.Filled.AcUnit
    "free parking" -> Icons.Filled.LocalParking
    "washer" -> Icons.Filled.LocalLaundryService
    "tv" -> Icons.Filled.Tv
    "heating" -> Icons.Filled.Thermostat
    "workspace" -> Icons.Filled.Work
    "gym" -> Icons.Filled.FitnessCenter
    "beach access" -> Icons.Filled.BeachAccess
    "pets allowed" -> Icons.Filled.Pets
    "hot tub" -> Icons.Filled.HotTub
    "bbq grill" -> Icons.Filled.OutdoorGrill
    "breakfast" -> Icons.Filled.FreeBreakfast
    else -> Icons.Filled.CheckCircle
}

/**
 * A tappable outlined "date field" for the reserve panel. Shows its label and the selected date
 * (e.g. "Mar 10") or an "Add" placeholder; tapping opens the custom [DateRangePickerSheet].
 */
@Composable
private fun DateTapField(
    label: String,
    value: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val date = parseLocalDate(value.ifBlank { null })
    val shown = date?.let {
        "${it.month.getDisplayName(java.time.format.TextStyle.SHORT, java.util.Locale.ENGLISH)} ${it.dayOfMonth}"
    }
    Surface(
        color = Color.White,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, Tan),
        modifier = modifier
            .height(60.dp)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Filled.DateRange, contentDescription = null, tint = Burgundy, modifier = Modifier.height(20.dp))
            Spacer(Modifier.width(10.dp))
            Column {
                Text(label, color = Muted, fontSize = 12.sp)
                Text(
                    shown ?: stringResource(R.string.detail_add),
                    color = if (shown != null) Ink else Muted,
                    fontSize = 15.sp,
                    fontWeight = if (shown != null) FontWeight.SemiBold else FontWeight.Normal
                )
            }
        }
    }
}

// ---- Host availability manager ---------------------------------------------

/**
 * Host-only "Manage availability" bottom sheet for the open listing. The host:
 *  • picks a start → end range (the same boutique calendar; already-unavailable days are greyed)
 *    and taps "Block dates" to POST a manual block (half-open `[start, end)`);
 *  • sees the current manual blocks, each removable; and
 *  • sees booked guest spans read-only.
 * The list refreshes after every add/remove (driven by [com.quickin.app.AvailabilityViewModel]).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AvailabilityManagerSheet(
    state: com.quickin.app.HostAvailabilityUiState,
    onAddBlock: (start: String, end: String, note: String?) -> Unit,
    onRemoveBlock: (blockId: String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    // The range the host is about to block (yyyy-MM-dd), plus an optional note.
    var pendingStart by remember { mutableStateOf<String?>(null) }
    var pendingEnd by remember { mutableStateOf<String?>(null) }
    var note by remember { mutableStateOf("") }
    var showPicker by remember { mutableStateOf(false) }

    // Block picker — greys out days already booked/blocked so the host can't double-book.
    if (showPicker) {
        DateRangePickerSheet(
            initialCheckIn = pendingStart,
            initialCheckOut = pendingEnd,
            unavailableRanges = state.ranges,
            onApply = { s, e ->
                pendingStart = s
                pendingEnd = e
                showPicker = false
            },
            onDismiss = { showPicker = false }
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = CreamPage,
        contentColor = Ink
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
        ) {
            item {
                Text(
                    stringResource(R.string.availability_manage),
                    color = Ink,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    modifier = Modifier.padding(top = 4.dp, bottom = 2.dp)
                )
                Text(
                    stringResource(R.string.availability_manage_subtitle),
                    color = Muted,
                    fontSize = 13.sp
                )
                Spacer(Modifier.height(16.dp))
            }

            // ---- Add-block form ----
            item {
                val rangeLabel = if (pendingStart != null && pendingEnd != null) {
                    "$pendingStart → $pendingEnd"
                } else null
                Surface(
                    color = Color.White,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, Tan),
                    modifier = Modifier.fillMaxWidth().clickable { showPicker = true }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.DateRange, contentDescription = null, tint = Burgundy, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(10.dp))
                        Text(
                            rangeLabel ?: stringResource(R.string.availability_pick_range),
                            color = if (rangeLabel != null) Ink else Muted,
                            fontSize = 15.sp,
                            fontWeight = if (rangeLabel != null) FontWeight.SemiBold else FontWeight.Normal
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text(stringResource(R.string.availability_note_optional)) },
                    singleLine = true,
                    shape = RoundedCornerShape(18.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Burgundy,
                        unfocusedBorderColor = Tan,
                        focusedLabelColor = Burgundy,
                        cursorColor = Burgundy,
                        focusedContainerColor = Color.White,
                        unfocusedContainerColor = Color.White
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                val canAdd = pendingStart != null && pendingEnd != null && !state.isAdding
                Button(
                    onClick = {
                        val s = pendingStart
                        val e = pendingEnd
                        if (s != null && e != null) {
                            onAddBlock(s, e, note.ifBlank { null })
                            // Reset the form for the next block; the list refreshes via the VM.
                            pendingStart = null
                            pendingEnd = null
                            note = ""
                        }
                    },
                    enabled = canAdd,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Burgundy,
                        contentColor = Color.White,
                        disabledContainerColor = Burgundy.copy(alpha = 0.4f),
                        disabledContentColor = Color.White
                    ),
                    modifier = Modifier.fillMaxWidth().height(50.dp)
                ) {
                    if (state.isAdding) {
                        CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(22.dp))
                    } else {
                        Icon(Icons.Filled.Add, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.availability_block_dates), fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                    }
                }
                if (state.error != null) {
                    Spacer(Modifier.height(8.dp))
                    Text(state.error, color = ErrorRed, fontSize = 13.sp)
                }
                Spacer(Modifier.height(20.dp))
            }

            // ---- Current blocks (removable) ----
            item {
                SectionHeader(stringResource(R.string.availability_blocked))
                Spacer(Modifier.height(10.dp))
            }
            if (state.isLoading && state.ranges.isEmpty()) {
                item {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 8.dp)) {
                        CircularProgressIndicator(color = Burgundy, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(10.dp))
                        Text(stringResource(R.string.availability_loading), color = Muted, fontSize = 14.sp)
                    }
                }
            } else if (state.blocks.isEmpty()) {
                item {
                    Text(stringResource(R.string.availability_no_blocks), color = Muted, fontSize = 14.sp)
                }
            } else {
                items(state.blocks, key = { it.id }) { block ->
                    AvailabilityRow(
                        range = block,
                        removable = !block.external,
                        removing = state.removingId == block.id,
                        onRemove = { onRemoveBlock(block.id) }
                    )
                    Spacer(Modifier.height(10.dp))
                }
            }

            // ---- Booked spans (read-only) ----
            if (state.booked.isNotEmpty()) {
                item {
                    Spacer(Modifier.height(10.dp))
                    SectionHeader(stringResource(R.string.availability_booked))
                    Spacer(Modifier.height(10.dp))
                }
                items(state.booked, key = { "booked-" + it.id + it.start }) { booked ->
                    AvailabilityRow(
                        range = booked,
                        removable = false,
                        removing = false,
                        onRemove = {}
                    )
                    Spacer(Modifier.height(10.dp))
                }
            }
        }
    }
}

/**
 * One row in the availability manager: the span's date range plus either a remove button
 * (manual host blocks) or a read-only "Booked" lock (guest reservations). Shows the host's note
 * under a block when present. A block imported from a connected calendar is read-only too: only
 * that calendar can lift it.
 */
@Composable
private fun AvailabilityRow(
    range: com.quickin.app.AvailabilityRange,
    removable: Boolean,
    removing: Boolean,
    onRemove: () -> Unit
) {
    Surface(
        color = Color.White,
        shape = RoundedCornerShape(16.dp),
        shadowElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                if (removable) Icons.Filled.EventBusy else Icons.Filled.Lock,
                contentDescription = null,
                tint = if (removable) Burgundy else Muted,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(range.dateRangeText, color = Ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                if (!range.note.isNullOrBlank()) {
                    Text(range.note, color = Muted, fontSize = 13.sp, maxLines = 2)
                }
                if (range.external) {
                    Text(stringResource(R.string.calendar_sync_connected), color = Muted, fontSize = 13.sp)
                }
            }
            if (removable) {
                if (removing) {
                    CircularProgressIndicator(color = Burgundy, strokeWidth = 2.dp, modifier = Modifier.size(22.dp))
                } else {
                    IconButton(onClick = onRemove) {
                        Icon(
                            Icons.Filled.Close,
                            contentDescription = stringResource(R.string.availability_remove),
                            tint = ErrorRed
                        )
                    }
                }
            }
        }
    }
}

/** One labelled +/- row of the guest breakdown (adults/children/infants/pets). */
@Composable
private fun GuestStepperRow(
    label: String,
    sub: String,
    value: Int,
    min: Int,
    max: Int,
    onChange: (Int) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(label, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            Text(sub, fontSize = 12.sp, color = Muted)
        }
        IconButton(
            onClick = { onChange(value - 1) },
            enabled = value > min,
            modifier = Modifier.semantics { contentDescription = "Decrease $label" }
        ) {
            Text("−", fontSize = 22.sp, color = if (value > min) Burgundy else Muted)
        }
        Text(
            "$value",
            modifier = Modifier.widthIn(min = 24.dp).padding(horizontal = 4.dp),
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold
        )
        IconButton(
            onClick = { onChange(value + 1) },
            enabled = value < max,
            modifier = Modifier.semantics { contentDescription = "Increase $label" }
        ) {
            Text("+", fontSize = 22.sp, color = if (value < max) Burgundy else Muted)
        }
    }
}
