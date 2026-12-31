#!/bin/sh
# Runs the iOS unit suites that need no simulator: plain executables built from the same pure
# rule files the app compiles (no UIKit, no SwiftUI, no XCTest target — this project has none).
#
#     cd mobile/ios && ./Tests/run.sh
#
# Exits non-zero if any suite fails.
set -e
cd "$(dirname "$0")/.."
OUT="$(mktemp -d)"
trap 'rm -rf "$OUT"' EXIT

echo "\nListingPricingRules — what a host may type into a seasonal price field\n"
swiftc -o "$OUT/listing-pricing-rules" \
  Tests/ListingPricingRulesTests/main.swift \
  Sources/ListingPricingRules.swift
"$OUT/listing-pricing-rules"

echo "\nListingCardPrice — the "From X / night" figure a listing card shows\n"
swiftc -o "$OUT/listing-card-price" \
  Tests/ListingCardPriceTests/main.swift \
  Sources/ListingCardPrice.swift
"$OUT/listing-card-price"

echo "\nCancellationOutcome — what a cancelled reservation ended as\n"
swiftc -o "$OUT/cancellation-outcome" \
  Tests/CancellationOutcomeTests/main.swift \
  Sources/CancellationOutcome.swift
"$OUT/cancellation-outcome"

echo "\nOwnershipDocRules — what a host may attach as proof of ownership (photo or PDF)\n"
swiftc -o "$OUT/ownership-doc-rules" \
  Tests/OwnershipDocRulesTests/main.swift \
  Sources/OwnershipDocRules.swift
"$OUT/ownership-doc-rules"

echo "\nPaymentFlowRules — which stage a reservation's payment is at\n"
swiftc -o "$OUT/payment-flow-rules" \
  Tests/PaymentFlowRulesTests/main.swift \
  Sources/PaymentFlowRules.swift
"$OUT/payment-flow-rules"

echo "\nStayPassGate — when a reservation earns its QR / Wallet pass / stay link\n"
swiftc -o "$OUT/stay-pass-gate" \
  Tests/StayPassGateTests/main.swift \
  Sources/PaymentFlowRules.swift
"$OUT/stay-pass-gate"

# Builds PaymentFlowRules too: the bucket fold takes the payment STAGE as input
# rather than re-deriving it, so the end-to-end checks need both rules.
echo "\nHostBookingFilterRules — which status chip a host's reservation sits behind\n"
swiftc -o "$OUT/host-booking-filter-rules" \
  Tests/HostBookingFilterRulesTests/main.swift \
  Sources/HostBookingFilterRules.swift \
  Sources/PaymentFlowRules.swift
"$OUT/host-booking-filter-rules"

echo "\nReservationFilter — which chip a guest's reservation is filed behind\n"
swiftc -o "$OUT/reservation-filter" \
  Tests/ReservationFilterTests/main.swift \
  Sources/ReservationFilter.swift \
  Sources/HostBookingFilterRules.swift \
  Sources/PaymentFlowRules.swift
"$OUT/reservation-filter"

echo "\nHostWelcomeRules — when a newly approved host is shown their dashboard once\n"
swiftc -o "$OUT/host-welcome-rules" \
  Tests/HostWelcomeRulesTests/main.swift \
  Sources/HostWelcomeRules.swift
"$OUT/host-welcome-rules"

echo "\nListingRoomPolicy — a private room must say whether its bathroom is private or shared\n"
swiftc -o "$OUT/listing-room-policy" \
  Tests/ListingRoomPolicyTests/main.swift \
  Sources/ListingRoomPolicy.swift
"$OUT/listing-room-policy"

echo "\nListingCapacityPolicy — how small, and how large, a place may claim to be\n"
swiftc -o "$OUT/listing-capacity-policy" \
  Tests/ListingCapacityPolicyTests/main.swift \
  Sources/ListingCapacityPolicy.swift
"$OUT/listing-capacity-policy"

echo "\nListingPhotoUpload — how a listing's photos are split so no request is refused as too big\n"
swiftc -o "$OUT/listing-photo-upload" \
  Tests/ListingPhotoUploadTests/main.swift \
  Sources/ListingPhotoUpload.swift
"$OUT/listing-photo-upload"

echo "\nListingCommentRules — comment limits, bylines and which notifications open a listing's comments\n"
swiftc -o "$OUT/listing-comment-rules" \
  Tests/ListingCommentRulesTests/main.swift \
  Sources/ListingCommentRules.swift
