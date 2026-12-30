import Foundation
import CoreLocation
import MapKit

/// Backs the Add-listing location step's "Use my current location" button and
/// the place-search box. Keeps all CoreLocation / MapKit work off the views.
///
/// • Current location: wraps `CLLocationManager` (requestWhenInUseAuthorization
///   → requestLocation) and publishes a one-shot coordinate via `onLocation`.
///   Permission denial is surfaced through `errorMessage`, never a crash.
/// • Search: uses `MKLocalSearch` (MapKit) to geocode a free-text query — no API
///   key required — and publishes the matches in `results` for the UI to pick
///   from. Each result carries its coordinate plus a readable city / country.
@MainActor
final class LocationSearchManager: NSObject, ObservableObject {
    /// Place matches for the current query (top results), newest search wins.
    @Published var results: [PlaceResult] = []
    /// True while a `MKLocalSearch` is in flight.
    @Published var isSearching = false
    /// True while waiting on a one-shot `CLLocationManager` fix.
    @Published var isLocating = false
    /// User-facing error for either the search or the location request.
    @Published var errorMessage: String?

    /// Called with the user's coordinate once a current-location fix arrives.
    var onLocation: ((CLLocationCoordinate2D, PlaceResult?) -> Void)?

    private let locationManager = CLLocationManager()

    override init() {
        super.init()
        locationManager.delegate = self
        locationManager.desiredAccuracy = kCLLocationAccuracyHundredMeters
    }

    // MARK: - Current location

    /// Ask for "when in use" permission (if needed) and request a single fix.
    /// The result is delivered through `onLocation`; failures land on
    /// `errorMessage`.
    func requestCurrentLocation() {
        errorMessage = nil
        let status = locationManager.authorizationStatus
        switch status {
        case .notDetermined:
            // Wait for the permission callback, then request the fix there.
            isLocating = true
            locationManager.requestWhenInUseAuthorization()
        case .restricted, .denied:
            errorMessage = "Location access is off. Enable it in Settings to use your current location."
        case .authorizedAlways, .authorizedWhenInUse:
            isLocating = true
            locationManager.requestLocation()
        @unknown default:
            errorMessage = "Couldn't access your location."
        }
    }

    // MARK: - Place search (MKLocalSearch)

    /// Search for `query` and publish the top matches in `results`. Clears the
    /// previous results when the query is blank.
    ///
    /// The search is confined to where the host says the place is: the chosen
    /// area first, then the whole country. Unconfined, MapKit searches the world
    /// and answers an Arabic compound name with a lookalike on another continent
    /// ("بورتو جولف" came back as a street in Brazil).
    func search(_ query: String, region: String?, country: String?) async {
        let trimmed = query.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !trimmed.isEmpty else {
            results = []
            return
        }

        errorMessage = nil
        isSearching = true
        defer { isSearching = false }

        let scope = Self.searchBoxes(region: region, country: country)
        do {
            // The area leads the list, but the country is always searched too: the
            // area chip may be wrong, or its box may only hold weaker matches.
            async let countryMatches = Self.places(matching: trimmed, in: scope.country)
            var matches: [PlaceResult] = []
            if let area = scope.area {
                matches = Array(((try? await Self.places(matching: trimmed, in: area)) ?? []).prefix(5))
            }
            do {
                matches += try await countryMatches
            } catch {
                // The area's own matches are still worth showing.
                if matches.isEmpty { throw error }
            }

            var seen = Set<String>()
            results = Array(matches.filter { seen.insert($0.dedupeKey).inserted }.prefix(8))
            if results.isEmpty {
                errorMessage = "No place found for \u{201C}\(trimmed)\u{201D}. Try a more specific address."
            }
        } catch {
            results = []
            errorMessage = "Search failed. Check your connection and try again."
        }
    }

    /// The North Coast resort strip, west of Alexandria. `ListingGeoPolicy`'s box
    /// is wider because it judges pins generously; searching that one lets
    /// Alexandria's streets outrank the compounds ("مراسي", "بورتو مارينا").
    private static let northCoastSearchBox = ListingGeoPolicy.GeoBox(
        south: 30.45, west: 27.0, north: 31.45, east: 29.8
    )

