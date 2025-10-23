package source_packages.control;
import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URL;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Scanner;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.sun.net.httpserver.HttpExchange;

import source_packages.entity.GeoPoint;
import source_packages.entity.GreenBuilding;
import source_packages.entity.RecyclingBin;
import source_packages.entity.Trail;
import static source_packages.control.SessionHelper.getSessionTokenFromCookies;

public class APIController {
    static List<GreenBuilding> green_buildings = new ArrayList<>();
    static List<RecyclingBin> recycling_bins = recycling_bins_geo_location();
    static List<Trail> trails = new ArrayList<>();

    public static CompletableFuture<Void> initAsyncForGreenBuildings() {
        return CompletableFuture.runAsync(() -> green_building_geo_location());
    }

    public static CompletableFuture<Void> initAsyncForTrails() {
        return CompletableFuture.runAsync(() -> trail_geo_location());
    }

    public static void green_building_geo_location() {
        String datasetId = "d_da116ef216e3fb501846e1c9faf7e683";
        String url = "https://api-open.data.gov.sg/v1/public/api/datasets/" + datasetId + "/poll-download";
        System.err.println("Fetching green building data from: " + url);
        HttpClient client = HttpClient.newHttpClient();
        boolean apiSuccess = false;
        try {
            HttpRequest initialRequest = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .timeout(java.time.Duration.ofSeconds(10))
                    .build();
            CompletableFuture<HttpResponse<String>> initialResponse = client.sendAsync(initialRequest, HttpResponse.BodyHandlers.ofString());
            initialResponse
                .whenComplete((resp, ex) -> {
                    if (ex != null) {
                        System.err.println("Initial request failed: " + ex);
                    } else {
                        System.err.println("Initial request completed.");
                    }
                })
                .thenCompose((HttpResponse<String> response) -> {
                    System.err.println("Processing initial response...");
                    if (response.statusCode() != 200 && response.statusCode() != 201) {
                        System.out.println("Status code: " + response.statusCode());
                        System.out.println("Response body: " + response.body());
                        throw new RuntimeException("Failed to fetch poll-download data");
                    }
                    String body = response.body();
                    if (!body.contains("\"code\":0")) {
                        int errMsgStart = body.indexOf("\"errMsg\":\"") + 10;
                        int errMsgEnd = body.indexOf("\"", errMsgStart);
                        String errMsg = body.substring(errMsgStart, errMsgEnd);
                        throw new RuntimeException(errMsg);
                    }
                    int urlStart = body.indexOf("\"url\":\"") + 7;
                    int urlEnd = body.indexOf("\"", urlStart);
                    String fetchUrl = body.substring(urlStart, urlEnd);
                    HttpRequest dataRequest = HttpRequest.newBuilder()
                            .uri(URI.create(fetchUrl))
                            .timeout(java.time.Duration.ofSeconds(10))
                            .build();
                    return client.sendAsync(dataRequest, HttpResponse.BodyHandlers.ofString());
                })
                .thenAccept(dataResponse -> {
                    if (dataResponse.statusCode() != 200) {
                        throw new RuntimeException("Failed to fetch inner data");
                    }
                    String dataBody = dataResponse.body();
                    JsonObject geojsonObj = JsonParser.parseString(dataBody).getAsJsonObject();
                    JsonArray features = geojsonObj.getAsJsonArray("features");
                    for (JsonElement featureElement : features) {
                        JsonObject feature = featureElement.getAsJsonObject();
                        JsonObject properties = feature.getAsJsonObject("properties");
                        String id = properties.has("Name") ? properties.get("Name").getAsString() : "";
                        String desc = properties.has("Description") ? properties.get("Description").getAsString() : "";
                        String buildingName = extractValue(desc, "<th>NAME</th>", "<td>", "</td>");
                        String award = extractValue(desc, "<th>AWARD</th>", "<td>", "</td>");
                        String postalCode = extractValue(desc, "<th>ADDRESSPOSTALCODE</th>", "<td>", "</td>");
                        JsonObject geometry = feature.getAsJsonObject("geometry");
                        String coordinates = geometry.getAsJsonArray("coordinates").toString();
                        green_buildings.add(new GreenBuilding(id, buildingName, postalCode, award, coordinates));
                    }
                    System.err.println("Fetched " + green_buildings.size() + " green buildings.");
                })
                .exceptionally(ex -> {
                    System.err.println("Exception in async chain: " + ex);
                    return null;
                })
                .join();
            apiSuccess = true;
        } catch (Exception e) {
            System.err.println("API request failed or timed out. Falling back to GreenMarkBuildingsGEOJSON.geojson.");
        }
        if (!apiSuccess || green_buildings.isEmpty()) {
            try {
                String geojsonPath = "database/GreenMarkBuildingsGEOJSON.geojson";
                StringBuilder sb = new StringBuilder();
                try (Scanner scanner = new Scanner(new java.io.File(geojsonPath))) {
                    while (scanner.hasNextLine()) {
                        sb.append(scanner.nextLine());
                    }
                }
                String geojson = sb.toString();
                JsonObject geojsonObj = JsonParser.parseString(geojson).getAsJsonObject();
                JsonArray features = geojsonObj.getAsJsonArray("features");
                for (JsonElement featureElement : features) {
                    JsonObject feature = featureElement.getAsJsonObject();
                    JsonObject properties = feature.getAsJsonObject("properties");
                    String id = properties.has("Name") ? properties.get("Name").getAsString() : "";
                    String desc = properties.has("Description") ? properties.get("Description").getAsString() : "";
                    String buildingName = extractValue(desc, "<th>NAME</th>", "<td>", "</td>");
                    String award = extractValue(desc, "<th>AWARD</th>", "<td>", "</td>");
                    String postalCode = extractValue(desc, "<th>ADDRESSPOSTALCODE</th>", "<td>", "</td>");
                    JsonObject geometry = feature.getAsJsonObject("geometry");
                    String coordinates = geometry.getAsJsonArray("coordinates").toString();
                    green_buildings.add(new GreenBuilding(id, buildingName, postalCode, award, coordinates));
                }
                System.err.println("Loaded " + green_buildings.size() + " green buildings from GreenMarkBuildingsGEOJSON.geojson.");
            } catch (Exception e) {
                System.err.println("Failed to load GreenMarkBuildingsGEOJSON.geojson: " + e);
            }
        }
    }


