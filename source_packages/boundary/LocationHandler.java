
package source_packages.boundary;
import com.sun.net.httpserver.HttpHandler;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import com.sun.net.httpserver.HttpExchange;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.security.AuthProvider;

import source_packages.control.APIController;
import source_packages.control.AuthController;
import source_packages.control.UserDatabaseController;
import source_packages.entity.GreenBuilding;
import source_packages.entity.RecyclingBin;
import source_packages.entity.Trail;
import source_packages.entity.Category;
import source_packages.entity.GeoPoint;
import static source_packages.control.SessionHelper.getSessionTokenFromCookies;

public class LocationHandler implements HttpHandler {
    // Shared small executor for offloading potentially slow work (avoid blocking server worker threads)
    private static final ExecutorService WORKER = Executors.newCachedThreadPool();

    // Timeout in seconds for getNearbyGreenBuildings; tune as needed
    private static final long GET_NEARBY_TIMEOUT_SECONDS = 3;

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        String path = exchange.getRequestURI().getPath();
        String query = exchange.getRequestURI().getRawQuery();
        String method = exchange.getRequestMethod();
        if (path.equals("/locations")) {
            handleLocationsRequest(exchange, method, query);
        } else if (path.equals("/locations/saved_places")) {
            String body = new String(exchange.getRequestBody().readAllBytes());
            System.err.println(body);
            String id = extractString(body, "\"placeId\":");
            String category = extractString(body, "\"category\":");
            System.err.println("id: " + id + ", category: " + category);
            Category cat = Category.fromLabel(category);
            String message = UserDatabaseController.add_remove_saved_places(exchange, cat, id);
            byte[] respBytes = ("{\"message\":\"" + message + "\"}").getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
            exchange.sendResponseHeaders(200, respBytes.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(respBytes);
            }
        } else if (path.equals("/locations/get_saved_places") && method.equalsIgnoreCase("POST")) {
            List<GreenBuilding> savedBuildings = APIController.getUserSavedBuildings(exchange);
            List<RecyclingBin> savedBins = APIController.getUserSavedBins(exchange);
            List<Trail> savedTrails = APIController.getUserSavedTrails(exchange);
            StringBuilder savedPlacesJson = new StringBuilder("{\"green_buildings\":[");
            for (int i = 0; i < savedBuildings.size(); i++) {
                GreenBuilding gb = savedBuildings.get(i);
                savedPlacesJson.append(makeLoc(gb.getId(), gb.getLocation().getLatitude(), gb.getLocation().getLongitude(), gb.getName(), gb.getDescription(), 0.0, Category.GREEN_BUILDINGS.getLabel(), "saved"));
                if (i < savedBuildings.size() - 1) {
                    savedPlacesJson.append(",");
                }
            }
            savedPlacesJson.append("],\"recycling_bins\":[");
            for (int i = 0; i < savedBins.size(); i++) {
                RecyclingBin rb = savedBins.get(i);
                savedPlacesJson.append(makeLoc(rb.getId(), rb.getLocation().getLatitude(), rb.getLocation().getLongitude(), rb.getAddress(), rb.getDescription(), 0.0, Category.RECYCLING_BINS.getLabel(), "saved"));
                if (i < savedBins.size() - 1) {
                    savedPlacesJson.append(",");
                }
            }
            savedPlacesJson.append("],\"green_trails\":[");
            for (int i = 0; i < savedTrails.size(); i++) {
                Trail trail = savedTrails.get(i);
                savedPlacesJson.append(makeLoc(trail.getId(), trail.nearestPoint.getLatitude(), trail.nearestPoint.getLongitude(), trail.getName(), trail.getDescription(), 0.0, Category.GREEN_TRAILS.getLabel(), "saved"));
                if (i < savedTrails.size() - 1) {
                    savedPlacesJson.append(",");
                }
            }
            savedPlacesJson.append("]");
            savedPlacesJson.append("}");
            byte[] respBytes = savedPlacesJson.toString().getBytes();
            exchange.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
            exchange.sendResponseHeaders(200, respBytes.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(respBytes);
            }
        } else {
            exchange.sendResponseHeaders(404, -1); // Not Found
        }
    }

    private void handleLocationsRequest(HttpExchange exchange, String method, String query) throws IOException {
        if ("POST".equalsIgnoreCase(method)) {
            String body = new String(exchange.getRequestBody().readAllBytes());
            System.err.println(body);
            double lat = extractNumber(body, "\"lat\":");
            double lng = extractNumber(body, "\"lng\":");
            String categoryStr = extractString(body, "\"category\":");
            Category category = Category.fromLabel(categoryStr);
            System.err.println("Received coordinates: " + lat + ", " + lng + ", category:" + categoryStr);
            if (category == Category.GREEN_BUILDINGS) {
                CompletableFuture<List<GreenBuilding>> future = CompletableFuture.supplyAsync(
                        () -> APIController.getNearbyGreenBuildings(new GeoPoint(lat, lng), 10),
                        WORKER
                );
                List<GreenBuilding> nearbyBuildings;
                try {
                    nearbyBuildings = future.get(GET_NEARBY_TIMEOUT_SECONDS, TimeUnit.SECONDS);
                } catch (TimeoutException te) {
                    System.err.println("Timeout while fetching nearby buildings: " + te);
                    nearbyBuildings = List.of();
                } catch (ExecutionException ee) {
                    System.err.println("Exception in getNearbyGreenBuildings: " + ee.getCause());
                    ee.getCause().printStackTrace();
                    sendError(exchange, 500, "Internal server error");
                    return;
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                    sendError(exchange, 500, "Request interrupted");
                    return;
                }
                StringBuilder nearbyBuildingsJson = new StringBuilder("[");
                for (int i = 0; i < nearbyBuildings.size(); i++) {
                    GreenBuilding gb = nearbyBuildings.get(i);
                    double distance = new GeoPoint(lat, lng).distanceTo(gb.getLocation());
                    String savedStatus = AuthController.getCurrentUser(getSessionTokenFromCookies(exchange)).hasSavedBuilding(gb.getId()) ? "saved" : "unsaved";
                    nearbyBuildingsJson.append(makeLoc(gb.getId(), gb.getLocation().getLatitude(), gb.getLocation().getLongitude(), gb.getName(), gb.getDescription(), distance, category.getLabel(), savedStatus));
                    if (i < nearbyBuildings.size() - 1) {
                        nearbyBuildingsJson.append(",");
                    }
                }
                nearbyBuildingsJson.append("]");
                byte[] respBytes = nearbyBuildingsJson.toString().getBytes();
                exchange.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
                exchange.sendResponseHeaders(200, respBytes.length);
                try (OutputStream os = exchange.getResponseBody()) {
                    os.write(respBytes);
                }
            } else if (category == Category.RECYCLING_BINS) {
                CompletableFuture<List<source_packages.entity.RecyclingBin>> future = CompletableFuture.supplyAsync(
                        () -> APIController.getNearbyRecyclingBins(new GeoPoint(lat, lng), 10),
                        WORKER
                );
                List<source_packages.entity.RecyclingBin> nearbyBins;
                try {
                    nearbyBins = future.get(GET_NEARBY_TIMEOUT_SECONDS, TimeUnit.SECONDS);
                } catch (TimeoutException te) {
                    System.err.println("Timeout while fetching nearby bins: " + te);
                    nearbyBins = List.of();
                } catch (ExecutionException ee) {
                    System.err.println("Exception in getNearbyRecyclingBins: " + ee.getCause());
                    ee.getCause().printStackTrace();
                    sendError(exchange, 500, "Internal server error");
                    return;
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                    sendError(exchange, 500, "Request interrupted");
                    return;
                }
                StringBuilder nearbyBinsJson = new StringBuilder("[");
                for (int i = 0; i < nearbyBins.size(); i++) {
                    source_packages.entity.RecyclingBin rb = nearbyBins.get(i);
                    double distance = new GeoPoint(lat, lng).distanceTo(rb.getLocation());
                    String savedStatus = AuthController.getCurrentUser(getSessionTokenFromCookies(exchange)).hasSavedBin(rb.getId()) ? "saved" : "unsaved";
                    nearbyBinsJson.append(makeLoc(rb.getId(), rb.getLocation().getLatitude(), rb.getLocation().getLongitude(), rb.getAddress(), rb.getDescription(), distance, category.getLabel(), savedStatus));
                    if (i < nearbyBins.size() - 1) {
                        nearbyBinsJson.append(",");
                    }
                }
                nearbyBinsJson.append("]");
                byte[] respBytes = nearbyBinsJson.toString().getBytes();
                exchange.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
                exchange.sendResponseHeaders(200, respBytes.length);
                try (OutputStream os = exchange.getResponseBody()) {
                    os.write(respBytes);
                }
            } else if (category == Category.GREEN_TRAILS) {
                CompletableFuture<List<source_packages.entity.Trail>> future = CompletableFuture.supplyAsync(
                        () -> APIController.getNearbyTrails(new GeoPoint(lat, lng), 10),
                        WORKER
                );
                List<source_packages.entity.Trail> nearbyTrails;
                try {
                    nearbyTrails = future.get(GET_NEARBY_TIMEOUT_SECONDS, TimeUnit.SECONDS);
                } catch (TimeoutException te) {
                    System.err.println("Timeout while fetching nearby trails: " + te);
                    nearbyTrails = List.of();
                } catch (ExecutionException ee) {
                    System.err.println("Exception in getNearbyTrails: " + ee.getCause());
                    ee.getCause().printStackTrace();
                    sendError(exchange, 500, "Internal server error");
                    return;
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                    sendError(exchange, 500, "Request interrupted");
                    return;
                }
                StringBuilder nearbyTrailsJson = new StringBuilder("[");
                for (int i = 0; i < nearbyTrails.size(); i++) {
                    Trail trail = nearbyTrails.get(i);
                    double distance = new GeoPoint(lat, lng).distanceTo(trail.nearestPoint);
                    String savedStatus = AuthController.getCurrentUser(getSessionTokenFromCookies(exchange)).hasSavedTrail(trail.getId()) ? "saved" : "unsaved";
                    nearbyTrailsJson.append(makeLocTrail(trail.getId(),trail.getCoordinates(), trail.getName(), trail.getDescription(), distance, trail.nearestPoint, category.getLabel(), savedStatus));
                    if (i < nearbyTrails.size() - 1) {
                        nearbyTrailsJson.append(",");
                    }
                }
                nearbyTrailsJson.append("]");
                byte[] respBytes = nearbyTrailsJson.toString().getBytes();
                exchange.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
                exchange.sendResponseHeaders(200, respBytes.length);
                try (
                    OutputStream os = exchange.getResponseBody()) {
                    os.write(respBytes);
                }
            } else {
                sendError(exchange, 400, "Invalid category");
            }
        } else {
            exchange.sendResponseHeaders(405, -1);
        }
    }

    // Simple helper to extract numeric value from JSON string
    private double extractNumber(String text, String key) {
        int idx = text.indexOf(key);
        if (idx == -1) return 0;
        int start = idx + key.length();
        int end = start;
        while (end < text.length() && (Character.isDigit(text.charAt(end)) || text.charAt(end) == '.' || text.charAt(end) == '-')) {
            end++;
        }
        try {
            return Double.parseDouble(text.substring(start, end));
        } catch (Exception e) {
            return 0;
        }
    }

    private String extractString(String text, String key) {
        int idx = text.indexOf(key);
        if (idx == -1) return "";
        int start = idx + key.length() + 1;
        int end = start;
        while (end < text.length() && (text.charAt(end) != ',' ) && (text.charAt(end) != '\"')) {
            end++;
        }
        try {
            return text.substring(start, end);
        } catch (Exception e) {
            return "";
        }
    }

    // Helper to construct a small JSON object manually
    private String makeLoc(String Id, double lat, double lng, String title, String description, double distance, String category, String saved) {
        return String.format("{\"id\":\"%s\",\"lat\":%.6f,\"lng\":%.6f,\"title\":\"%s\",\"description\":\"%s\", \"distance\":%.2f, \"category\":\"%s\", \"saved\":\"%s\"}", Id, lat, lng, title, description, distance, category, saved);
    }

    private String makeLocTrail(String Id, List<List<GeoPoint>> locations, String title, String description, double distance, GeoPoint nearestPoint, String category, String saved) {
        StringBuilder locArray = new StringBuilder("{\"id\":\"" + Id + "\",\"coordinates\": [");
        for (int i = 0; i < locations.size(); i++) {
            List<GeoPoint> segment = locations.get(i);
            locArray.append("[");
            for (int j = 0; j < segment.size(); j++) {
                GeoPoint gp = segment.get(j);
                locArray.append(String.format("{\"lat\":%.6f,\"lng\":%.6f}", gp.getLatitude(), gp.getLongitude()));
                if (j < segment.size() - 1) {
                    locArray.append(",");
                }
            }
            locArray.append("]");
            if (i < locations.size() - 1) {
                locArray.append(",");
            }
        }
        locArray.append("]");
        locArray.append(",\"nearestPoint\":{\"lat\":").append(String.format("%.6f", nearestPoint.getLatitude())).append(",\"lng\":").append(String.format("%.6f", nearestPoint.getLongitude())).append("}");
        locArray.append(",\"title\":\"").append(title).append("\",\"description\":\"").append(description).append("\",\"distance\":").append(distance).append(",\"category\":\"").append(category).append("\",\"saved\":\"").append(saved).append("\"}");
        return locArray.toString();
    }

    private void sendError(HttpExchange exchange, int statusCode, String message) {
        try {
            byte[] payload = ("{\"error\":\"" + jsonEscape(message) + "\"}").getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
            exchange.sendResponseHeaders(statusCode, payload.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(payload);
            }
        } catch (IOException ioe) {
            // If we can't write the response, just log
            ioe.printStackTrace();
        }
    }

    // Minimal JSON string escaper (quotes, backslashes and control chars)
    private static String jsonEscape(String s) {
        if (s == null) return "";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '"': sb.append("\\\""); break;
                case '\\': sb.append("\\\\"); break;
                case '\b': sb.append("\\b"); break;
                case '\f': sb.append("\\f"); break;
                case '\n': sb.append("\\n"); break;
                case '\r': sb.append("\\r"); break;
                case '\t': sb.append("\\t"); break;
                default:
                    if (c < 0x20 || c > 0x7E) {
                        sb.append(String.format("\\u%04x", (int) c));
                    } else {
                        sb.append(c);
                    }
            }
        }
        return sb.toString();
    }
}
