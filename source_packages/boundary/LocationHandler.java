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

import source_packages.control.APIController;
import source_packages.entity.GreenBuilding;
import source_packages.entity.GeoPoint;

public class LocationHandler implements HttpHandler {
    // Shared small executor for offloading potentially slow work (avoid blocking server worker threads)
    private static final ExecutorService WORKER = Executors.newCachedThreadPool();

    // Timeout in seconds for getNearbyGreenBuildings; tune as needed
    private static final long GET_NEARBY_TIMEOUT_SECONDS = 3;

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        if ("POST".equalsIgnoreCase(exchange.getRequestMethod())) {
            // Read request body (JSON: {"lat":1.23,"lng":103.45, "category":"Green Buildings"})
            String body = new String(exchange.getRequestBody().readAllBytes());
            System.err.println(body);
            // Extract lat/lng manually (basic parsing)
            double lat = extractNumber(body, "\"lat\":");
            double lng = extractNumber(body, "\"lng\":");
            String category = extractString(body, "\"category\":");

            System.err.println("Received coordinates: " + lat + ", " + lng + ", category:" + category);
            if (category.equals("Green Buildings")) {
                // Run getNearbyGreenBuildings off the server worker thread with a timeout to avoid indefinite blocking
                CompletableFuture<List<GreenBuilding>> future = CompletableFuture.supplyAsync(
                        () -> APIController.getNearbyGreenBuildings(new GeoPoint(lat, lng), 10),
                        WORKER
                );
            

                List<GreenBuilding> nearbyBuildings;
                try {
                    nearbyBuildings = future.get(GET_NEARBY_TIMEOUT_SECONDS, TimeUnit.SECONDS);
                } catch (TimeoutException te) {
                    // Timed out — return an empty array or a 503 depending on your desired behavior
                    System.err.println("Timeout while fetching nearby buildings: " + te);
                    nearbyBuildings = List.of(); // fallback to empty
                } catch (ExecutionException ee) {
                    // Exception thrown inside getNearbyGreenBuildings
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
                    nearbyBuildingsJson.append(makeLoc(gb.getLocation().getLatitude(), gb.getLocation().getLongitude(), gb.getName(), gb.getDescription(), distance, category));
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
            } else if (category.equals("Recycling Bins")) {
                // Handle Recycling Bins similarly
                CompletableFuture<List<source_packages.entity.RecyclingBin>> future = CompletableFuture.supplyAsync(
                        () -> APIController.getNearbyRecyclingBins(new GeoPoint(lat, lng), 10),
                        WORKER
                );

                List<source_packages.entity.RecyclingBin> nearbyBins;
                try {
                    nearbyBins = future.get(GET_NEARBY_TIMEOUT_SECONDS, TimeUnit.SECONDS);
                } catch (TimeoutException te) {
                    System.err.println("Timeout while fetching nearby bins: " + te);
                    nearbyBins = List.of(); // fallback to empty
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
                    nearbyBinsJson.append(makeLoc(rb.getLocation().getLatitude(), rb.getLocation().getLongitude(), rb.getAddress(), rb.getDescription(), distance, category));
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
            } else if (category.equals("Green Trails")) {
                // Handle Trails similarly
                CompletableFuture<List<source_packages.entity.Trail>> future = CompletableFuture.supplyAsync(
                        () -> APIController.getNearbyTrails(new GeoPoint(lat, lng), 10),
                        WORKER
                );

                List<source_packages.entity.Trail> nearbyTrails;
                try {
                    nearbyTrails = future.get(GET_NEARBY_TIMEOUT_SECONDS, TimeUnit.SECONDS);
                } catch (TimeoutException te) {
                    System.err.println("Timeout while fetching nearby trails: " + te);
                    nearbyTrails = List.of(); // fallback to empty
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
                    source_packages.entity.Trail trail = nearbyTrails.get(i);
                    double distance = new GeoPoint(lat, lng).distanceTo(trail.nearestPoint);
                    nearbyTrailsJson.append(makeLocTrail(trail.getCoordinates(), trail.getName(), trail.getDescription(), distance, trail.nearestPoint, category));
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
        while (end < text.length() && (Character.isAlphabetic(text.charAt(end)) || text.charAt(end) == ' ')) {
            end++;
        }
        try {
            return text.substring(start, end);
        } catch (Exception e) {
            return "";
        }
    }

    // Helper to construct a small JSON object manually
    private String makeLoc(double lat, double lng, String title, String description, double distance, String category) {
        return String.format("{\"lat\":%.6f,\"lng\":%.6f,\"title\":\"%s\",\"description\":\"%s\", \"distance\":%.2f, \"category\":\"%s\"}", lat, lng, title, description, distance, category);
    }

    private String makeLocTrail(List<List<GeoPoint>> locations, String title, String description, double distance, GeoPoint nearestPoint, String category) {
        StringBuilder locArray = new StringBuilder("{\"coordinates\": [");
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
        locArray.append(",\"title\":\"").append(title).append("\",\"description\":\"").append(description).append("\",\"distance\":").append(distance).append(",\"category\":\"").append(category).append("\"}");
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