    /// Where to look. `area` is nil when the area has no box (or was typed), and
    /// `country` is nil, meaning worldwide, for a country we have no box for.
    /// The curated areas are all in Egypt, so another country ignores the chip.
    private static func searchBoxes(
        region: String?, country: String?
    ) -> (area: ListingGeoPolicy.GeoBox?, country: ListingGeoPolicy.GeoBox?) {
        let typed = (country ?? "").trimmingCharacters(in: .whitespacesAndNewlines)
        let name = typed.isEmpty ? "Egypt" : ListingGeoPolicy.canonicalCountry(typed)
        let area = name == "Egypt"
            ? ListingGeoPolicy.canonicalRegion(region).flatMap {
                $0 == "North Coast" ? northCoastSearchBox : ListingGeoPolicy.regionBoxes[$0]
            }
            : nil
        return (area, name.flatMap { ListingGeoPolicy.countryBoxes[$0] })
    }

    /// One `MKLocalSearch`, limited to `box` when there is one. An empty match is
    /// an empty array; only a real failure throws.
    private static func places(
        matching query: String, in box: ListingGeoPolicy.GeoBox?
    ) async throws -> [PlaceResult] {
        let request = MKLocalSearch.Request()
        request.naturalLanguageQuery = query
        // Result types: address-style places + points of interest.
        request.resultTypes = [.address, .pointOfInterest]
        if let box {
            request.region = MKCoordinateRegion(
                center: CLLocationCoordinate2D(
                    latitude: (box.south + box.north) / 2,
                    longitude: (box.west + box.east) / 2
                ),
                span: MKCoordinateSpan(
                    latitudeDelta: box.north - box.south,
                    longitudeDelta: box.east - box.west
                )
            )
            // On its own `region` is only a hint, and MapKit ignores it freely.
            if #available(iOS 18.0, *) {
                request.regionPriority = .required
            }
        }

        do {
            let found = try await MKLocalSearch(request: request).start().mapItems.map { PlaceResult($0) }
            // iOS 17 has no `.required`, so drop whatever landed outside the box.
            guard let box else { return found }
            return found.filter { box.contains($0.coordinate) }
        } catch let error as MKError where error.code == .placemarkNotFound {
            return []
        }
    }

    func clearResults() {
        results = []
    }

    // MARK: - Reverse geocode (label a coordinate)

    /// Best-effort reverse geocode so a coordinate (e.g. the current-location
    /// fix) gets a readable city / country. Returns `nil` on failure.
    private func reverseGeocode(_ coordinate: CLLocationCoordinate2D) async -> PlaceResult? {
        let location = CLLocation(latitude: coordinate.latitude, longitude: coordinate.longitude)
        let placemarks = try? await CLGeocoder().reverseGeocodeLocation(location)
        guard let placemark = placemarks?.first else { return nil }
        return PlaceResult(coordinate: coordinate, placemark: placemark)
    }
}

// MARK: - CLLocationManagerDelegate

extension LocationSearchManager: CLLocationManagerDelegate {
    nonisolated func locationManagerDidChangeAuthorization(_ manager: CLLocationManager) {
        let status = manager.authorizationStatus
        Task { @MainActor in
            switch status {
            case .authorizedAlways, .authorizedWhenInUse:
                // Permission just granted following our request — get the fix.
                if isLocating {
                    manager.requestLocation()
                }
            case .denied, .restricted:
                isLocating = false
                errorMessage = "Location access is off. Enable it in Settings to use your current location."
            default:
                break
            }
        }
    }

    nonisolated func locationManager(_ manager: CLLocationManager, didUpdateLocations locations: [CLLocation]) {
        guard let coordinate = locations.last?.coordinate else { return }
        Task { @MainActor in
            isLocating = false
            // Hand back the raw coordinate immediately, then enrich the labels.
            let labelled = await reverseGeocode(coordinate)
            onLocation?(coordinate, labelled)
        }
    }