    public static List<RecyclingBin> recycling_bins_geo_location() {
        List<RecyclingBin> bins = new ArrayList<>();
        try {
            String geojsonPath = "database/RecyclingBins.geojson";
            StringBuilder sb = new StringBuilder();
            try (Scanner scanner = new Scanner(new java.io.File(geojsonPath))) {
                while (scanner.hasNextLine()) {
                    sb.append(scanner.nextLine());
                }
            }
            String geojson = sb.toString();
            JsonObject geojsonObj = JsonParser.parseString(geojson).getAsJsonObject();
            JsonArray features = geojsonObj.getAsJsonArray("features");
            for (int i = 0; i < features.size(); i++) {
                JsonObject feature = features.get(i).getAsJsonObject();
                JsonObject geometry = feature.getAsJsonObject("geometry");
                JsonArray coordsArr = geometry.getAsJsonArray("coordinates");
                double lng = coordsArr.get(0).getAsDouble();
                double lat = coordsArr.get(1).getAsDouble();
                JsonObject properties = feature.getAsJsonObject("properties");
                String id = properties.has("Name") ? properties.get("Name").getAsString() : "";
                String descTable = properties.has("Description") ? properties.get("Description").getAsString() : "";
                String name = extractValue(descTable, "<th>NAME</th>", "<td>", "</td>");
                String block = extractValue(descTable, "<th>ADDRESSBLOCKHOUSENUMBER</th>", "<td>", "</td>");
                String street = extractValue(descTable, "<th>ADDRESSSTREETNAME</th>", "<td>", "</td>");
                String description = extractValue(descTable, "<th>DESCRIPTION</th>", "<td>", "</td>");
                String postal = extractValue(descTable, "<th>ADDRESSPOSTALCODE</th>", "<td>", "</td>");
                String address = (block + " " + street).trim();
                GeoPoint location = new GeoPoint(lat, lng);
                RecyclingBin bin = new RecyclingBin(id, name, address, postal, description, location);
                bins.add(bin);
            }
            System.err.println("Loaded " + bins.size() + " recycling bins from GeoJSON.");
        } catch (Exception e) {
            e.printStackTrace();
        }
        return bins;
    }

