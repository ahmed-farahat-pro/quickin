package com.quickin.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.annotation.StringRes
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.quickin.app.ui.AddListingScreen
import com.quickin.app.ui.AppGuideChooser
import com.quickin.app.ui.AppGuideOverlay
import com.quickin.app.ui.AppGuidePrefs
import com.quickin.app.ui.GuideTargets
import com.quickin.app.ui.LocalGuideTargets
import com.quickin.app.ui.guideTarget
import com.quickin.app.ui.FormDraftsViewModel
import com.quickin.app.ui.qkSwap
import com.quickin.app.ui.AuthScreen
import com.quickin.app.ui.CompleteAccountScreen
import com.quickin.app.ui.CompleteProfileScreen
import com.quickin.app.ui.IdentityRejectedNotice
import com.quickin.app.ui.DisputeScreen
import com.quickin.app.ui.EditListingScreen
import com.quickin.app.ui.ForgotPasswordScreen
import com.quickin.app.ui.HostAnalyticsScreen
import com.quickin.app.ui.HostApplyScreen
import com.quickin.app.ui.HostEarningsScreen
import com.quickin.app.ui.HostProfileScreen
import com.quickin.app.ui.avatarInitials
import com.quickin.app.ui.HostScreen
import com.quickin.app.ui.ListingDetailScreen
import com.quickin.app.ui.HostCalendarScreen
import com.quickin.app.ui.ListingsScreen
import com.quickin.app.ui.ReceiptsScreen
import com.quickin.app.ui.nightsBetween
import com.quickin.app.ui.NotificationsScreen
import com.quickin.app.ui.HostCommentsScreen
import com.quickin.app.ui.OtpScreen
import com.quickin.app.ui.PaymentSheet
import com.quickin.app.ui.ProfileScreen
import com.quickin.app.ui.ProfileSettingsScreen
import com.quickin.app.ui.ProfileSignInCta
import com.quickin.app.ui.ReservationDetailScreen
import com.quickin.app.ui.ReservationsScreen
import com.quickin.app.ui.SplashScreen
import com.quickin.app.ui.WishlistScreen
import com.quickin.app.ui.theme.Burgundy
import com.quickin.app.ui.theme.Cream
import com.quickin.app.ui.theme.CreamPage
import com.quickin.app.ui.theme.Muted
import com.quickin.app.ui.theme.Tan
import com.quickin.app.ui.theme.QuickInTheme
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class MainActivity : AppCompatActivity() {

    // Emits the Google OAuth id_token captured from a Custom Tabs redirect, so the
    // composable layer can exchange it for a session.
    private val _googleIdToken = MutableStateFlow<String?>(null)
    val googleIdToken: StateFlow<String?> = _googleIdToken.asStateFlow()

    // Emits a deep link parsed from an incoming VIEW intent (App Link or quickin:// scheme),
    // so the composable layer can fetch the entity and open its detail. Null when none pending.
    private val _pendingDeepLink = MutableStateFlow<DeepLink?>(null)
    val pendingDeepLink: StateFlow<DeepLink?> = _pendingDeepLink.asStateFlow()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // osmdroid requires a User-Agent for its OSM tile requests (else the public tile
        // servers reject them). Must be set before any MapView is shown.
        org.osmdroid.config.Configuration.getInstance().userAgentValue = packageName
        handleIntent(intent)
        setContent {
            QuickInTheme {
                AppRoot()
            }
        }
    }

    // Activity is singleTask, so OAuth redirects AND deep links arrive here rather than a new
    // instance.
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    /**
     * Inspects an incoming VIEW intent and parses it as a Quick In deep link
     * (App Link / quickin:// scheme). A link we don't recognize is ignored.
     */
    private fun handleIntent(intent: Intent?) {
        if (intent == null) return
        val data: Uri? = intent.data
        if (data != null) {
            if (intent.action != Intent.ACTION_VIEW) return
            DeepLink.parse(data)?.let { _pendingDeepLink.value = it }
            return
        }
        // A push tapped while the app was in the background: the system draws it and launches
        // us with the FCM data payload as extras (no data URI). Its relative link is rewritten
        // to the app scheme and parsed like any other deep link; `/messages`, `/ops` and
        // unknown links route nowhere.
        val extras = intent.extras ?: return
        val link = runCatching {
            NotificationLinkRules.pushLink(extras.getString("type"), extras.getString("link"))
        }.getOrNull() ?: return
        DeepLink.parse(Uri.parse(link))?.let { _pendingDeepLink.value = it }
    }

    /** Consumed by the composable layer once the token has been used. */
    fun clearGoogleIdToken() {
        _googleIdToken.value = null
    }

    /** Routes [link] exactly like an inbound deep link (used by in-app notification rows). */
    fun openDeepLink(link: DeepLink) {
        _pendingDeepLink.value = link
    }

    /** Consumed by the composable layer once the deep link has been routed. */
    fun clearPendingDeepLink() {
        _pendingDeepLink.value = null
    }
}

/**
 * One destination in the glossy bottom tab bar. [key] is a stable, locale-independent identifier
 * used for navigation/data-refresh logic; [labelRes] is the translated label shown to the user.
 */
private data class TabItem(val key: String, @StringRes val labelRes: Int, val icon: ImageVector)

// The single, unified tab set for EVERY account — Explore · Wishlist · Trips · Profile.
// One account per person: a host keeps all of these guest abilities and reaches host features
// (manage listings + incoming reservations) from the Profile tab, not a separate tab set.
private val GUEST_TABS = listOf(
    TabItem("Explore", R.string.tab_explore, Icons.Filled.Explore),
    TabItem("wishlist", R.string.tab_wishlist, Icons.Filled.Favorite),
    TabItem("Trips", R.string.tab_trips, Icons.Filled.CalendarToday),
    TabItem("Profile", R.string.tab_profile, Icons.Filled.Person)
)

/**
 * Glossy bottom tab bar: a soft translucent cream bar where the SELECTED tab sits
 * in a raised white rounded "pill" (icon + label) with a shadow — the glossy look.
 */
