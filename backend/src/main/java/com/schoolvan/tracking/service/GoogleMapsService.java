package com.schoolvan.tracking.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.schoolvan.tracking.config.AppProperties;
import com.schoolvan.tracking.dto.RouteDtos.GeocodeResult;
import com.schoolvan.tracking.entity.Enums.EtaSource;
import com.schoolvan.tracking.exception.ApiException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

/**
 * Integrates server-side Google Maps Geocoding API and Routes API v2 (traffic-aware waypoint optimization).
 * Clearly labels fallback estimates whenever GOOGLE_MAPS_SERVER_API_KEY is not configured.
 */
@Service
public class GoogleMapsService {

    private static final Logger log = LoggerFactory.getLogger(GoogleMapsService.class);
    private static final double EARTH_RADIUS_METERS = 6_371_000.0;
    private static final double FALLBACK_AVG_SPEED_MPS = 7.5; // ~27 km/h urban school-van average

    private final AppProperties properties;
    private final RestClient restClient = RestClient.create();

    public GoogleMapsService(AppProperties properties) {
        this.properties = properties;
    }

    public boolean isConfigured() {
        return properties.googleMaps().isConfigured();
    }

    public GeocodeResult geocodeAddress(String address) {
        if (!isConfigured()) {
            throw new ApiException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "MAPS_KEY_NOT_CONFIGURED",
                    "Google Maps server API key (GOOGLE_MAPS_SERVER_API_KEY) is not configured. Enter latitude/longitude manually or configure a billing-enabled restricted key."
            );
        }
        try {
            JsonNode root = restClient.get()
                    .uri(uriBuilder -> uriBuilder
                            .scheme("https")
                            .host("maps.googleapis.com")
                            .path("/maps/api/geocode/json")
                            .queryParam("address", address)
                            .queryParam("key", properties.googleMaps().serverApiKey())
                            .build())
                    .retrieve()
                    .body(JsonNode.class);

            if (root == null || !"OK".equals(root.path("status").asText()) || root.path("results").isEmpty()) {
                throw new ApiException(HttpStatus.BAD_GATEWAY, "GEOCODE_FAILED",
                        "Address could not be geocoded: " + (root == null ? "no response" : root.path("status").asText()));
            }
            JsonNode first = root.path("results").get(0);
            JsonNode loc = first.path("geometry").path("location");
            return new GeocodeResult(
                    BigDecimal.valueOf(loc.path("lat").asDouble()).setScale(7, RoundingMode.HALF_UP),
                    BigDecimal.valueOf(loc.path("lng").asDouble()).setScale(7, RoundingMode.HALF_UP),
                    first.path("formatted_address").asText(address)
            );
        } catch (ApiException ex) {
            throw ex;
        } catch (Exception ex) {
            log.warn("Geocoding request failed: {}", ex.getMessage());
            throw new ApiException(HttpStatus.BAD_GATEWAY, "GEOCODE_ERROR", "Google Geocoding API request failed.");
        }
    }

    public record WaypointInput(Long key, String label, String address, double lat, double lng) {}

    public record OptimizedLeg(WaypointInput waypoint, int distanceMeters, int durationSeconds) {}

    public record OptimizationOutcome(
            List<OptimizedLeg> orderedLegs,
            int finalLegDistanceMeters,
            int finalLegDurationSeconds,
            int totalDistanceMeters,
            int totalDurationSeconds,
            String encodedPolyline,
            boolean trafficAware,
            EtaSource source,
            String notes
    ) {}

    public OptimizationOutcome optimizeWaypoints(
            double originLat,
            double originLng,
            double destLat,
            double destLng,
            List<WaypointInput> waypoints,
            boolean preferTrafficAware
    ) {
        if (isConfigured() && !waypoints.isEmpty()) {
            try {
                return callGoogleRoutesOptimization(originLat, originLng, destLat, destLng, waypoints, preferTrafficAware);
            } catch (Exception ex) {
                log.warn("Google Routes API failed, falling back to straight-line nearest-neighbor estimate: {}", ex.getMessage());
            }
        }
        return fallbackNearestNeighbor(originLat, originLng, destLat, destLng, waypoints);
    }

    public record EtaEstimate(int distanceMeters, int durationSeconds, Integer trafficDelaySeconds, EtaSource source) {}

    public EtaEstimate estimatePointToPoint(double fromLat, double fromLng, double toLat, double toLng) {
        if (isConfigured()) {
            try {
                Map<String, Object> body = Map.of(
                        "origin", Map.of("location", Map.of("latLng", Map.of("latitude", fromLat, "longitude", fromLng))),
                        "destination", Map.of("location", Map.of("latLng", Map.of("latitude", toLat, "longitude", toLng))),
                        "travelMode", "DRIVE",
                        "routingPreference", "TRAFFIC_AWARE"
                );
                JsonNode root = restClient.post()
                        .uri("https://routes.googleapis.com/directions/v2:computeRoutes")
                        .header("X-Goog-Api-Key", properties.googleMaps().serverApiKey())
                        .header("X-Goog-FieldMask", "routes.distanceMeters,routes.duration,routes.staticDuration")
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(body)
                        .retrieve()
                        .body(JsonNode.class);

                JsonNode route = root != null && root.path("routes").isArray() && !root.path("routes").isEmpty()
                        ? root.path("routes").get(0) : null;
                if (route != null) {
                    int dist = route.path("distanceMeters").asInt(0);
                    int dur = parseDurationSeconds(route.path("duration").asText("0s"));
                    int staticDur = parseDurationSeconds(route.path("staticDuration").asText("0s"));
                    Integer delay = staticDur > 0 ? Math.max(0, dur - staticDur) : null;
                    return new EtaEstimate(dist, dur, delay, EtaSource.GOOGLE_ROUTES_TRAFFIC);
                }
            } catch (Exception ex) {
                log.debug("Google ETA call failed, using Haversine fallback: {}", ex.getMessage());
            }
        }
        int dist = (int) Math.round(haversineMeters(fromLat, fromLng, toLat, toLng));
        int dur = (int) Math.max(30, Math.round(dist / FALLBACK_AVG_SPEED_MPS));
        return new EtaEstimate(dist, dur, null, EtaSource.HAVERSINE_FALLBACK);
    }

    private OptimizationOutcome callGoogleRoutesOptimization(
            double originLat,
            double originLng,
            double destLat,
            double destLng,
            List<WaypointInput> waypoints,
            boolean trafficAware
    ) {
        List<Map<String, Object>> intermediates = new ArrayList<>();
        for (WaypointInput wp : waypoints) {
            intermediates.add(Map.of("location", Map.of("latLng", Map.of("latitude", wp.lat(), "longitude", wp.lng()))));
        }

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("origin", Map.of("location", Map.of("latLng", Map.of("latitude", originLat, "longitude", originLng))));
        body.put("destination", Map.of("location", Map.of("latLng", Map.of("latitude", destLat, "longitude", destLng))));
        body.put("intermediates", intermediates);
        body.put("travelMode", "DRIVE");
        if (trafficAware) {
            body.put("routingPreference", "TRAFFIC_AWARE");
        }
        if (waypoints.size() > 1) {
            body.put("optimizeWaypointOrder", true);
        }

        JsonNode root = restClient.post()
                .uri("https://routes.googleapis.com/directions/v2:computeRoutes")
                .header("X-Goog-Api-Key", properties.googleMaps().serverApiKey())
                .header("X-Goog-FieldMask",
                        "routes.distanceMeters,routes.duration,routes.polyline.encodedPolyline,routes.optimizedIntermediateWaypointIndex,routes.legs.distanceMeters,routes.legs.duration")
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .body(JsonNode.class);

        JsonNode route = root != null && root.path("routes").isArray() && !root.path("routes").isEmpty()
                ? root.path("routes").get(0) : null;
        if (route == null) {
            throw new IllegalStateException("Empty routes response from Google Routes API");
        }

        List<Integer> order = new ArrayList<>();
        JsonNode idxNode = route.path("optimizedIntermediateWaypointIndex");
        if (idxNode.isArray() && idxNode.size() == waypoints.size()) {
            idxNode.forEach(n -> order.add(n.asInt()));
        } else {
            for (int i = 0; i < waypoints.size(); i++) order.add(i);
        }

        JsonNode legs = route.path("legs");
        List<OptimizedLeg> orderedLegs = new ArrayList<>();
        for (int i = 0; i < order.size(); i++) {
            WaypointInput wp = waypoints.get(order.get(i));
            int legDist = i < legs.size() ? legs.get(i).path("distanceMeters").asInt(0) : 0;
            int legDur = i < legs.size() ? parseDurationSeconds(legs.get(i).path("duration").asText("0s")) : 0;
            orderedLegs.add(new OptimizedLeg(wp, legDist, legDur));
        }

        int finalIdx = order.size();
        int finalDist = finalIdx < legs.size() ? legs.get(finalIdx).path("distanceMeters").asInt(0) : 0;
        int finalDur = finalIdx < legs.size() ? parseDurationSeconds(legs.get(finalIdx).path("duration").asText("0s")) : 0;
        int totalDist = route.path("distanceMeters").asInt(0);
        int totalDur = parseDurationSeconds(route.path("duration").asText("0s"));
        String polyline = route.path("polyline").path("encodedPolyline").asText(null);

        String notes = "Optimized via Google Maps Routes API"
                + (trafficAware ? " (traffic-aware travel time)." : " (standard travel time).")
                + " Note: shortest distance is not always fastest; actual travel time changes with live traffic, signals, and road closures. Multi-vehicle capacity/time-window routing requires Google Route Optimization API.";

        return new OptimizationOutcome(
                orderedLegs, finalDist, finalDur, totalDist, totalDur, polyline, trafficAware,
                trafficAware ? EtaSource.GOOGLE_ROUTES_TRAFFIC : EtaSource.GOOGLE_DIRECTIONS, notes
        );
    }

    private OptimizationOutcome fallbackNearestNeighbor(
            double originLat, double originLng, double destLat, double destLng, List<WaypointInput> waypoints
    ) {
        List<WaypointInput> remaining = new ArrayList<>(waypoints);
        List<OptimizedLeg> ordered = new ArrayList<>();
        double curLat = originLat;
        double curLng = originLng;
        int totalDist = 0;
        int totalDur = 0;

        while (!remaining.isEmpty()) {
            int bestIdx = 0;
            double bestDist = Double.MAX_VALUE;
            for (int i = 0; i < remaining.size(); i++) {
                WaypointInput cand = remaining.get(i);
                double d = haversineMeters(curLat, curLng, cand.lat(), cand.lng());
                if (d < bestDist) {
                    bestDist = d;
                    bestIdx = i;
                }
            }
            WaypointInput chosen = remaining.remove(bestIdx);
            int legDist = (int) Math.round(bestDist);
            int legDur = (int) Math.max(30, Math.round(legDist / FALLBACK_AVG_SPEED_MPS));
            ordered.add(new OptimizedLeg(chosen, legDist, legDur));
            totalDist += legDist;
            totalDur += legDur;
            curLat = chosen.lat();
            curLng = chosen.lng();
        }

        int finalDist = (int) Math.round(haversineMeters(curLat, curLng, destLat, destLng));
        int finalDur = (int) Math.max(30, Math.round(finalDist / FALLBACK_AVG_SPEED_MPS));
        totalDist += finalDist;
        totalDur += finalDur;

        String notes = "Fallback estimate only (straight-line nearest-neighbor heuristic) because GOOGLE_MAPS_SERVER_API_KEY is not configured. Road network distances, turn restrictions, and traffic are NOT reflected. Shortest distance is not always fastest.";

        return new OptimizationOutcome(
                ordered, finalDist, finalDur, totalDist, totalDur, null, false,
                EtaSource.HAVERSINE_FALLBACK, notes
        );
    }

    private int parseDurationSeconds(String raw) {
        if (raw == null || raw.isBlank()) return 0;
        String clean = raw.endsWith("s") ? raw.substring(0, raw.length() - 1) : raw;
        try {
            return (int) Math.round(Double.parseDouble(clean));
        } catch (NumberFormatException ex) {
            return 0;
        }
    }

    public static double haversineMeters(double lat1, double lon1, double lat2, double lon2) {
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        return EARTH_RADIUS_METERS * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
    }
}