    public static void trail_geo_location() {
        String datasetId = "d_af948e3f29cd12bc8b0caea19ae68286";
        String url = "https://api-open.data.gov.sg/v1/public/api/datasets/" + datasetId + "/poll-download";
        HttpClient client = HttpClient.newHttpClient();
        boolean apiSuccess = false;
        try {
            HttpRequest initialRequest = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .timeout(java.time.Duration.ofSeconds(10))
                    .build();
            System.err.println("Fetching trail data from: " + url);
            CompletableFuture<HttpResponse<String>> initialResponse = client.sendAsync(initialRequest, HttpResponse.BodyHandlers.ofString());
            initialResponse.thenCompose(response -> {
                if (response.statusCode() != 200 && response.statusCode() != 201) {
                    System.err.println("Status code: " + response.statusCode());
                    System.err.println("Response body: " + response.body());
                    throw new RuntimeException("Failed to fetch poll-download data");
                }
                String body = response.body();
                int codeIdx = body.indexOf("\"code\":");
                int code = -1;
                if (codeIdx != -1) {
                    int codeStart = codeIdx + 7;
                    int codeEnd = body.indexOf(",", codeStart);
                    if (codeEnd == -1) codeEnd = body.length();
                    String codeStr = body.substring(codeStart, codeEnd).replaceAll("[^0-9]", "");
                    try { code = Integer.parseInt(codeStr); } catch (Exception e) { code = -1; }
                }
                if (code != 0) {
                    int errIdx = body.indexOf("\"errMsg\":\"");
                    String errMsg = "Unknown error";
                    if (errIdx != -1) {
                        int errStart = errIdx + 10;
                        int errEnd = body.indexOf("\"", errStart);
                        if (errEnd != -1) {
                            errMsg = body.substring(errStart, errEnd);
                        }
                    }
                    throw new RuntimeException(errMsg);
                }
                int urlIdx = body.indexOf("\"url\":\"");
                String fetchUrl = null;
                if (urlIdx != -1) {
                    int urlStart = urlIdx + 7;
                    int urlEnd = body.indexOf("\"", urlStart);
                    if (urlEnd != -1) {
                        fetchUrl = body.substring(urlStart, urlEnd);
                    }
                }
                if (fetchUrl == null) throw new RuntimeException("No url found in response");
                HttpRequest dataRequest = HttpRequest.newBuilder()
                        .uri(URI.create(fetchUrl))
                        .timeout(java.time.Duration.ofSeconds(10))
                        .build();
                return client.sendAsync(dataRequest, HttpResponse.BodyHandlers.ofString());
            }).thenAccept(dataResponse -> {
                if (dataResponse.statusCode() != 200) {
                    throw new RuntimeException("Failed to fetch inner data");
                }
                String dataBody = dataResponse.body();
                JsonObject geojsonObj = JsonParser.parseString(dataBody).getAsJsonObject();
                JsonArray features = geojsonObj.getAsJsonArray("features");
                for (JsonElement featureElement : features) {
                    JsonObject feature = featureElement.getAsJsonObject();
                    JsonObject properties = feature.getAsJsonObject("properties");
                    String name = properties.has("Name") ? properties.get("Name").getAsString() : "";
                    String id = properties.has("OBJECTID") ? properties.get("OBJECTID").getAsString() : "";
                    String length = properties.has("Shape_Length") ? properties.get("Shape_Length").getAsString() : "";
                    JsonObject geometry = feature.getAsJsonObject("geometry");
                    JsonArray coordsArr = geometry.getAsJsonArray("coordinates");

                    List<List<GeoPoint>> geoPointsList = new ArrayList<>();
                    if (coordsArr != null && coordsArr.size() > 0) {
                        // check if single coordinate array or nested
                        if (coordsArr.get(0).isJsonArray() && coordsArr.get(0).getAsJsonArray().get(0).isJsonArray()) {
                            // Nested arrays
                            for (JsonElement coordInnerArr : coordsArr) {
                                List<GeoPoint> geoPoints = new ArrayList<>();
                                
                                JsonArray innerArr = coordInnerArr.getAsJsonArray();
                                for (JsonElement coordElem : innerArr) {
                                    if (coordElem.isJsonArray()) {
                                        JsonArray pair = coordElem.getAsJsonArray();
                                        if (pair.size() >= 2) {
                                            double lng = pair.get(0).getAsDouble();
                                            double lat = pair.get(1).getAsDouble();
                                            geoPoints.add(new GeoPoint(lat, lng));
                                        }
                                    }
                                }
                                
                                if (!geoPoints.isEmpty()) {
                                    geoPointsList.add(geoPoints);
                                }
                            }
                        } else {
                            List<GeoPoint> geoPoints = new ArrayList<>();
                            for (JsonElement coordPairs : coordsArr) {
                                JsonArray pair = coordPairs.getAsJsonArray();
                                if (pair.size() >= 2) {
                                    double lng = pair.get(0).getAsDouble();
                                    double lat = pair.get(1).getAsDouble();
                                    geoPoints.add(new GeoPoint(lat, lng));
                                }
                            }
                            if (!geoPoints.isEmpty()) {
                                geoPointsList.add(geoPoints);
                            }
                        }
                    } else {
                        System.err.println("Warning: Feature with id " + id + " has no valid coordinates and will be skipped.");
                        continue;
                    }
                    Trail trail = new Trail("trail_" + id, name, geoPointsList, length);
                    trails.add(trail);
                }
                System.err.println("Fetched " + trails.size() + " trails.");
            }).exceptionally(ex -> {
                System.err.println("Exception in async chain: " + ex);
                return null;
            }).join();
            apiSuccess = true;
        } catch (Exception e) {
            System.err.println("API request failed or timed out. Falling back to NatureWays.geojson.");
        }
        if (!apiSuccess || trails.isEmpty()) {
            try {
                String geojsonPath = "database/NatureWays.geojson";
                StringBuilder sb = new StringBuilder();
                try (Scanner scanner = new Scanner(new java.io.File(geojsonPath))) {
                    while (scanner.hasNextLine()) {
                        sb.append(scanner.nextLine());
                    }
                }
                String geojson = sb.toString();
                JsonObject geojsonObj = JsonParser.parseString(geojson).getAsJsonObject();
                JsonArray features = geojsonObj.getAsJsonArray("features");
                for (JsonElement featureElement : features) {
                    JsonObject feature = featureElement.getAsJsonObject();
                    JsonObject properties = feature.getAsJsonObject("properties");
                    String name = properties.has("Name") ? properties.get("Name").getAsString() : "";
                    String id = properties.has("OBJECTID") ? properties.get("OBJECTID").getAsString() : "";
                    String length = properties.has("Shape_Length") ? properties.get("Shape_Length").getAsString() : "";
                    JsonObject geometry = feature.getAsJsonObject("geometry");
                    JsonArray coordsArr = geometry.getAsJsonArray("coordinates");
                    // Robustly extract coordinate pairs
                    List<List<GeoPoint>> geoPointsList = new ArrayList<>();
                    if (coordsArr != null && coordsArr.size() > 0) {
                        // check if single coordinate array or nested
                        if (coordsArr.get(0).isJsonArray() && coordsArr.get(0).getAsJsonArray().get(0).isJsonArray()) {
                            // Nested arrays
                            for (JsonElement coordInnerArr : coordsArr) {
                                List<GeoPoint> geoPoints = new ArrayList<>();
                                
                                JsonArray innerArr = coordInnerArr.getAsJsonArray();
                                for (JsonElement coordElem : innerArr) {
                                    if (coordElem.isJsonArray()) {
                                        JsonArray pair = coordElem.getAsJsonArray();
                                        if (pair.size() >= 2) {
                                            double lng = pair.get(0).getAsDouble();
                                            double lat = pair.get(1).getAsDouble();
                                            geoPoints.add(new GeoPoint(lat, lng));
                                        }
                                    }
                                }
                                
                                if (!geoPoints.isEmpty()) {
                                    geoPointsList.add(geoPoints);
                                }
                            }
                        } else {
                            List<GeoPoint> geoPoints = new ArrayList<>();
                            for (JsonElement coordPairs : coordsArr) {
                                JsonArray pair = coordPairs.getAsJsonArray();
                                if (pair.size() >= 2) {
                                    double lng = pair.get(0).getAsDouble();
                                    double lat = pair.get(1).getAsDouble();
                                    geoPoints.add(new GeoPoint(lat, lng));
                                }
                            }
                            if (!geoPoints.isEmpty()) {
                                geoPointsList.add(geoPoints);
                            }
                        }
                    } else {
                        System.err.println("Warning: Feature with id " + id + " has no valid coordinates and will be skipped.");
                        continue;
                    }
                    Trail trail = new Trail("trail_" + id, name, geoPointsList, length);
                    trails.add(trail);
                }
                System.err.println("Loaded " + trails.size() + " trails from NatureWays.geojson.");
            } catch (Exception e) {
                System.err.println("Failed to load NatureWays.geojson: " + e);
            }
        }
    }