@Composable
private fun GlossyTabBar(tabs: List<TabItem>, selected: Int, onSelect: (Int) -> Unit) {
    // A frosted cream bar with a hairline gold gloss along its top edge — the selected
    // tab rides in a raised white pill that springs + lifts as you switch.
    Surface(
        color = Cream.copy(alpha = 0.96f),
        shadowElevation = 18.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Subtle gold gloss line at the top of the bar.
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(
                        androidx.compose.ui.graphics.Brush.horizontalGradient(
                            listOf(
                                Color.Transparent,
                                com.quickin.app.ui.theme.GoldLight.copy(alpha = 0.55f),
                                Color.Transparent
                            )
                        )
                    )
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 6.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                tabs.forEachIndexed { index, tab ->
                    val isSelected = selected == index
                    val label = stringResource(tab.labelRes)
                    // Animated selection: the white pill fades + springs in, the colors
                    // cross-fade, and the shadow lifts — so switching tabs is *felt*.
                    val pillColor by animateColorAsState(
                        if (isSelected) Color.White else Color.Transparent,
                        animationSpec = tween(320), label = "pill"
                    )
                    val contentTint by animateColorAsState(
                        if (isSelected) Burgundy else Muted,
                        animationSpec = tween(320), label = "tint"
                    )
                    val pillScale by animateFloatAsState(
                        if (isSelected) 1f else 0.86f,
                        animationSpec = spring(dampingRatio = 0.55f, stiffness = 320f), label = "scale"
                    )
                    val pillElevation by animateDpAsState(
                        if (isSelected) 10.dp else 0.dp,
                        animationSpec = tween(320), label = "elev"
                    )
                    // The App guide highlights the Wishlist / Trips / Profile tabs. Reported before
                    // the scale, so the cutout sits on the full-size pill whichever tab is selected.
                    val guideAnchor = when (tab.key) {
                        "wishlist" -> GuideRules.Anchor.TAB_WISHLIST
                        "Trips" -> GuideRules.Anchor.TAB_TRIPS
                        "Profile" -> GuideRules.Anchor.TAB_PROFILE
                        else -> null
                    }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                        modifier = Modifier
                            .then(if (guideAnchor != null) Modifier.guideTarget(guideAnchor) else Modifier)
                            .scale(pillScale)
                            .clip(RoundedCornerShape(22.dp))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) { onSelect(index) }
                            .shadow(pillElevation, RoundedCornerShape(22.dp), clip = false)
                            .background(pillColor, RoundedCornerShape(22.dp))
                            .padding(horizontal = 14.dp, vertical = 9.dp)
                    ) {
                        Icon(
                            tab.icon,
                            contentDescription = label,
                            tint = contentTint,
                            modifier = Modifier.size(24.dp)
                        )
                        Text(
                            label,
                            color = contentTint,
                            fontSize = 11.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AppRoot() {
    var showSplash by remember { mutableStateOf(true) }

    // Hold the splash for ~1.6s (covers the ~1.1s zoom), then fade into the app.
    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(1600)
        showSplash = false
    }

    Crossfade(
        targetState = showSplash,
        animationSpec = tween(durationMillis = 500),
        label = "splash"
    ) { splash ->
        if (splash) {
            SplashScreen()
        } else {
            MainApp()
        }
    }
}

@Composable
private fun MainApp() {
    val authViewModel: AuthViewModel = viewModel()
    val authState by authViewModel.state.collectAsState()
    val forgotState by authViewModel.forgot.collectAsState()
    // Drives the "Apply to host" form (submitting spinner, inline error, submitted).
    val hostApplyState by authViewModel.hostApply.collectAsState()
    val completeIdentityState by authViewModel.completeIdentity.collectAsState()
    val completeProfileState by authViewModel.completeProfile.collectAsState()
    // Whether an account deletion is in flight (drives the settings delete dialog's spinner).
    val deletingAccount by authViewModel.deletingAccount.collectAsState()

    val listingsViewModel: ListingsViewModel = viewModel()
    val listingsState by listingsViewModel.state.collectAsState()
    // Section 10: natural-language ("Ask AI") search state on the Explore screen.
    val aiSearchState by listingsViewModel.aiSearch.collectAsState()
    // Place-autocomplete suggestions for the Explore location search field.
    val placeSuggestionsState by listingsViewModel.placeSuggestions.collectAsState()
    // The "More from this host" rail for whichever listing detail is open.
    val moreFromHostState by listingsViewModel.hostListings.collectAsState()

    val bookingsViewModel: BookingsViewModel = viewModel()
    val reservationsState by bookingsViewModel.reservations.collectAsState()
    val reserveState by bookingsViewModel.reserve.collectAsState()
    val detailState by bookingsViewModel.detail.collectAsState()
    val paymentState by bookingsViewModel.payment.collectAsState()

    val hostViewModel: HostViewModel = viewModel()
    val hostBookingsState by hostViewModel.bookings.collectAsState()
    val createListingState by hostViewModel.create.collectAsState()
    // Section 10: AI listing-description writer + host analytics dashboard.
    val aiWriterState by hostViewModel.aiWriter.collectAsState()
    val hostAnalyticsState by hostViewModel.analytics.collectAsState()
    // Host "My listings" tab (approval status, ownership doc, discounts, seasonal pricing).
    val hostListingsState by hostViewModel.listings.collectAsState()
    // The platform commission, so the host price fields can show what a guest will pay.
    // Loaded once (the ViewModel no-ops if it already has it) and null until it arrives.
    val commission by hostViewModel.commission.collectAsState()
    // Whether this host may add a listing; the wizard shows the reason when not.
    val listingGate by hostViewModel.listingGate.collectAsState()
    // The resort / compound catalog behind the host location step's picker, loaded per area.
    val resortCatalog by hostViewModel.resorts.collectAsState()
    LaunchedEffect(Unit) {
        hostViewModel.loadCommission()
        hostViewModel.loadListingGate()
    }
    // The host's full listing edit (every field + photos) — saving re-queues it for admin review.
    val editListingState by hostViewModel.edit.collectAsState()
    val ownershipDocState by hostViewModel.ownershipDoc.collectAsState()
    // The host's own takedown of a listing — Quick In has no host-facing delete.
    val listingVisibilityState by hostViewModel.visibility.collectAsState()
    val guestPreviewState by hostViewModel.guestPreview.collectAsState()

    // Money views (Section 9 — MOCK): host earnings/payouts + guest receipts.
    val moneyViewModel: MoneyViewModel = viewModel()
    val hostEarningsState by moneyViewModel.earnings.collectAsState()
    val receiptsState by moneyViewModel.receipts.collectAsState()

    // Public listing comments (replaced host ⇄ guest messaging) + the host's "Guest questions".
    val commentsViewModel: CommentsViewModel = viewModel()
    val listingCommentsState by commentsViewModel.listing.collectAsState()
    val hostCommentsState by commentsViewModel.host.collectAsState()


    val notificationsViewModel: NotificationsViewModel = viewModel()
    val notificationsState by notificationsViewModel.state.collectAsState()

    val profileSettingsViewModel: ProfileSettingsViewModel = viewModel()
    val profileSettingsState by profileSettingsViewModel.state.collectAsState()

    // Trust & Safety: identity verification (Profile), host trust badges + report (listing detail).
    val trustViewModel: TrustViewModel = viewModel()
    val verificationState by trustViewModel.verification.collectAsState()
    val hostBadgesState by trustViewModel.hostBadges.collectAsState()
    val hostProfileState by trustViewModel.hostProfile.collectAsState()
    val reportState by trustViewModel.report.collectAsState()

    // The host's payout method — where Quick In sends their earnings (Profile tab).
    val payoutViewModel: PayoutViewModel = viewModel()

    // Half-finished host forms (add listing) and the staged ID-verification photos.
    // Held here, outside every composable, because the bottom bar and the host tab bar both REMOVE
    // a tab's body from composition when you leave it — which is what threw a host's typing away.
    // MainActivity only ever clears these on sign-out; the screens themselves do the editing.
    val formDrafts: FormDraftsViewModel = viewModel()
    val payoutState by payoutViewModel.payout.collectAsState()

    // Wishlist (saved stays) + reviews (listing reviews + leave-a-review).
    val wishlistViewModel: WishlistViewModel = viewModel()
    val wishlistState by wishlistViewModel.state.collectAsState()

    val reviewsViewModel: ReviewsViewModel = viewModel()
    val listingReviewsState by reviewsViewModel.listingReviews.collectAsState()
    val reviewSubmitState by reviewsViewModel.submit.collectAsState()
    // Two-way reviews: host's reviewable past guests + reviews received about the signed-in user.
    val reviewGuestsState by reviewsViewModel.reviewGuests.collectAsState()
    val receivedReviewsState by reviewsViewModel.receivedReviews.collectAsState()

    // Live availability for the open listing: greyed days in the guest picker (guest state) +
    // the host's block/unblock manager (host state).
    val availabilityViewModel: AvailabilityViewModel = viewModel()
    val hostCalendarViewModel: HostCalendarViewModel = viewModel()
    val hostCalendarState by hostCalendarViewModel.state.collectAsState()
    val availabilityGuestState by availabilityViewModel.guest.collectAsState()
    val availabilityHostState by availabilityViewModel.host.collectAsState()

    // Unified account: EVERYONE gets the guest tab set (Explore · Wishlist · Trips · Profile). A host keeps every guest ability and reaches host features (manage listings +
    // incoming reservations) from the Profile tab — the whole tab set no longer switches on role.
    val isHost = authState.isHost
    // Whether this device still owes the account the one-time host welcome (see HostWelcomeRules).
    val hostWelcome by authViewModel.hostWelcome.collectAsState()
    val tabs = GUEST_TABS

    var selectedTab by remember { mutableIntStateOf(0) }
    // Stable key of the currently-selected tab — used for role-agnostic "which tab is this" checks
    // (locale-independent, unlike the translated display label).
    val currentTabKey = tabs.getOrNull(selectedTab)?.key
    var selectedListing by remember { mutableStateOf<Listing?>(null) }
    // True when [selectedListing] is a host previewing their OWN listing as a guest sees it
    // ("See it as a guest" on a host listing card). Drives the preview banner and switches every
    // guest action off; also forces isOwnHost false so the guest reserve panel renders in place
    // of the host-only editor / calendar / availability shortcuts.
    var previewingAsGuest by remember { mutableStateOf(false) }
    // True while the host "Add a listing" route (full-screen) is open (from the Listings tab).
    var showAddListing by remember { mutableStateOf(false) }
    // The host's own listing being edited in the full editor (every field + photos), or null.
    // Opened from a host listing card or from the listing detail's host controls.
    var editingListing by remember { mutableStateOf<Listing?>(null) }
    // Id of a reservation whose detail (QR card) screen is open, or null.
    var selectedReservationId by remember { mutableStateOf<String?>(null) }
    // The MOCK payment sheet's target when open: (bookingId, nightly EGP, nights), or null.
    // Shown after a guest creates a booking, and from an unpaid reservation's "Pay now".
    var pendingPayment by remember { mutableStateOf<Triple<String, Int, Int>?>(null) }
    // True while the host dashboard (full-screen) is open.
    var showHost by remember { mutableStateOf(false) }

    /** The listing whose pricing calendar is open, or null. Host-only; opened from the
     *  listing detail and sitting above it, so Back returns there. */
    var calendarListing by remember { mutableStateOf<Listing?>(null) }
    // True while the guest "Receipts" screen (full-screen) is open (Section 9 — money views).
    var showReceipts by remember { mutableStateOf(false) }
    // True while the host "Earnings & payouts" screen (full-screen) is open (Section 9 — money views).
    var showEarnings by remember { mutableStateOf(false) }
    // True while the host "Analytics" dashboard (full-screen) is open (Section 10).
    var showAnalytics by remember { mutableStateOf(false) }
    // True while the profile-settings (edit profile) screen (full-screen) is open.
    var showProfileSettings by remember { mutableStateOf(false) }
    // True while the "Apply to host" application form (full-screen) is open, from the Profile card.
    var showHostApply by remember { mutableStateOf(false) }
    // Booking whose dispute form / status (full-screen) is open: (bookingId, title), or null.
    var disputeBooking by remember { mutableStateOf<Pair<String, String?>?>(null) }
    // Which bookings can be disputed, and any dispute already on them — one call,
    // so the eligibility rule stays server-side (disputes-core).
    var disputeEligible by remember { mutableStateOf<Set<String>>(emptySet()) }
    var disputeExisting by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    // Host whose public profile (full-screen) is open: (hostId, fallbackHostName), or null.
    // Opened by tapping the "Hosted by …" row on a listing detail.
    var hostProfile by remember { mutableStateOf<Pair<String, String?>?>(null) }
    // True while the in-app notifications feed (full-screen) is open.
    var showNotifications by remember { mutableStateOf(false) }
    // True while the host's "Guest questions" (comments across their listings) is open.
    var showGuestQuestions by remember { mutableStateOf(false) }
    // Listing id whose detail should scroll to "Questions & comments" once it opens (set by a
    // comment / reply notification, push or Guest questions row), or null.
    var focusCommentsFor by remember { mutableStateOf<String?>(null) }
    // When true, the Profile/Reservations tab shows the full AuthScreen instead of the CTA.
    var showAuth by remember { mutableStateOf(false) }
    // True while the standalone "Forgot password" route (email → code + new password) is open.
    var showForgot by remember { mutableStateOf(false) }

    // ---- App guide (onboarding walkthrough; mobile/APP-GUIDE-SPEC.md) ---------------------------
    // Held up here, above every early return, so a full-screen route opening mid-tour (a deep
    // link) pauses the tour instead of resetting it. The steps are re-derived from the account on
    // every recomposition — both tours have a fixed length, so a sign-in only swaps a variant.
    var guideTour by remember { mutableStateOf<GuideRules.Tour?>(null) }
    var guideIndex by remember { mutableIntStateOf(0) }
    var showGuideChooser by remember { mutableStateOf(false) }
    val guideTargets = remember { GuideTargets() }
    val hostApplicationPending = !authState.isHost && authState.hostStatus == HOST_STATUS_PENDING
    val guideSteps = guideTour?.let {
        GuideRules.steps(it, authState.isAuthenticated, authState.isHost, hostApplicationPending)
    }.orEmpty()
    val guideStep = guideSteps.getOrNull(guideIndex)
    val guideContext = LocalContext.current
    val startGuide: (GuideRules.Tour) -> Unit = { tour ->
        showGuideChooser = false
        guideIndex = 0
        guideTour = tour
    }
    // Ends the tour however it ends (Done, Skip, X, Back). The main tour is then "seen" on this
    // device and returns to Explore; the host tour has no flag and stays where it is.
    val endGuide: () -> Unit = {
        if (guideTour == GuideRules.Tour.MAIN) {
            AppGuidePrefs.markSeen(guideContext)
            selectedTab = 0
        }
        guideTour = null
        guideIndex = 0
    }
    val nextGuideStep: () -> Unit = {
        if (guideIndex >= guideSteps.lastIndex) endGuide() else guideIndex += 1
    }
    // Each step's anchor is published (so Explore / Profile can scroll it into view) and the tab
    // it lives on is brought forward.
    LaunchedEffect(guideTour, guideStep) {
        guideTargets.active = guideStep?.anchor
        val key = when (guideStep?.screen) {
            GuideRules.Screen.EXPLORE -> "Explore"
            GuideRules.Screen.PROFILE -> "Profile"
            null -> null
        }
        if (key != null) selectedTab = GUEST_TABS.indexOfFirst { it.key == key }.coerceAtLeast(0)
    }

    val activity = LocalContext.current as? MainActivity
    // Resolved here (composable scope) so it can be passed into the non-composable Google callback.
    val googleNotConfiguredMessage = stringResource(R.string.auth_google_not_configured)

    // Legacy Google Sign-In via play-services-auth. Launched via ActivityResultContracts so the
    // full-screen account-picker Activity result comes back here without a coroutine.
    val googleSignInLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val (idToken, error) = GoogleSignIn.idTokenFromResult(activity, result.data)
        when {
            idToken != null -> authViewModel.googleSignIn(idToken)
            error != null -> {
                // Sign-out so the picker always appears fresh on the next tap, then surface
                // a message that names the actual cause (DEVELOPER_ERROR carries this build's
                // signing SHA-1, the value that has to be registered in the Cloud console).
                activity?.let { GoogleSignIn.signOut(it) }
                authViewModel.showAuthMessage(error)
            }
            else -> {
                // User backed out of the picker — no banner, they know what they did.
                activity?.let { GoogleSignIn.signOut(it) }
            }
        }
    }

    // POST_NOTIFICATIONS runtime permission (Android 13+). We only need the launcher's side effect
    // (the system dialog); the granted/denied result is ignored — FCM still registers either way,
    // notifications simply won't display if denied.
    val context = LocalContext.current
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* result intentionally ignored */ }

    // Multi-currency display (Section 9): load the persisted currency choice + refresh FX rates once.
    // Safe to call on every recomposition — CurrencyManager.init is idempotent.
    LaunchedEffect(Unit) { CurrencyManager.init(context) }

    // Which reservations can be disputed, and which already carry one. Re-read
    // when a dispute screen closes, so filing one immediately updates the button.
    LaunchedEffect(authState.isAuthenticated, disputeBooking) {
        val t = authViewModel.currentToken()
        if (t.isNullOrEmpty()) {
            disputeEligible = emptySet(); disputeExisting = emptyMap()
            return@LaunchedEffect
        }
        runCatching { DisputeService.eligibility(t) }.getOrNull()?.let { (eligible, existing) ->
            disputeEligible = eligible
            disputeExisting = existing
        }
    }

    // Wishlist save/heart confirmation: a one-shot Toast ("Added to wishlist" / "Removed from
    // wishlist") on every successful toggle, from whichever screen the heart was tapped.
    val wishlistAddedMsg = stringResource(R.string.wishlist_added)
    val wishlistRemovedMsg = stringResource(R.string.wishlist_removed)
    LaunchedEffect(Unit) {
        wishlistViewModel.toast.collect { event ->
            val msg = if (event == WishlistToast.ADDED) wishlistAddedMsg else wishlistRemovedMsg
            android.widget.Toast.makeText(context, msg, android.widget.Toast.LENGTH_SHORT).show()
        }
    }

    // ---- Biometric (fingerprint / face) sign-in ------------------------------------------------
    // Pending "Enable biometric sign-in" offer, published by the ViewModel right after a successful
    // email/password login. Non-null → show the enable dialog (rendered near the end of MainApp).
    val biometricOffer by authViewModel.biometricEnrollOffer.collectAsState()
    // Prompt strings resolved in composable scope so they can be passed into the non-composable
    // BiometricPrompt callback below.
    val bioTitle = stringResource(R.string.biometric_prompt_title)
    val bioSubtitle = stringResource(R.string.biometric_prompt_subtitle)
    val bioNegative = stringResource(R.string.biometric_use_password)
    // Whether to show the "Sign in with fingerprint/face" button: device can run a prompt AND a
    // session was previously stored. Re-read whenever the auth screen opens or the session changes
    // (enabling biometrics, or logout clearing it), keyed on those triggers.
    val canBiometricLogin = remember(showAuth, authState.isAuthenticated, biometricOffer) {
        BiometricAuthManager.canOfferBiometricLogin(context)
    }
    // Launches the system biometric prompt; on success restores the stored session (marks the user
    // authenticated). Cancel/negative falls back to the password form (no-op); a hard error surfaces
    // in the auth UI. Needs the FragmentActivity host (MainActivity is an AppCompatActivity).
    val launchBiometricLogin: () -> Unit = launch@{
        val host = activity ?: return@launch
        BiometricAuthManager.prompt(
            activity = host,
            title = bioTitle,
            subtitle = bioSubtitle,
            negativeButton = bioNegative,
            onSuccess = { authViewModel.loginWithBiometricSession() },
            onError = { msg -> authViewModel.showAuthMessage(msg) },
            onCancel = { /* fall back to the password form */ }
        )
    }

    // Exchange any Google id_token captured from the OAuth redirect for a session.
    val tokenFlow = remember(activity) {
        activity?.googleIdToken ?: MutableStateFlow<String?>(null)
    }
    val googleIdToken by tokenFlow.collectAsState()
    LaunchedEffect(googleIdToken) {
        val token = googleIdToken
        if (token != null) {
            authViewModel.googleSignIn(token)
            activity?.clearGoogleIdToken()
        }
    }

    // ---- Deep links (shared web App Links + quickin:// scheme) ----------------------------
    // An incoming VIEW intent parsed by MainActivity arrives here. We resolve the entity by id
    // and open its detail in the GUEST experience: listings → Explore. Reservations open the
    // QR-card detail (auth-gated by the detail screen itself). Links to the removed Services
    // feature (/services/<id>, /subscriptions) never get here: DeepLink.parse and
    // NotificationLinkRules both return null for them, so the app simply opens on home.
    val deepLinkFlow = remember(activity) {
        activity?.pendingDeepLink ?: MutableStateFlow<DeepLink?>(null)
    }
    val pendingDeepLink by deepLinkFlow.collectAsState()
    LaunchedEffect(pendingDeepLink) {
        when (val link = pendingDeepLink) {
            is DeepLink.Listing -> {
                if (link.focusComments) focusCommentsFor = link.id
                listingsViewModel.openListingById(link.id)
            }
            is DeepLink.Reservation -> {
                // Open the reservation's QR-card detail under the guest Trips tab. The detail
                // screen fetches it and shows a sign-in prompt when signed out.
                selectedTab = GUEST_TABS.indexOfFirst { it.key == "Trips" }.coerceAtLeast(0)
                selectedListing = null
                selectedReservationId = link.id
            }
            is DeepLink.Tab -> {
                // App shortcut / Assistant / notification: jump to a guest tab (everyone shares
                // the guest set), or open the host dashboard above it.
                selectedListing = null
                selectedReservationId = null
                // Leave the notifications feed, else it would keep covering the tab.
                showNotifications = false
                val targetKey = when (link.key) {
                    "reservations", "trips" -> "Trips"
                    // Host dashboard: the same door as Profile → Hosting. A non-host (or a
                    // signed-out user) has no dashboard and lands on Profile instead.
                    NotificationLinkRules.TAB_HOST -> {
                        if (authState.isAuthenticated && isHost) showHost = true
                        "Profile"
                    }
                    "profile" -> "Profile"
                    else -> GUEST_TABS.first().key // explore → Explore
                }
                selectedTab = GUEST_TABS.indexOfFirst { it.key == targetKey }.coerceAtLeast(0)
            }
            null -> {}
        }
        if (pendingDeepLink != null) activity?.clearPendingDeepLink()
    }

    // A deep-linked listing finished loading — open its detail (guests land on Explore underneath).
    val deepLinkListing by listingsViewModel.deepLinkListing.collectAsState()
    LaunchedEffect(deepLinkListing) {
        deepLinkListing?.let { listing ->
            selectedTab = 0 // Explore
            bookingsViewModel.resetReserve()
            reviewsViewModel.clearListingReviews()
            selectedReservationId = null
            selectedListing = listing
            listingsViewModel.clearDeepLinkListing()
        }
    }

    // After a successful sign-in, drop the auth screen and return to the profile.
    LaunchedEffect(authState.isAuthenticated) {
        if (authState.isAuthenticated) showAuth = false
    }

    // A freshly-created booking stays 'pending' — it does NOT auto-open payment. The guest only
    // pays AFTER the host approves (status 'confirmed'), via "Pay now" on the reservation detail.
    // Reserve simply shows the listing's own "Request sent" confirmation (driven by reserveState).

    // Reflect a profile edit in the cached auth user the instant a save succeeds, so the Profile
    // tab header (which reads AuthViewModel's cached name) updates immediately — no re-login needed.
    LaunchedEffect(profileSettingsState.saved) {
        if (profileSettingsState.saved) {
            authViewModel.applyProfileName(profileSettingsState.profile.fullName)
        }
    }

    // Re-load the editable profile whenever the signed-in account changes (id flips on an
    // account switch, or on first sign-in). Combined with the per-user clears below, this
    // guarantees a freshly-signed-in account never sees the previous account's name/age/id/phone.
    LaunchedEffect(authState.userId) {
        if (authState.isAuthenticated && authState.userId != null) {
            profileSettingsViewModel.reloadForAccount()
        }
    }

    // Everyone shares the guest tab set, so the tab set never changes on role. We still close the
    // host "Add a listing" route when an account stops being a host (e.g. on logout / account switch).
    LaunchedEffect(isHost) {
        if (!isHost) {
            showAddListing = false
            // Same for the listing editor — only a host can have one open.
            hostViewModel.resetEdit()
            // And the add-listing wizard's state: it is activity-scoped, so without this the next
            // account to sign in opens "Add a listing" onto the previous host's error.
            hostViewModel.resetCreate()
            editingListing = null
        }
    }

    // Keep the Reservations tab in sync with auth: load on sign-in, clear on sign-out.
    LaunchedEffect(authState.isAuthenticated) {
        if (authState.isAuthenticated) {
            // FIRST: re-read the authoritative account state (`GET /api/auth/me`). The cached
            // SharedPreferences copy only paints the first frame — is_host / host_status come from
            // the server on every launch (and after a biometric restore), so the host surfaces can
            // never survive on a stale local flag. A dead session (401) signs out from here.
            authViewModel.refreshSession()
            bookingsViewModel.loadReservations()
            // Prime the bell's unread badge as soon as we have a session.
            notificationsViewModel.load()
            // Saved hearts + reviewable stays so the explore/trip screens reflect them.
            wishlistViewModel.load()
            reviewsViewModel.loadReviewable()
            // Register this device's push token with the backend (best-effort; no-op without FCM).
            notificationsViewModel.registerDeviceToken()
            // Ask for notification permission on Android 13+ (auto-granted below) so pushes can show.
            // Only prompt when not already granted; the result is handled by the launcher above.
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
                PackageManager.PERMISSION_GRANTED
            ) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        } else {
            bookingsViewModel.clearReservations()
            bookingsViewModel.clearReferrals()
            notificationsViewModel.clear()
            wishlistViewModel.clear()
            reviewsViewModel.clear()
            commentsViewModel.clear()
            showGuestQuestions = false
            focusCommentsFor = null
            // Drop the cached editable profile too, so the next account can't see the prior one's
            // name / age / ID / phone on the edit screen.
            profileSettingsViewModel.clear()
            // Drop the cached verification status so the next account starts from its own state.
            trustViewModel.clearVerification()
            // Same for the payout method — it is one account's bank details, never a shared cache.
            payoutViewModel.clear()
            // Drop cached earnings/receipts so the next account never sees the prior one's money.
            moneyViewModel.clear()
            // Leave any host / reservation-detail / notifications screen on sign-out.
            showHost = false
            showReceipts = false
            showEarnings = false
            showAnalytics = false
            showProfileSettings = false
            // Leave the host application form too, and drop whatever was typed into it.
            showHostApply = false
            authViewModel.resetHostApply()
            // Same for the add-listing wizard — one account's failed attempt, never a shared cache.
            hostViewModel.resetCreate()
            showNotifications = false
            showForgot = false
            selectedReservationId = null
            // Close the host profile too (a public screen, but drop its cached state on logout).
            hostProfile = null
            trustViewModel.clearHostProfile()
            // Drop any in-flight mock payment too.
            pendingPayment = null
            bookingsViewModel.resetPayment()
            // Half-written add-listing forms and staged ID photos are one account's
            // work. They survive a tab switch on purpose — they must not survive a sign-out.
            formDrafts.clearAll()
        }
    }

    // Refresh data when the active tab changes, keyed by the tab's key. Everyone shares the guest
    // tab set now — host features live behind the Profile tab, not their own tabs.
    LaunchedEffect(currentTabKey, authState.isAuthenticated) {
        when (currentTabKey) {
            // Explore (guest) — refresh listings feed + unread badge on every tab revisit.
            "Explore" -> {
                listingsViewModel.load()
                if (authState.isAuthenticated) notificationsViewModel.load()
            }
            // Guest "Wishlist" = the user's saved stays.
            "wishlist" -> if (authState.isAuthenticated) wishlistViewModel.load()
            // Guest "Trips" = the user's own bookings.
            "Trips" -> if (authState.isAuthenticated) bookingsViewModel.loadReservations()
            // Profile tab renders the avatar + bio from the editable profile — always reload
            // to pick up any saves made in the settings screen, and reload verification status.
            "Profile" -> if (authState.isAuthenticated) {
                profileSettingsViewModel.load()
                trustViewModel.loadVerification()
                // Hosts only in practice — the server answers 403 for a guest and the
                // card hides itself, so this is safe to call unconditionally.
                payoutViewModel.load()
            }
        }
    }

    // The host's unanswered "Guest questions" count (badges the host shelf + Profile row). Loaded
    // on sign-in, on opening the dashboard, and on visiting Profile; hosts only.
    val onProfileTab = currentTabKey == "Profile"
    LaunchedEffect(authState.isAuthenticated, isHost, showHost, onProfileTab) {
        if (authState.isAuthenticated && isHost) commentsViewModel.loadHost()
    }

    // System BACK button. State-based navigation means the OS back press isn't tied to a
    // back stack, so we pop whichever full-screen overlay is on top — mirroring the render
    // precedence below — and otherwise fall back to returning to Explore from a secondary tab.
    val otpOpen = authState.pendingEmail != null && !authState.isAuthenticated
    val forgotOpen = showForgot && !authState.isAuthenticated
    val authOpen = showAuth && !authState.isAuthenticated
    val anyOverlay = pendingPayment != null || hostProfile != null ||
        calendarListing != null ||
        editingListing != null ||
        selectedListing != null ||
        showProfileSettings || showHostApply ||
        disputeBooking != null || selectedReservationId != null || showHost || showAddListing ||
        showGuestQuestions ||
        showNotifications || showAnalytics || showEarnings || showReceipts ||
        otpOpen || forgotOpen || authOpen
    BackHandler(enabled = anyOverlay || selectedTab != 0) {
        when {
            // The mock payment sheet sits on top of everything — Back closes it (unless paying).
            pendingPayment != null -> {
                if (!paymentState.isPaying) {
                    pendingPayment = null
                    bookingsViewModel.resetPayment()
                }
            }
            // The host profile sits above the listing detail — Back returns to that detail.
            hostProfile != null -> { trustViewModel.clearHostProfile(); hostProfile = null }
            // The listing editor sits above the detail / host dashboard it was opened from. (It
            // installs its own BackHandler while there are unsaved edits, which asks first.)
            editingListing != null -> { hostViewModel.resetEdit(); editingListing = null }
            // The pricing calendar sits above the listing detail (and above the host dashboard it
            // can also be opened from) — Back closes it and returns to whichever one is beneath,
            // refreshing the availability the host may have just changed.
            calendarListing != null -> {
                calendarListing?.let { availabilityViewModel.loadForListing(it.id) }
                calendarListing = null
            }
            selectedListing != null -> {
                bookingsViewModel.resetReserve()
                selectedListing = null
                previewingAsGuest = false
            }
            showProfileSettings -> showProfileSettings = false
            showHostApply -> {
                authViewModel.resetHostApply()
                showHostApply = false
            }
            disputeBooking != null -> disputeBooking = null
            selectedReservationId != null -> { bookingsViewModel.clearReservationDetail(); selectedReservationId = null }
            showAddListing -> { hostViewModel.resetCreate(); showAddListing = false }
            // Earnings / Analytics / Receipts are full-screen and render BEFORE the
            // host dashboard, so they must close before it — otherwise Back dismisses the
            // dashboard underneath and the screen on top appears to ignore the gesture. All three
            // are reachable from the dashboard's quick-action shelf as well as from Profile, and
            // closing one returns to whichever of those opened it.
            showEarnings -> showEarnings = false
            showAnalytics -> showAnalytics = false
            showReceipts -> showReceipts = false
            // Guest questions sits above the host dashboard (it is one of its quick actions).
            showGuestQuestions -> showGuestQuestions = false
            // Closing the dashboard retires a finished publish's success card (the wizard tab
            // shares this state), but keeps a failed attempt's error with the draft it describes.
            showHost -> { hostViewModel.clearCreated(); showHost = false }
            showNotifications -> showNotifications = false
            otpOpen -> authViewModel.cancelVerification()
            forgotOpen -> { authViewModel.cancelForgotPassword(); showForgot = false }
            authOpen -> { authViewModel.clearError(); showAuth = false }
            selectedTab != 0 -> selectedTab = 0
        }
    }

    // While a tour is up, Back closes it (same as X) — unless a full-screen route opened over it,
    // which the handler above pops first. Registered later, so it takes precedence.
    BackHandler(enabled = guideTour != null && !anyOverlay) { endGuide() }

    // "Become a host" / "Apply again" on the Profile card, and the host tour's "Apply now".
    val openHostApplication: () -> Unit = {
        authViewModel.resetHostApply()
        // Re-read the identity we hold, so the form opens with the number on an approved ID
        // rather than an empty field the applicant retypes — and asks for the ID photos only
        // when we hold none.
        trustViewModel.loadVerification()
        showHostApply = true
    }

    // SIGNUP IDENTITY. A booking refused for `identity_incomplete` means the server holds this
    // account to a phone + ID our cache thought it had: flip to the blocking screen below.
    // A booking refused for a missing profile field: the cached account is stale — re-read it so
    // the blocking "Complete your profile" screen takes over.
    LaunchedEffect(reserveState.profileIncomplete) {
        if (reserveState.profileIncomplete) authViewModel.markProfileIncomplete()
    }
    LaunchedEffect(reserveState.identityBlock) {
        if (reserveState.identityBlock == IdentityBlock.Incomplete) {
            bookingsViewModel.resetReserve()
            authViewModel.markIdentityIncomplete()
        }
    }
    // A re-uploaded ID is pending again, which lifts the booking block — re-read /me so the
    // rejected-ID notice goes away now rather than on the next launch.
    LaunchedEffect(verificationState.status) {
        if (authState.isAuthenticated && authState.identity.rejected &&
            verificationState.status == AccountIdentity.STATUS_PENDING
        ) authViewModel.refreshSession()
    }
    // Opens the existing ID re-upload flow (the Profile tab's verification card,
    // `POST /api/local/verification`) from anywhere.
    val openIdReupload: () -> Unit = {
        bookingsViewModel.resetReserve()
        selectedListing = null
        previewingAsGuest = false
        selectedTab = tabs.indexOfFirst { it.key == "Profile" }.coerceAtLeast(0)
        trustViewModel.loadVerification()
        authViewModel.refreshSession()
    }
    // A booking refused for `identity_rejected`: the server's message carries the reviewer's
    // reason; the action is the re-upload flow.
    if (reserveState.identityBlock == IdentityBlock.Rejected) {
        AlertDialog(
            onDismissRequest = { bookingsViewModel.resetReserve() },
            title = { Text(stringResource(R.string.identity_booking_blocked_title)) },
            text = { Text(reserveState.error.orEmpty()) },
            confirmButton = {
                TextButton(onClick = openIdReupload) {
                    Text(stringResource(R.string.identity_reupload))
                }
            },
            dismissButton = {
                TextButton(onClick = { bookingsViewModel.resetReserve() }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }

    // A booking refused for `account_pending`: an admin has not accepted this new account yet.
    // Nothing for the guest to do but wait, so the dialog only explains it.
    if (reserveState.identityBlock == IdentityBlock.Pending) {
        AlertDialog(
            onDismissRequest = { bookingsViewModel.resetReserve() },
            title = { Text(stringResource(R.string.identity_booking_blocked_title)) },
            text = { Text(stringResource(R.string.identity_booking_pending_body)) },
            confirmButton = {
                TextButton(onClick = { bookingsViewModel.resetReserve() }) {
                    Text(stringResource(android.R.string.ok))
                }
            }
        )
    }

    // "Complete your account" — BLOCKING. A new account that still owes its phone + ID (a first
    // Google sign-in arrives without them) sees nothing else until it posts them; Back leaves the
    // app rather than slipping past, and signing out stays possible. Re-checked on every launch by
    // refreshSession() (`GET /api/auth/me`).
    if (authState.isAuthenticated && authState.identity.needsCompletion) {
        CompleteAccountScreen(
            state = completeIdentityState,
            onSubmit = { phone, docType, idNumber, front, back ->
                authViewModel.submitCompleteIdentity(phone, docType, idNumber, front, back)
            },
            onFieldEdited = authViewModel::clearCompleteIdentityFieldError,
            onSignOut = authViewModel::logout,
            onExitApp = { activity?.moveTaskToBack(true) }
        )
        return
    }

    // "Complete your profile" — BLOCKING for ANY account missing mandatory information (name, phone,
    // ID, host payout). "My trips" / "My reservations" lifts it while the user stays on their
    // bookings (work already in flight keeps running); leaving them brings it straight back.
    var profileGateEscaped by remember { mutableStateOf(false) }
    val onEscapeDestination = currentTabKey == "Trips" || showHost || selectedReservationId != null ||
        pendingPayment != null
    LaunchedEffect(onEscapeDestination) { if (!onEscapeDestination) profileGateEscaped = false }
    if (authState.isAuthenticated && authState.profile.needsCompletion && !profileGateEscaped) {
        CompleteProfileScreen(
            profile = authState.profile,
            isHost = isHost,
            initialName = authState.userName.orEmpty(),
            state = completeProfileState,
            onSubmit = authViewModel::submitCompleteProfile,
            onFieldEdited = authViewModel::clearCompleteProfileFieldError,
            onOpenBookings = {
                profileGateEscaped = true
                if (isHost) showHost = true
                else selectedTab = GUEST_TABS.indexOfFirst { it.key == "Trips" }.coerceAtLeast(0)
            },
            onSignOut = authViewModel::logout,
            onExitApp = { activity?.moveTaskToBack(true) }
        )
        return
    }

    // MOCK payment sheet — floats (its own scrim window) over whatever screen is active. Opened
    // after a guest creates a booking (and from an unpaid reservation's "Pay now"). On pay success
    // it shows a paid confirmation; "Done" then continues to the reservation's QR-card detail.
    val payTarget = pendingPayment
    if (payTarget != null) {
        PaymentSheet(
            total = payTarget.second,
            nights = payTarget.third,
            bookingId = payTarget.first,
            token = authViewModel.currentToken(),
            state = paymentState,
            onValidatePromo = { code, subtotal -> bookingsViewModel.validatePromo(code, subtotal) },
            onClearPromo = bookingsViewModel::clearPromo,
            onPaid = {
                // Instapay transfer screenshot submitted — close the sheet, refresh, and open the
                // reservation. The Trips list + detail re-read the "under review" state (and, once
                // the host approves, "paid").
                val bookingId = payTarget.first
                pendingPayment = null
                bookingsViewModel.resetPayment()
                bookingsViewModel.resetReserve()
                bookingsViewModel.loadReservations()
                selectedListing = null
                // Land on the guest Trips tab (when applicable) under the reservation detail.
                selectedTab = GUEST_TABS.indexOfFirst { it.key == "Trips" }.coerceAtLeast(0)
                selectedReservationId = bookingId
            },
            onDismiss = {
                // Dismissed before paying — drop the sheet; the booking still exists (unpaid) and
                // can be paid later from its reservation via "Pay now".
                pendingPayment = null
                bookingsViewModel.resetPayment()
            }
        )
    }

    // "Review submitted" confirmation — shown over whatever screen is active once a review POST
    // succeeds (the leave-a-review dialog closes as the stay leaves the reviewable set).
    if (reviewSubmitState.submittedBookingId != null) {
        // Refresh the explore feed so the freshly-reviewed stay shows its updated rating/count.
        LaunchedEffect(reviewSubmitState.submittedBookingId) { listingsViewModel.load() }
        com.quickin.app.ui.ReviewSubmittedDialog(onDismiss = reviewsViewModel::acknowledgeSubmit)
    }

    // "Enable biometric sign-in?" — offered right after a successful email/password login on a
    // device with an enrolled fingerprint/face. Enabling stores the session in EncryptedSharedPrefs
    // so the next visit can restore it behind a biometric check; "Not now" just dismisses the offer.
    if (biometricOffer != null) {
        AlertDialog(
            onDismissRequest = authViewModel::declineBiometricOffer,
            title = { Text(stringResource(R.string.biometric_enable_title), fontWeight = FontWeight.Bold) },
            text = { Text(stringResource(R.string.biometric_enable_message)) },
            confirmButton = {
                TextButton(onClick = authViewModel::enableBiometric) {
                    Text(stringResource(R.string.biometric_enable_confirm), color = Burgundy, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = authViewModel::declineBiometricOffer) {
                    Text(stringResource(R.string.biometric_enable_dismiss), color = Muted)
                }
            },
            containerColor = Cream
        )
    }

    // Host PUBLIC PROFILE (reviews + their other listings). Full-screen; opened from a listing
    // detail's "Hosted by …" row. Sits above the listing detail so Back returns to it. Tapping one
    // of the host's listings opens that listing's own detail (replacing this profile). Never shows
    // the host's phone/email — the backing profile carries none.
    val openHost = hostProfile
    if (openHost != null) {
        HostProfileScreen(
            state = hostProfileState,
            hostName = openHost.second,
            onBack = {
                trustViewModel.clearHostProfile()
                hostProfile = null
            },
            onOpenListing = { other ->
                // Open the tapped listing's detail; close the host profile (Back from the detail
                // returns to the listing we came from, not back into the profile).
                trustViewModel.clearHostProfile()
                hostProfile = null
                bookingsViewModel.resetReserve()
                reviewsViewModel.clearListingReviews()
                availabilityViewModel.clearHost()
                selectedListing = other
            }
        )
        return
    }

    // HOST LISTING EDITOR — every field plus photo management, in one save that sends the listing
    // back to the admin queue. Full-screen; opened from a host listing card or from the listing
    // detail's host controls. Rendered above the listing detail so Back returns to whichever
    // screen opened it.
    val editing = editingListing
    if (editing != null && authState.isAuthenticated) {
        /** Leaves the editor; a save that went through refreshes the detail behind it. */
        fun closeEditor() {
            editListingState.saved?.let { saved ->
                // Not while previewing: `saved` is the HOST projection (raw prices), and dropping
                // it into a guest preview would quote the host their own pre-commission price —
                // the very thing the preview exists to show correctly.
                if (!previewingAsGuest && selectedListing?.id == saved.id) selectedListing = saved
            }
            hostViewModel.resetEdit()
            editingListing = null
        }
        EditListingScreen(
            listing = editing,
            state = editListingState,
            onBack = { closeEditor() },
            onSave = { title, description, location, country, region, resort, price, maxGuests, bedrooms, beds, bathrooms, propertyType, amenities, lat, lng, cancellationPolicy, weeklyDiscount, monthlyDiscount, weekendPrice, weekendDays, monthlyPrices, monthlyWeekendPrices, images, ownershipDoc, checkInTime, checkOutTime ->
                hostViewModel.updateListing(
                    editing.id, title, description, location, country, region, resort, price,
                    maxGuests, bedrooms, beds, bathrooms, propertyType, amenities, lat, lng,
                    cancellationPolicy, weeklyDiscount, monthlyDiscount, weekendPrice, weekendDays,
                    monthlyPrices, monthlyWeekendPrices, images, ownershipDoc,
                    checkInTime = checkInTime, checkOutTime = checkOutTime
                )
            },
            // The same AI description writer the add-listing wizard uses.
            aiWriter = aiWriterState,
            onGenerateDescription = { title, location, region, propertyType, bedrooms, maxGuests, amenities, notes ->
                hostViewModel.generateDescription(title, location, region, propertyType, bedrooms, maxGuests, amenities, notes)
            },
            onConsumeGeneratedDescription = hostViewModel::consumeGeneratedDescription,
            onClearAiWriter = hostViewModel::clearAiWriter,
            resortCatalog = resortCatalog,
            onLoadResorts = hostViewModel::loadResorts,
            commission = commission
        )
        return
    }

    // "See it as a guest" landed: the host's own listing, re-read from the GUEST projection, is
    // ready to show. Swap it in as the open detail and mark the screen a preview, then clear the
    // one-shot so re-opening the same card fetches again (its price or photos may have changed).
    LaunchedEffect(guestPreviewState.listing) {
        guestPreviewState.listing?.let { preview ->
            bookingsViewModel.resetReserve()
            reviewsViewModel.clearListingReviews()
            availabilityViewModel.clearHost()
            previewingAsGuest = true
            selectedListing = preview
            hostViewModel.clearGuestPreview()
        }
    }

    val current = selectedListing
    // Host pricing calendar. Full-screen and ABOVE the listing detail, so Back returns to the
    // listing the host opened it from rather than to the explore list.
    val calendarTarget = calendarListing
    if (calendarTarget != null && authState.isAuthenticated) {
        HostCalendarScreen(
            listing = calendarTarget,
            state = hostCalendarState,
            onBack = {
                calendarListing = null
                // The host may have blocked days or changed nightly rates; refresh the greyed-out
                // days underneath so the guest picker isn't offering a night that just closed.
                availabilityViewModel.loadForListing(calendarTarget.id)
            },
            onOpen = hostCalendarViewModel::open,
            onLoadMonth = hostCalendarViewModel::loadMonth,
            onToggleDay = hostCalendarViewModel::toggle,
            onSweep = hostCalendarViewModel::sweep,
            onToggleMonth = hostCalendarViewModel::toggleMonth,
            onClearSelection = hostCalendarViewModel::clearSelection,
            onSave = { price, blocked -> hostCalendarViewModel.save(price, blocked) },
            onGuestPreview = hostCalendarViewModel::guestPreview,
            isEditable = hostCalendarViewModel::isEditable
        )
        return
    }

    // The detail view is full-screen (no bottom bar); everything else is in the Scaffold.
    if (current != null) {
        // Load this listing's reviews (public) + the host's other stays ("More from this host")
        // + its live availability (booked + blocked days) + the host's trust badges whenever a
        // different listing is opened. The report state is reset so a prior report doesn't linger.
        LaunchedEffect(current.id) {
            reviewsViewModel.loadListingReviews(current.id)
            listingsViewModel.loadHostListings(current.hostId)
            availabilityViewModel.loadForListing(current.id)
            trustViewModel.loadHostBadges(current.hostId)
            trustViewModel.resetReport()
        }
        // Comments carry per-caller flags (mine / is_host / can_comment), so reload on sign-in too.
        LaunchedEffect(current.id, authState.isAuthenticated) {
            commentsViewModel.loadListing(current.id)
        }
        // True when the signed-in user is this listing's host — unlocks the availability manager.
        // Deliberately false while previewing: the host is standing in for a guest, and the point
        // of the preview is the guest's side of the screen.
        val isOwnHost = !previewingAsGuest && authState.isAuthenticated &&
            !authState.userId.isNullOrBlank() && authState.userId == current.hostId
        ListingDetailScreen(
            listing = current,
            previewAsGuest = previewingAsGuest,
            onBack = {
                bookingsViewModel.resetReserve()
                reviewsViewModel.clearListingReviews()
                listingsViewModel.clearHostListings()
                availabilityViewModel.clearGuest()
                availabilityViewModel.clearHost()
                trustViewModel.clearHostBadges()
                trustViewModel.resetReport()
                commentsViewModel.clearListing()
                focusCommentsFor = null
                selectedListing = null
                previewingAsGuest = false
            },
            // An identity refusal is answered by its own dialog / screen, not the inline error.
            reserveState = if (reserveState.identityBlock != null) reserveState.copy(error = null) else reserveState,
            reserveNotice = if (authState.isAuthenticated && authState.identity.rejected) {
                { IdentityRejectedNotice(note = authState.identity.note, onReupload = openIdReupload) }
            } else null,
            onReserve = { checkIn, checkOut, adults, children, infants, pets ->
                bookingsViewModel.createBooking(current.id, checkIn, checkOut, adults, children, infants, pets)
            },
            onSignIn = {
                authViewModel.clearError()
                bookingsViewModel.resetReserve()
                selectedListing = null
                previewingAsGuest = false
                showAuth = true
            },
            onResetReserve = bookingsViewModel::resetReserve,
            // "View my bookings" on the Request sent card: leave the listing for the Trips tab.
            onOpenBookings = {
                bookingsViewModel.resetReserve()
                reviewsViewModel.clearListingReviews()
                listingsViewModel.clearHostListings()
                availabilityViewModel.clearGuest()
                availabilityViewModel.clearHost()
                trustViewModel.clearHostBadges()
                trustViewModel.resetReport()
                commentsViewModel.clearListing()
                focusCommentsFor = null
                selectedListing = null
                previewingAsGuest = false
                selectedTab = GUEST_TABS.indexOfFirst { it.key == "Trips" }.coerceAtLeast(0)
            },
            isSaved = wishlistState.listingIds.contains(current.id),
            onToggleSaved = {
                if (authState.isAuthenticated) {
                    wishlistViewModel.toggleListing(current)
                } else {
                    authViewModel.clearError()
                    bookingsViewModel.resetReserve()
                    reviewsViewModel.clearListingReviews()
                    selectedListing = null
                    previewingAsGuest = false
                    showAuth = true
                }
            },
            reviewsState = listingReviewsState,
            hostListings = moreFromHostState.listings,
            onOpenListing = { other ->
                // Open another of the host's stays in its own detail: reset the prior screen's
                // transient state, then swap the selection (the LaunchedEffect reloads for [other]).
                bookingsViewModel.resetReserve()
                reviewsViewModel.clearListingReviews()
                availabilityViewModel.clearHost()
                selectedListing = other
            },
            // Tapping "Hosted by …" opens the host's public profile (reviews + their other stays).
            onOpenHostProfile = {
                val hostId = current.hostId
                if (!hostId.isNullOrBlank()) {
                    trustViewModel.loadHostProfile(hostId)
                    hostProfile = hostId to current.hostName
                }
            },
            // "Questions & comments" — public Q&A (host ⇄ guest messaging was removed).
            commentsState = if (listingCommentsState.listingId == current.id) listingCommentsState
                else com.quickin.app.ListingCommentsUiState(listingId = current.id, isLoading = true),
            isSignedIn = authState.isAuthenticated,
            onRetryComments = { commentsViewModel.loadListing(current.id) },
            onPostComment = commentsViewModel::post,
            onDeleteComment = commentsViewModel::deleteComment,
            onSaveCommentReply = commentsViewModel::saveReply,
            onDeleteCommentReply = commentsViewModel::deleteReply,
            onAcknowledgeCommentWarning = commentsViewModel::acknowledgeListingWarning,
            onDismissCommentError = commentsViewModel::dismissListingError,
            focusComments = focusCommentsFor == current.id,
            onCommentsFocused = { focusCommentsFor = null },
            // Live availability: greyed days in the guest picker come from the guest state (only
            // when it's this listing's spans); the host manager is gated on owning the listing.
            unavailableRanges = if (availabilityGuestState.listingId == current.id)
                availabilityGuestState.ranges else emptyList(),
            isOwnHost = isOwnHost,
            hostAvailabilityState = availabilityHostState,
            onLoadHostAvailability = { availabilityViewModel.loadHost(current.id) },
            onOpenCalendar = { calendarListing = current },
            onAddBlock = { start, end, note -> availabilityViewModel.addBlock(current.id, start, end, note) },
            onRemoveBlock = { blockId -> availabilityViewModel.removeBlock(current.id, blockId) },
            // Host-only: open the full editor over this detail (Back returns here).
            onEditListing = { editingListing = current },
            // Trust & Safety: the host's fetched badges + the report-this-listing flow.
            hostBadges = if (hostBadgesState.hostId == current.hostId) hostBadgesState.badges
                else com.quickin.app.TrustBadges(),
            reportState = reportState,
            onSubmitReport = { reason, details -> trustViewModel.submitReport(current.id, reason, details) },
            onResetReport = trustViewModel::resetReport
        )
        return
    }

    // "Receipts" (the guest's itemized paid receipts). Full-screen; opened from Profile.
    // Section 9 — money views (MOCK).
    if (showReceipts && authState.isAuthenticated) {
        ReceiptsScreen(
            state = receiptsState,
            onBack = { showReceipts = false },
            onLoad = moneyViewModel::loadReceipts
        )
        return
    }

    // "Earnings & payouts" (the host's money view). Full-screen; opened from Profile (host only).
    // Section 9 — money views (MOCK).
    if (showEarnings && authState.isAuthenticated) {
        HostEarningsScreen(
            state = hostEarningsState,
            onBack = { showEarnings = false },
            onLoad = moneyViewModel::loadEarnings,
            onOpenListing = hostViewModel::openGuestPreview,
            guestPreviewState = guestPreviewState
        )
        return
    }

    // "Analytics" (the host's performance dashboard). Full-screen; opened from Profile (host only).
    // Section 10 — bookings/revenue/rating/conversion + monthly trend + top listings.
    if (showAnalytics && authState.isAuthenticated) {
        HostAnalyticsScreen(
            state = hostAnalyticsState,
            onBack = { showAnalytics = false },
            onLoad = hostViewModel::loadAnalytics
        )
        return
    }

    // Profile settings (edit full name / age / phone / bio). Full-screen; opened from Profile.
    // The ID number is shown but not editable — changing it goes through onRequestIdChange.
    if (showProfileSettings && authState.isAuthenticated) {
        ProfileSettingsScreen(
            state = profileSettingsState,
            onBack = { showProfileSettings = false },
            onLoad = profileSettingsViewModel::load,
            onSave = { fullName, age, phone, bio, avatarUrl ->
                profileSettingsViewModel.save(fullName, age, phone, bio, avatarUrl)
            },
            onSavedAck = profileSettingsViewModel::acknowledgeSaved,
            onRequestIdChange = { value, docType, front, back, reason ->
                profileSettingsViewModel.requestIdChange(value, docType, front, back, reason)
            },
            onCancelIdChange = profileSettingsViewModel::cancelIdChange,
            onClearIdChangeError = profileSettingsViewModel::clearIdChangeError,
            onChangePassword = { current, next ->
                profileSettingsViewModel.changePassword(current, next)
            },
            onPasswordChangedAck = profileSettingsViewModel::acknowledgePasswordChanged
        )
        return
    }

    // "Apply to host" application form. Full-screen; opened from the Profile tab's host card, both
    // for a first application and for a re-application after a rejection. Submitting does NOT make
    // the user a host — the application goes to the admin queue as "pending"; once it's on file the
    // screen closes itself and the profile card switches to the read-only "under review" state.
    if (showHostApply && authState.isAuthenticated) {
        HostApplyScreen(
            state = hostApplyState,
            onBack = {
                authViewModel.resetHostApply()
                showHostApply = false
            },
            // Profile on file + missing fields + payout on file (GET /api/local/host/application),
            // so the form never re-asks what the account already holds.
            onLoad = authViewModel::loadHostApplication,
            onSubmit = { s ->
                authViewModel.submitHostApplication(
                    profileValues = s.profileValues,
                    address = s.address,
                    company = s.company,
                    hostType = s.hostType,
                    notes = s.notes,
                    termsAccepted = s.termsAccepted,
                    payout = s.payout,
                    docType = s.docType,
                    idFront = s.idFront,
                    idBack = s.idBack
                )
            },
            onSubmitted = {
                authViewModel.resetHostApply()
                showHostApply = false
            },
            accountName = authState.userName,
            hostType = authState.hostType,
            // One identity, verified once, serving guest and host alike: a verified applicant's
            // national ID is shown here rather than asked for again, and their ID photos are not
            // asked for at all. Everyone else uploads them as part of the application, because the
            // API refuses one it has no document to review.
            verificationStatus = verificationState.status,
            verifiedIdNumber = verificationState.idNumber
        )
        return
    }

    // Dispute form / status. Full-screen; opened from the reservation detail. Sits above it so
    // Back returns there.
    val dispute = disputeBooking
    if (dispute != null) {
        DisputeScreen(
            token = authViewModel.currentToken(),
            bookingId = dispute.first,
            stayTitle = dispute.second,
            onBack = { disputeBooking = null },
        )
        return
    }

    // Reservation DETAIL (QR card). Full-screen; opened from the Reservations list.
    val reservationId = selectedReservationId
    if (reservationId != null) {
        LaunchedEffect(reservationId) { bookingsViewModel.loadReservation(reservationId) }
        ReservationDetailScreen(
            state = detailState,
            onBack = {
                bookingsViewModel.clearReservationDetail()
                selectedReservationId = null
            },
            onRetry = { bookingsViewModel.loadReservation(reservationId) },
            onReportIssue = if (disputeEligible.contains(reservationId)) {
                { disputeBooking = reservationId to detailState.reservation?.title }
            } else null,
            reportIssueLabel = disputeExisting[reservationId]
                ?.let { "Your issue · " + DisputeService.statusLabelOf(it) }
                ?: "Report an issue",
            // Unpaid reservation → "Pay now" opens the Instapay transfer sheet. The amount to
            // transfer is the reservation's exact total.
            onPayNow = {
                val r = detailState.reservation
                // Defense in depth: the button is already gated on the payment stage, but re-ask
                // the shared rule here so the sheet can ONLY open for a reservation that is
                // genuinely payable — approved and awaiting payment, or rejected and being retried.
                // The old hand-rolled test (confirmed && !isPaid) also let it open while a
                // screenshot was still under review, which invites a second transfer for one stay.
                if (r != null && r.canPay) {
                    val nights = nightsBetween(r.checkIn, r.checkOut).coerceAtLeast(1)
                    bookingsViewModel.resetPayment()
                    // Carry the EXACT booking total (the amount to transfer via Instapay).
                    // A per-night figure would under-report it (integer division truncates).
                    pendingPayment = Triple(r.id, Math.round(r.totalPrice.toDouble()).toInt(), nights)
                }
            },
            canReview = reviewsViewModel.canReview(reservationId),
            reviewSubmitting = reviewSubmitState.submitting,
            reviewError = reviewSubmitState.error,
            onSubmitReview = { rating, comment, photos ->
                reviewsViewModel.submitReview(reservationId, rating, comment, photos)
            },
            // Who is looking, so the screen can ask whether this account hosts THIS reservation.
            // The account-level flag is only the fallback for a payload without a `host_id` —
            // passing it as the gate is what put the host's controls on a guest's own trip.
            viewerId = authState.userId,
            accountIsHost = isHost,
            notesSaving = detailState.savingNotes,
            notesError = detailState.notesError,
            onSaveHostNotes = { notes -> bookingsViewModel.setHostNotes(reservationId, notes) },
            // Guest cancellation: quote → confirm → POST, all via the detail state.
            onRequestCancel = { bookingsViewModel.loadCancellationQuote(reservationId) },
            onDismissCancel = bookingsViewModel::dismissCancelQuote,
            onConfirmCancel = { bookingsViewModel.cancelReservation(reservationId) },
            // Stay guide: the host authors it on an approved booking; the guest reads it. The
            // backend re-checks host ownership + confirmed status on every write.
            onAddGuideItem = { kind, title, body, url ->
                bookingsViewModel.addStayGuideItem(reservationId, kind, title, body, url)
            },
            onUpdateGuideItem = { itemId, title, body, url ->
                bookingsViewModel.updateStayGuideItem(reservationId, itemId, title, body, url)
            },
            onMoveGuideItem = { index, up ->
                bookingsViewModel.moveStayGuideItem(reservationId, index, up)
            },
            onDeleteGuideItem = { itemId ->
                bookingsViewModel.deleteStayGuideItem(reservationId, itemId)
            }
        )
        return
    }

    // "Add a listing" wizard. Full-screen; opened from the host Listings tab. Sits above the
    // tab content so Back returns to the Listings tab.
    if (showAddListing && authState.isAuthenticated) {
        AddListingScreen(
            state = createListingState,
            onBack = {
                hostViewModel.resetCreate()
                showAddListing = false
            },
            onCreateListing = { title, description, location, country, price, maxGuests, bedrooms, beds, bathrooms, propertyType, photos, amenities, lat, lng, region, resort, cancellationPolicy, ownershipDoc, weeklyDiscount, monthlyDiscount, weekendPrice, weekendDays, monthlyPrices, monthlyWeekendPrices, checkInTime, checkOutTime ->
                hostViewModel.createListing(
                    title, description, location, country, price,
                    maxGuests, bedrooms, beds, bathrooms, propertyType, photos, amenities, lat, lng, region, resort, cancellationPolicy, ownershipDoc,
                    weeklyDiscount, monthlyDiscount, weekendPrice, weekendDays, monthlyPrices, monthlyWeekendPrices,
                    checkInTime = checkInTime, checkOutTime = checkOutTime
                )
            },
            onResetCreate = hostViewModel::resetCreate,
            resortCatalog = resortCatalog,
            onLoadResorts = hostViewModel::loadResorts,
            // Section 10 — AI listing-description writer.
            aiWriter = aiWriterState,
            onGenerateDescription = { title, location, region, propertyType, bedrooms, maxGuests, amenities, notes ->
                hostViewModel.generateDescription(title, location, region, propertyType, bedrooms, maxGuests, amenities, notes)
            },
            onConsumeGeneratedDescription = hostViewModel::consumeGeneratedDescription,
            onClearAiWriter = hostViewModel::clearAiWriter,
            commission = commission,
            listingGate = listingGate
        )
        return
    }

    // Host "GUEST QUESTIONS" — comments across the host's listings (where Messages used to be).
    // Above the host dashboard (one of its quick actions) and below the listing detail, so a row's
    // "View listing" opens the detail on top and Back returns here.
    if (showGuestQuestions && authState.isAuthenticated) {
        HostCommentsScreen(
            state = hostCommentsState,
            onBack = { showGuestQuestions = false },
            onLoad = commentsViewModel::loadHost,
            onOpenListing = { id ->
                focusCommentsFor = id
                listingsViewModel.openListingById(id)
            },
            onSaveReply = { comment, body -> commentsViewModel.saveHostReply(comment, body) },
            onDeleteReply = { comment -> commentsViewModel.deleteHostReply(comment) },
            onAcknowledgeWarning = commentsViewModel::acknowledgeHostWarning,
            onDismissError = commentsViewModel::dismissHostError
        )
        return
    }

    // Host dashboard (Add listing + Reservation requests). Full-screen; host accounts only.
    if (showHost && authState.isAuthenticated) {
        HostScreen(
            bookingsState = hostBookingsState,
            createState = createListingState,
            reviewGuestsState = reviewGuestsState,
            listingsState = hostListingsState,
            onLoadListings = hostViewModel::loadHostListings,
            // "See it as a guest" — NOT `selectedListing = listing`. The card's copy came from
            // `GET /api/local/host/listings`, whose prices are the host's RAW amounts; a guest is
            // quoted those plus the platform commission. Re-read the guest projection instead
            // (see HostViewModel.openGuestPreview), and present it when it lands.
            onOpenListing = { listing -> hostViewModel.openGuestPreview(listing.id) },
            onOpenBookingListing = hostViewModel::openGuestPreview,
            guestPreviewState = guestPreviewState,
            onEditListing = { listing -> editingListing = listing },
            onOpenCalendar = { listing -> calendarListing = listing },
            ownershipState = ownershipDocState,
            onReuploadDoc = { id, doc -> hostViewModel.reuploadOwnershipDoc(id, doc) },
            visibilityState = listingVisibilityState,
            onSetPublished = { id, published -> hostViewModel.setListingPublished(id, published) },
            onBack = { hostViewModel.clearCreated(); showHost = false },
            onLoadBookings = hostViewModel::loadHostBookings,
            onConfirm = { id -> hostViewModel.act(id, "confirm") },
            onReject = { id -> hostViewModel.act(id, "reject") },
            onCancelBooking = { id -> hostViewModel.act(id, "cancel") },
            onLoadReviewableGuests = reviewsViewModel::loadReviewableGuests,
            onSubmitGuestReview = { bookingId, rating, comment ->
                reviewsViewModel.submitGuestReview(bookingId, rating, comment)
            },
            // The host dashboard's quick-action shelf. Same three destinations the
            // Profile -> Hosting rows open, loaded the same way — the host screen is
            // simply a second door, so neither entry point can drift from the other.
            onOpenEarnings = {
                moneyViewModel.loadEarnings()
                showEarnings = true
            },
            onOpenAnalytics = {
                hostViewModel.loadAnalytics()
                showAnalytics = true
            },
            // "Guest questions" — where Messages used to be, badged with the unanswered count.
            onOpenGuestQuestions = { showGuestQuestions = true },
            guestQuestionsUnanswered = hostCommentsState.unanswered,
            onCreateListing = { title, description, location, country, price, maxGuests, bedrooms, beds, bathrooms, propertyType, photos, amenities, lat, lng, region, resort, cancellationPolicy, ownershipDoc, weeklyDiscount, monthlyDiscount, weekendPrice, weekendDays, monthlyPrices, monthlyWeekendPrices, checkInTime, checkOutTime ->
                hostViewModel.createListing(
                    title, description, location, country, price,
                    maxGuests, bedrooms, beds, bathrooms, propertyType, photos, amenities, lat, lng, region, resort, cancellationPolicy, ownershipDoc,
                    weeklyDiscount, monthlyDiscount, weekendPrice, weekendDays, monthlyPrices, monthlyWeekendPrices,
                    checkInTime = checkInTime, checkOutTime = checkOutTime
                )
            },
            onResetCreate = hostViewModel::resetCreate,
            resortCatalog = resortCatalog,
            onLoadResorts = hostViewModel::loadResorts,
            // Section 10 — AI listing-description writer.
            aiWriter = aiWriterState,
            onGenerateDescription = { title, location, region, propertyType, bedrooms, maxGuests, amenities, notes ->
                hostViewModel.generateDescription(title, location, region, propertyType, bedrooms, maxGuests, amenities, notes)
            },
            onConsumeGeneratedDescription = hostViewModel::consumeGeneratedDescription,
            onClearAiWriter = hostViewModel::clearAiWriter,
            commission = commission,
            listingGate = listingGate
        )
        return
    }

    // In-app NOTIFICATIONS feed. Full-screen; opened from the Explore top-bar bell.
    // Sits below the deep overlays above (detail / host) so Back returns to Explore.
    if (showNotifications && authState.isAuthenticated) {
        NotificationsScreen(
            state = notificationsState,
            onBack = { showNotifications = false },
            onLoad = notificationsViewModel::load,
            onMarkRead = notificationsViewModel::markRead,
            onMarkAllRead = notificationsViewModel::markAllRead,
            // The row's link decides where it opens (listing / its comments, reservation,
            // Trips, host dashboard, Profile) — routed through the same
            // deep-link handler as a push tap. `/messages`, `/ops` and unknown links only
            // mark the row read.
            onOpen = { notif ->
                NotificationLinkRules.destination(notif.link)?.let { dest -> activity?.openDeepLink(dest) }
            }
        )
        return
    }

    // Email-OTP verification step (after sign-up or an unverified login). Takes priority
    // over the auth form whenever a verification is pending and we're not yet signed in.
    if (authState.pendingEmail != null && !authState.isAuthenticated) {
        // Ensure the form is the destination once verification finishes/cancels. This MUST be a
        // side-effect, not a bare composition-time write: writing `showAuth` during composition
        // re-asserted it on every recomposition, which could re-trap the user on the auth screen
        // after they pressed Back.
        LaunchedEffect(Unit) { showAuth = true }
        OtpScreen(
            state = authState,
            onVerify = authViewModel::verifyOtp,
            onResend = authViewModel::resendOtp,
            onBack = authViewModel::cancelVerification
        )
        return
    }

    // Standalone "Forgot password" route (email → emailed code + new password). Opened from the
    // sign-in form; sits above it so Back returns to sign-in. On success the ViewModel persists the
    // returned session and the auth-sync effect drops both this route and the auth form.
    if (showForgot && !authState.isAuthenticated) {
        ForgotPasswordScreen(
            state = forgotState,
            onSendCode = authViewModel::sendResetCode,
            onReset = authViewModel::resetPassword,
            onClearError = authViewModel::clearForgotError,
            onBack = {
                authViewModel.cancelForgotPassword()
                showForgot = false
            }
        )
        return
    }

    // Full-screen auth (reached from the Profile sign-in CTA). No bottom bar.
    if (showAuth && !authState.isAuthenticated) {
        AuthScreen(
            state = authState,
            // Unified account: one account per person, no "sign in/register as host". The backend
            // returns the account's is_host flag, and a user becomes a host in-app from their profile.
            onLogin = { email, password -> authViewModel.login(email, password) },
            onSignup = { name, email, password, phone, docType, idNumber, idFront, idBack ->
                authViewModel.signup(name, email, password, phone, docType, idNumber, idFront, idBack)
            },
            onClearSignupFieldError = authViewModel::clearSignupFieldError,
            onGoogleLaunch = { _, _ ->
                val ctx = activity ?: return@AuthScreen
                val intent = GoogleSignIn.signInIntent(ctx)
                if (intent != null) googleSignInLauncher.launch(intent)
                else authViewModel.showAuthMessage(googleNotConfiguredMessage)
            },
            onGoogleNotConfigured = {
                authViewModel.showAuthMessage(googleNotConfiguredMessage)
            },
            onForgotPassword = {
                // Leave the sign-in complaint behind with the screen that produced it: the reset
                // flow speaks through its own inline error, and a stale "wrong email or password"
                // would otherwise be waiting here again on the way back.
                authViewModel.clearError()
                authViewModel.cancelForgotPassword()
                showForgot = true
            },
            // Drop a failed sign-in's message when the user flips to "Create account" (and back).
            onClearError = authViewModel::clearError,
            canBiometricLogin = canBiometricLogin,
            onBiometricLogin = launchBiometricLogin,
            onBack = {
                authViewModel.clearError()
                showAuth = false
            }
        )
        return
    }

    // App guide auto-start: only here, in the tabbed shell (the splash, the signup completion
    // screen and every full-screen route return before this point), only on Explore, and only
    // while nothing else is up. A dialog, a bottom sheet (Filters, the date picker) or the system
    // notification primer each take window focus away from this window, so focus is the catch-all
    // for "a sheet is showing"; the app's own pop-ups are listed too. Anything appearing re-keys
    // the effect and cancels the pending start — the next calm moment on Explore tries again.
    val windowFocused = LocalWindowInfo.current.isWindowFocused
    val guideBlocked = !windowFocused || showGuideChooser || pendingPayment != null ||
        biometricOffer != null || reviewSubmitState.submittedBookingId != null ||
        reserveState.identityBlock != null
    LaunchedEffect(currentTabKey, guideBlocked, guideTour) {
        if (guideTour != null || currentTabKey != "Explore") return@LaunchedEffect
        if (!GuideRules.shouldAutoStart(AppGuidePrefs.seen(context), guideBlocked)) return@LaunchedEffect
        // Settle first: the notification primer is requested right after sign-in lands.
        kotlinx.coroutines.delay(900)
        if (GuideRules.shouldAutoStart(AppGuidePrefs.seen(context), blockingUIShown = false)) {
            startGuide(GuideRules.Tour.MAIN)
        }
    }

    if (showGuideChooser) {
        AppGuideChooser(
            onMainTour = { startGuide(GuideRules.Tour.MAIN) },
            onHostTour = { startGuide(GuideRules.Tour.HOST) },
            onDismiss = { showGuideChooser = false }
        )
    }

    CompositionLocalProvider(LocalGuideTargets provides guideTargets) {
        Box(modifier = Modifier.fillMaxSize()) {
            Scaffold(
                containerColor = CreamPage,
                // Under a tour, TalkBack reads the guide card only.
                modifier = if (guideStep != null) Modifier.clearAndSetSemantics { } else Modifier,
                bottomBar = {
                    GlossyTabBar(tabs = tabs, selected = selectedTab, onSelect = { selectedTab = it })
                }
            ) { padding ->
                // Animate the screen when the active tab changes: the incoming screen fades and
                // slides a touch in the direction of travel while the outgoing one fades away,
                // so tab switches feel deliberate rather than instant.
                AnimatedContent(
                    targetState = selectedTab,
                    transitionSpec = {
                        // The signature qkSwap: 420ms cubic-bezier(0.22,1,0.36,1), sliding in the
                        // direction of travel. RTL-safe — Compose mirrors the slide offset for us.
                        qkSwap(forward = targetState >= initialState)
                    },
                    label = "tab"
                ) { tabIndex ->
                    // Everyone shares the guest tab set (Explore · Wishlist · Trips · Profile);
                    // host features are reached from the Profile tab. getOrNull guards a transient index.
                    when (tabs.getOrNull(tabIndex)?.key) {
                        "Explore" -> ListingsScreen(
                            state = listingsState,
                            onRetry = listingsViewModel::load,
                            onSelect = { selectedListing = it },
                            onSearch = listingsViewModel::search,
                            onClear = listingsViewModel::clear,
                            onSelectRegion = listingsViewModel::selectRegion,
                            onSelectArea = listingsViewModel::selectArea,
                            onSelectSort = listingsViewModel::setSort,
                            onApplyFilters = listingsViewModel::applyFilters,
                            onClearFilters = listingsViewModel::clearFilters,
                            onSearchArea = listingsViewModel::searchArea,
                            isAuthenticated = authState.isAuthenticated,
                            // The banner's hosting shortcut — the always-visible way into the dashboard,
                            // rendered only for an account the SERVER calls a host.
                            isHost = isHost,
                            onOpenHost = { showHost = true },
                            onSignIn = {
                                authViewModel.clearError()
                                showAuth = true
                            },
                            userInitials = avatarInitials(authState.userName, authState.email),
                            onOpenProfile = {
                                selectedTab = tabs.indexOfFirst { it.key == "Profile" }.coerceAtLeast(0)
                            },
                            unreadCount = notificationsState.unreadCount,
                            onOpenNotifications = {
                                notificationsViewModel.load()
                                showNotifications = true
                            },
                            savedListingIds = wishlistState.listingIds,
                            onToggleSaved = { listing ->
                                if (authState.isAuthenticated) {
                                    wishlistViewModel.toggleListing(listing)
                                } else {
                                    authViewModel.clearError()
                                    showAuth = true
                                }
                            },
                            // Section 10 — natural-language ("Ask AI") search.
                            aiSearchState = aiSearchState,
                            onAiSearch = listingsViewModel::aiSearch,
                            onClearAiSearch = listingsViewModel::clearAiSearch,
                            // Place autocomplete for the location search field.
                            placeSuggestions = placeSuggestionsState,
                            onPlaceQueryChange = listingsViewModel::suggestPlaces,
                            onClearPlaceSuggestions = listingsViewModel::clearPlaceSuggestions,
                            contentPadding = padding
                        )
                        // Guest "Wishlist" = the user's saved stays. A top-level tab,
                        // so it shows no back affordance. The screen itself distinguishes signed-out
                        // (sign-in prompt) from signed-in-but-empty (friendly empty state) using the
                        // authoritative auth flag — an empty/401 API result while signed in is treated
                        // as empty, never as signed-out.
                        "wishlist" -> WishlistScreen(
                            state = wishlistState,
                            isAuthenticated = authState.isAuthenticated,
                            onLoad = wishlistViewModel::load,
                            onSignIn = {
                                authViewModel.clearError()
                                showAuth = true
                            },
                            onOpenListing = { listing -> selectedListing = listing },
                            onToggleListing = wishlistViewModel::toggleListing,
                            contentPadding = padding
                        )
                        // Guest "Trips" = the user's own bookings. The screen distinguishes signed-out
                        // (sign-in prompt) from signed-in-but-empty (friendly empty state + Explore CTA)
                        // using the authoritative auth flag — an empty/401 result while signed in is treated
                        // as empty/error, never as signed-out.
                        "Trips" -> ReservationsScreen(
                            isAuthenticated = authState.isAuthenticated,
                            state = reservationsState,
                            onSignIn = {
                                authViewModel.clearError()
                                showAuth = true
                            },
                            onRetry = bookingsViewModel::loadReservations,
                            isHost = isHost,
                            onOpenHost = { showHost = true },
                            onExplore = { selectedTab = 0 },
                            onOpen = { booking -> selectedReservationId = booking.id },
                            canReview = { booking -> reviewsViewModel.canReview(booking.id) },
                            reviewSubmitting = reviewSubmitState.submitting,
                            reviewError = reviewSubmitState.error,
                            onSubmitReview = { bookingId, rating, comment, photos ->
                                reviewsViewModel.submitReview(bookingId, rating, comment, photos)
                            },
                            contentPadding = padding
                        )
                        "Profile" -> if (authState.isAuthenticated) {
                            // Load the reviews this user has received (host → guest) for the profile section.
                            LaunchedEffect(authState.userId) {
                                reviewsViewModel.loadReceivedReviews(authState.userId)
                            }
                            ProfileScreen(
                                state = authState,
                                onLogout = authViewModel::logout,
                                profile = profileSettingsState.profile,
                                receivedReviews = receivedReviewsState,
                                verificationState = verificationState,
                                onSubmitVerification = { front, back, selfie, idNumber ->
                                    trustViewModel.submitVerification(front, back, selfie, idNumber)
                                },
                                payoutState = payoutState,
                                onSavePayout = { draft -> payoutViewModel.save(draft) },
                                onRemovePayout = { payoutViewModel.remove() },
                                // Unified account: "Become a host" (or "Apply again" after a rejection)
                                // opens the application form — hosting is granted by an admin approval,
                                // never by the tap itself. The card renders the server's host_status.
                                onOpenHostApplication = openHostApplication,
                                onOpenHost = { showHost = true },
                                // The one-time "you're an approved host" welcome above the dashboard card.
                                hostWelcome = hostWelcome,
                                onDismissHostWelcome = authViewModel::dismissHostWelcome,
                                onOpenSettings = {
                                    profileSettingsViewModel.load()
                                    showProfileSettings = true
                                },
                                onOpenGuestQuestions = { showGuestQuestions = true },
                                guestQuestionsUnanswered = hostCommentsState.unanswered,
                                onOpenReceipts = {
                                    moneyViewModel.loadReceipts()
                                    showReceipts = true
                                },
                                onOpenEarnings = {
                                    moneyViewModel.loadEarnings()
                                    showEarnings = true
                                },
                                onOpenAnalytics = {
                                    hostViewModel.loadAnalytics()
                                    showAnalytics = true
                                },
                                // Account deletion (Google Play policy): DELETE /api/local/account, then
                                // the auth state flips signed-out — the LaunchedEffect(isAuthenticated)
                                // above clears every per-account view-model and returns to the auth screen.
                                deletingAccount = deletingAccount,
                                onDeleteAccount = { authViewModel.deleteAccount() },
                                onOpenAppGuide = { showGuideChooser = true },
                                // The brand banner's bell — the same notifications list Explore opens.
                                unreadCount = notificationsState.unreadCount,
                                onOpenNotifications = {
                                    notificationsViewModel.load()
                                    showNotifications = true
                                },
                                modifier = Modifier.padding(padding)
                            )
                        } else {
                            ProfileSignInCta(
                                onSignIn = {
                                    authViewModel.clearError()
                                    showAuth = true
                                },
                                modifier = Modifier.padding(padding),
                                onOpenAppGuide = { showGuideChooser = true }
                            )
                        }
                        else -> {}
                    }
                }
            }

            // The guide layer, above the Scaffold and its tab bar.
            val step = guideStep
            if (step != null) {
                AppGuideOverlay(
                    step = step,
                    index = guideIndex,
                    count = guideSteps.size,
                    target = guideTargets.boundsOf(step.anchor),
                    finalButtons = if (guideIndex == guideSteps.lastIndex) {
                        GuideRules.finalButtons(step.id, authState.isAuthenticated, authState.isHost, hostApplicationPending)
                    } else emptyList(),
                    onNext = nextGuideStep,
                    onBack = { if (guideIndex > 0) guideIndex -= 1 },
                    onSkip = endGuide,
                    onClose = endGuide,
                    // A tab target switches to that tab and advances; any other target is just Next —
                    // nothing underneath (the search form, the application) opens beneath the tour.
                    onTargetTap = {
                        GuideRules.tabForTap(step.anchor)?.let { key ->
                            selectedTab = tabs.indexOfFirst { it.key == key }.coerceAtLeast(0)
                        }
                        nextGuideStep()
                    },
                    onFinalButton = { button ->
                        when (button) {
                            GuideRules.FinalButton.SHOW_ME_HOW -> {
                                // Ends the main tour (and marks it seen) and goes straight into the host tour.
                                AppGuidePrefs.markSeen(context)
                                startGuide(GuideRules.Tour.HOST)
                            }
                            GuideRules.FinalButton.APPLY_NOW -> {
                                endGuide()
                                openHostApplication()
                            }
                            GuideRules.FinalButton.SIGN_IN -> {
                                endGuide()
                                authViewModel.clearError()
                                showAuth = true
                            }
                            GuideRules.FinalButton.DONE -> endGuide()
                        }
                    }
                )
            }
        }
    }
}