"$OUT/listing-comment-rules"

# Builds ShareLinks too: the rules reuse `AppLinks` as the one link parser.
echo "\nNotificationLinkRules — where a tapped notification (feed row or push) opens\n"
swiftc -o "$OUT/notification-link-rules" \
  Tests/NotificationLinkRulesTests/main.swift \
  Sources/NotificationLinkRules.swift \
  Sources/ShareLinks.swift
"$OUT/notification-link-rules"

echo "\nFlashCheckoutRules — what a Flash (card / wallet) checkout shows, and when to keep polling it\n"
swiftc -o "$OUT/flash-checkout-rules" \
  Tests/FlashCheckoutRulesTests/main.swift \
  Sources/FlashCheckoutRules.swift
"$OUT/flash-checkout-rules"

echo "\nDestinationRules — the Explore destinations rail: icons, names, km markers, region/area selection\n"
swiftc -o "$OUT/destination-rules" \
  Tests/DestinationRulesTests/main.swift \
  Sources/DestinationRules.swift
"$OUT/destination-rules"

echo "\nBookingCalendarRules — the nightly prices painted on the guest reserve calendar\n"
swiftc -o "$OUT/booking-calendar-rules" \
  Tests/BookingCalendarRulesTests/main.swift \
  Sources/BookingCalendarRules.swift
"$OUT/booking-calendar-rules"

# Builds PhoneRules too: the account phone filter/validator lives there beside the
# Egyptian host-application rule, and IDNumberRules folds digits through it.
echo "\nProfileCompletionRules — every account's mandatory profile: decoding, the 403, which screen\n"
swiftc -o "$OUT/profile-completion-rules" \
  Tests/ProfileCompletionRulesTests/main.swift \
  Sources/ProfileCompletionRules.swift
"$OUT/profile-completion-rules"

echo "\nSignupIdentityRules — phone + ID at signup: tolerant decoding, field errors, booking blocks\n"
swiftc -o "$OUT/signup-identity-rules" \
  Tests/SignupIdentityRulesTests/main.swift \
  Sources/SignupIdentityRules.swift \
  Sources/PhoneRules.swift
"$OUT/signup-identity-rules"

echo "\nGuideRules — the first-launch tour and the become-a-host tour: steps, copy, closing buttons\n"
swiftc -o "$OUT/guide-rules" \
  Tests/GuideRulesTests/main.swift \
  Sources/GuideRules.swift
"$OUT/guide-rules"

echo "\nHostApplicationRules — become a host on the same account: profile read-only, missing asked, payout + terms\n"
swiftc -o "$OUT/host-application-rules" \
  Tests/HostApplicationRulesTests/main.swift \
  Sources/HostApplicationRules.swift
"$OUT/host-application-rules"

echo "\nSignupRoleRules — the stepped Guest/Host signup: pages per role, error → page, request body\n"
swiftc -o "$OUT/signup-role-rules" \
  Tests/SignupRoleRulesTests/main.swift \
  Sources/SignupRoleRules.swift
"$OUT/signup-role-rules"

echo "\nHostCalendarSelection — the host pricing calendar: tap start/tap end, runs, paging, swipes\n"
swiftc -o "$OUT/host-calendar-selection" \
  Tests/HostCalendarSelectionTests/main.swift \
  Sources/HostCalendarSelection.swift
"$OUT/host-calendar-selection"

echo "\nPhoneCountryRules — the country-code picker on every phone field: codes, split/join, search\n"
swiftc -o "$OUT/phone-country-rules" \
  Tests/PhoneCountryRulesTests/main.swift \
  Sources/PhoneCountryRules.swift \
  Sources/PhoneRules.swift
"$OUT/phone-country-rules"

echo "\nCheckTimes — a listing's check-in / check-out times: validation, defaults, display\n"
swiftc -o "$OUT/check-times" \
  Tests/CheckTimesTests/main.swift \
  Sources/CheckTimes.swift
"$OUT/check-times"

echo "\nAreaChoice — the typed \"Other\" area on Add / Edit Listing: cleaning, problems, editor seed\n"
swiftc -o "$OUT/area-choice" \
  Tests/AreaChoiceTests/main.swift \
  Sources/AreaChoice.swift
"$OUT/area-choice"

echo "\nMarketingVersion — which version the TestFlight lane uploads\n"
ruby Tests/marketing_version_test.rb