    // Helper method to extract value between markers
    private static String extractValue(String source, String thTag, String tdStart, String tdEnd) {
        int thIndex = source.indexOf(thTag);
        if (thIndex == -1) return "";
        int tdStartIndex = source.indexOf(tdStart, thIndex);
        if (tdStartIndex == -1) return "";
        tdStartIndex += tdStart.length();
        int tdEndIndex = source.indexOf(tdEnd, tdStartIndex);
        if (tdEndIndex == -1 || tdEndIndex < tdStartIndex || tdStartIndex < 0 || tdEndIndex > source.length()) return "";
        try {
            return source.substring(tdStartIndex, tdEndIndex).trim();
        } catch (Exception e) {
            System.err.println("extractValue: Invalid substring indices for tags " + thTag + " in source. Returning empty string.");
            return "";
        }
    }

    public static List<GreenBuilding> getNearbyGreenBuildings(GeoPoint userLocation, int maxResults) {
        List<GreenBuilding> nearbyBuildings = new ArrayList<>(green_buildings);
        // Sort nearbyBuildings by distance
        nearbyBuildings.sort((a, b) -> {
            double da = userLocation.distanceTo(a.getLocation());
            double db = userLocation.distanceTo(b.getLocation());
            return Double.compare(da, db);
        });
        // Remove duplicates based on coordinates
        Set<String> uniqueCoords = new HashSet<>();
        List<GreenBuilding> dedupedBuildings = new ArrayList<>();
        for (GreenBuilding building : nearbyBuildings) {
            GeoPoint loc = building.getLocation();
            String key = loc.getLatitude() + "," + loc.getLongitude();
            if (uniqueCoords.add(key)) {
                dedupedBuildings.add(building);
            }
        }
        if (dedupedBuildings.size() > maxResults) {
            return dedupedBuildings.subList(0, maxResults);
        }
        return dedupedBuildings;
    }