    nonisolated func locationManager(_ manager: CLLocationManager, didFailWithError error: Error) {
        Task { @MainActor in
            isLocating = false
            errorMessage = "Couldn't determine your location. Please try again."
        }
    }
}

// MARK: - PlaceResult

/// A single geocoded place: its coordinate plus readable title / subtitle and
/// the address / country fields the listing form stores.
struct PlaceResult: Identifiable {
    let id = UUID()
    let coordinate: CLLocationCoordinate2D
    /// Primary line (place name or street), e.g. "Cairo Tower".
    let title: String
    /// Secondary line (city, region, country) for the result row.
    let subtitle: String
    /// Street / neighbourhood line for the form's "Address" field.
    let address: String
    /// Country for the form's "Country" field.
    let country: String

    /// Same name at the same spot (about 10 m): one place found by two searches.
    var dedupeKey: String {
        String(format: "%.4f,%.4f|", coordinate.latitude, coordinate.longitude) + title
    }

    init(_ mapItem: MKMapItem) {
        let placemark = mapItem.placemark
        self.coordinate = placemark.coordinate
        self.title = mapItem.name ?? placemark.name ?? "Selected place"
        self.address = PlaceResult.address(for: placemark, placeName: mapItem.name ?? placemark.name)
        self.country = placemark.country ?? ""
        self.subtitle = PlaceResult.subtitle(for: placemark)
    }

    init(coordinate: CLLocationCoordinate2D, placemark: CLPlacemark) {
        self.coordinate = coordinate
        self.title = placemark.name
            ?? placemark.locality
            ?? "Current location"
        self.address = PlaceResult.address(for: placemark, placeName: placemark.name)
        self.country = placemark.country ?? ""
        self.subtitle = PlaceResult.subtitle(for: placemark)
    }

    /// The line to put in the form's "Address" field: the most specific words the
    /// placemark carries. Street first ("12 Marassi Rd"), then the landmark it
    /// matched, then the neighbourhood — and the city ONLY when a coarse result
    /// is all there is.
    ///
    /// The order matters: the Area chip above the field already names the city,
    /// so filling this field with the city (which is all it used to do) put the
    /// same word on the screen twice and made the two fields read as one asking
    /// the same question.
    private static func address(for placemark: CLPlacemark, placeName: String?) -> String {
        var parts: [String] = []

        if let street = street(for: placemark) {
            parts.append(street)
        } else if let name = placeName?.trimmedNonEmpty, name != placemark.locality {
            // A landmark ("Marassi Beach Club") is a better address line than the
            // city it sits in — but a result whose name IS the city is not.
            parts.append(name)
        }

        if let neighbourhood = placemark.subLocality?.trimmedNonEmpty, !parts.contains(neighbourhood) {
            parts.append(neighbourhood)
        }

        // Nothing finer came back (a city-level search result) — the city is then
        // the only answer there is, and an empty field would be worse.
        if parts.isEmpty, let city = placemark.locality?.trimmedNonEmpty {
            parts.append(city)
        }

        return parts.joined(separator: ", ")
    }

    /// "12 Marassi Rd" / "Marassi Rd", or nil when the placemark has no street.
    private static func street(for placemark: CLPlacemark) -> String? {
        guard let road = placemark.thoroughfare?.trimmedNonEmpty else { return nil }
        guard let number = placemark.subThoroughfare?.trimmedNonEmpty else { return road }
        return "\(number) \(road)"
    }

    /// Builds a "City, Region, Country"-style subtitle from a placemark,
    /// skipping empty components.
    private static func subtitle(for placemark: CLPlacemark) -> String {
        let parts = [placemark.locality, placemark.administrativeArea, placemark.country]
            .compactMap { $0 }
            .filter { !$0.isEmpty }
        return parts.isEmpty ? "" : parts.joined(separator: ", ")
    }
}

private extension String {
    /// The trimmed string, or nil when it holds nothing but whitespace — so an
    /// all-spaces placemark component counts as absent rather than as an answer.
    var trimmedNonEmpty: String? {
        let trimmed = trimmingCharacters(in: .whitespacesAndNewlines)
        return trimmed.isEmpty ? nil : trimmed
    }
}