    public static List<RecyclingBin> getNearbyRecyclingBins(GeoPoint userLocation, int maxResults) {
        List<RecyclingBin> nearbyBins = new ArrayList<>(recycling_bins);
        // Sort nearbyBins by distance
        nearbyBins.sort((a, b) -> {
            double da = userLocation.distanceTo(a.getLocation());
            double db = userLocation.distanceTo(b.getLocation());
            return Double.compare(da, db);
        });
        if (nearbyBins.size() > maxResults) {
            return nearbyBins.subList(0, maxResults);
        }
        return nearbyBins;
    }

    public static List<Trail> getNearbyTrails(GeoPoint userLocation, int maxResults) {
        List<Trail> nearbyTrails = new ArrayList<>(trails);
        // Sort nearbyTrails by distance to the shortest point in each trail
        for (Trail trail : nearbyTrails) {
            double minDist = Double.MAX_VALUE;
            GeoPoint nearestPoint = null;
            for (List<GeoPoint> segment : trail.getCoordinates()) {
                for (GeoPoint point : segment) {
                    double dist = userLocation.distanceTo(point);
                    if (dist < minDist) {
                        minDist = dist;
                        nearestPoint = point;
                    }
                }
            }
            trail.nearestPoint = nearestPoint;
        }

        nearbyTrails.sort((a, b) -> {
            double da = userLocation.distanceTo(a.nearestPoint);
            double db = userLocation.distanceTo(b.nearestPoint);
            return Double.compare(da, db);
        });
        if (nearbyTrails.size() > maxResults) {
            return nearbyTrails.subList(0, maxResults);
        }

        return nearbyTrails;
    }

    public static List<GreenBuilding> getUserSavedBuildings(HttpExchange exchange) {
        String savedGreenBuildings = AuthController.getCurrentUser(getSessionTokenFromCookies(exchange)).getSavedBuildings();
        List<GreenBuilding> savedBuildings = new ArrayList<>();
        if (savedGreenBuildings == null || savedGreenBuildings.isEmpty()) {
            return savedBuildings;
        }
        String[] buildingIds = savedGreenBuildings.split(";");
        for (String bId : buildingIds) {
            for (GreenBuilding building : green_buildings) {
                if (building.getId().equals(bId.trim())) {
                    savedBuildings.add(building);
                    break;
                }
            }
        }
        return savedBuildings;
    }

    public static List<Trail> getUserSavedTrails(HttpExchange exchange) {
        String savedGreenTrails = AuthController.getCurrentUser(getSessionTokenFromCookies(exchange)).getSavedTrails();
        List<Trail> savedTrails = new ArrayList<>();
        if (savedGreenTrails == null || savedGreenTrails.isEmpty()) {
            return savedTrails;
        }
        String[] trailIds = savedGreenTrails.split(";");
        for (String tId : trailIds) {
            for (Trail trail : trails) {
                if (trail.getId().equals(tId.trim())) {
                    savedTrails.add(trail);
                    break;
                }
            }
        }
        return savedTrails;
    }

    public static List<RecyclingBin> getUserSavedBins(HttpExchange exchange) {
        String savedRecyclingBins = AuthController.getCurrentUser(getSessionTokenFromCookies(exchange)).getSavedBins();
        List<RecyclingBin> savedBins = new ArrayList<>();
        if (savedRecyclingBins == null || savedRecyclingBins.isEmpty()) {
            return savedBins;
        }
        String[] binIds = savedRecyclingBins.split(";");
        for (String binId : binIds) {
            for (RecyclingBin bin : recycling_bins) {
                if (bin.getId().equals(binId.trim())) {
                    savedBins.add(bin);
                    break;
                }
            }
        }
        return savedBins;
    }
}
