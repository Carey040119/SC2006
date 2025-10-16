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
import java.util.List;
import java.util.Scanner;
import java.util.concurrent.CompletableFuture;

import source_packages.entity.GeoPoint;
import source_packages.entity.GreenBuilding;
import source_packages.entity.RecyclingBin;


public class APIController {
    static List<GreenBuilding> green_buildings = new ArrayList<>();
    static List<RecyclingBin> recycling_bins = recycling_bins_geo_location();

    public static CompletableFuture<Void> initAsync() {
        return CompletableFuture.runAsync(() -> green_building_geo_location());
    }

    public static void green_building_geo_location() {
        String datasetId = "d_da116ef216e3fb501846e1c9faf7e683";
        String url = "https://api-open.data.gov.sg/v1/public/api/datasets/" + datasetId + "/poll-download";
        System.err.println("Fetching green building data from: " + url);
        HttpClient client = HttpClient.newHttpClient();
        try {
            HttpRequest initialRequest = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .timeout(java.time.Duration.ofSeconds(20)) // Add timeout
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
                    // Accept both 200 and 201 as successful responses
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
                            .build();

                    return client.sendAsync(dataRequest, HttpResponse.BodyHandlers.ofString());
                })
                .thenAccept(dataResponse -> {
                    if (dataResponse.statusCode() != 200) {
                        throw new RuntimeException("Failed to fetch inner data");
                    }
                    String dataBody = dataResponse.body();
                    

                    // Split features by "}," (end of each feature object)
                    String[] features = dataBody.split("\\},\\s*\\{");

                    for (int i = 0; i < features.length; i++) {
                        String feature = features[i];
                        // Extract properties object
                        String properties = extractJsonValue(feature, "\"properties\"");
                        // Extract Description field from properties
                        String desc = extractJsonValue(properties, "\"Description\"");
                        // Extract building name from Description HTML table
                        String buildingName = extractValue(desc, "<th>NAME<\\/th>", "<td>", "<\\/td>");
                        // Extract award
                        String award = extractValue(desc, "<th>AWARD<\\/th>", "<td>", "<\\/td>");
                        // Extract Postal Code
                        String postalCode = extractValue(desc, "<th>ADDRESSPOSTALCODE<\\/th>", "<td>", "<\\/td>");
                        // Extract geometry coordinates
                        String geometry = extractJsonValue(feature, "\"geometry\"");
                        String coordinates = extractJsonValue(geometry, "\"coordinates\"");
                        // add to green_buildings list
                        green_buildings.add(new GreenBuilding(buildingName, postalCode, award, coordinates));
                    }
                    System.err.println("Fetched " + green_buildings.size() + " green buildings.");
                })
                .exceptionally(ex -> {
                    System.err.println("Exception in async chain: " + ex);
                    ex.printStackTrace();
                    return null;
                })
                .join();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    // // get green building from GreenMarkBuildings.csv
    // private static List<GreenBuilding> getGreenBuildingFromCSV() {
    //     String csvFile = "database/GreenMarkBuildings.csv";
    //     List<GreenBuilding> greenBuildings = new ArrayList<>();

    //     try (Scanner scanner = new Scanner(new URL("file:" + csvFile).openStream())) {
    //         // Skip header line
    //         if (scanner.hasNextLine()) {
    //             scanner.nextLine();
    //         }
    //         while (scanner.hasNextLine()) {
    //             String line = scanner.nextLine();
    //             // take care of commas within quotes
    //             String[] parts = line.split(",(?=(?:[^\"]*\"[^\"]*\")*[^\"]*$)");
    //             if (parts.length >= 5) {
    //                 String name = parts[1].trim(); // Project_Name
    //                 // remove starting and ending quotes from name if any
    //                 name = name.replaceAll("^\"|\"$", "");
    //                 String address = parts[2].trim(); // Postal_Code
    //                 String rating = parts[3].trim(); // Rating
    //                 Date certification = parseDate(parts[11].trim()); // Certification_Date (DD/MM/YYYY)
    //                 Date expiryDate = parseDate(parts[12].trim()); // Expiry_Date (DD/MM/YYYY)
    //                 String type = parts[13].trim(); // Project_Type
    //                 Float GFA = parts[14].isEmpty() ? 0 : Float.parseFloat(parts[14].trim()); // GFA (sqm)

    //                 GreenBuilding gb = new GreenBuilding(name, address, rating, certification, expiryDate, type, GFA);
    //                 greenBuildings.add(gb);
    //             }
    //         }
    //         System.err.println("Loaded " + greenBuildings.size() + " green buildings from CSV.");
    //     } catch (IOException e) {
    //         e.printStackTrace();
    //     }
    //     return greenBuildings;
    // }

    // private static Date parseDate(String trim) {
    //     SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy");
    //     try {
    //         return sdf.parse(trim);
    //     } catch (ParseException e) {
    //         return null;
    //     }
    // }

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

            // Split by "type":"Feature" to get each feature
            String[] features = geojson.split("\"type\"\\s*:\\s*\"Feature\"");
            for (int i = 1; i < features.length; i++) { // skip first part (header)
                String feature = features[i];

                // Extract coordinates array
                String coordsStr = extractJsonValue(feature, "\"coordinates\"");
                double lng = 0, lat = 0;
                String[] coordsArr = coordsStr.replace("[", "").replace("]", "").split(",");
                if (coordsArr.length >= 2) {
                    lng = Double.parseDouble(coordsArr[0].trim());
                    lat = Double.parseDouble(coordsArr[1].trim());
                }

                // Extract Description field from properties
                String descTable = extractJsonValue(feature, "\"Description\"");
                // Extract NAME, ADDRESSBLOCKHOUSENUMBER, ADDRESSSTREETNAME, DESCRIPTION, ADDRESSPOSTALCODE from HTML table
                String name = extractValue(descTable, "<th>NAME<\\/th>", "<td>", "<\\/td>");
                String block = extractValue(descTable, "<th>ADDRESSBLOCKHOUSENUMBER<\\/th>", "<td>", "<\\/td>");
                String street = extractValue(descTable, "<th>ADDRESSSTREETNAME<\\/th>", "<td>", "<\\/td>");
                String description = extractValue(descTable, "<th>DESCRIPTION<\\/th>", "<td>", "<\\/td>");
                String postal = extractValue(descTable, "<th>ADDRESSPOSTALCODE<\\/th>", "<td>", "<\\/td>");
                String address = (block + " " + street).trim();
                GeoPoint location = new GeoPoint(lat, lng);
                RecyclingBin bin = new RecyclingBin(name, address, postal, description, location);
                bins.add(bin);
            }
            System.err.println("Loaded " + bins.size() + " recycling bins from GeoJSON.");
        } catch (Exception e) {
            e.printStackTrace();
        }
        return bins;
    }



    // Helper method to extract value between markers
    private static String extractValue(String source, String thTag, String tdStart, String tdEnd) {
        int thIndex = source.indexOf(thTag);
        if (thIndex == -1) return "";
        int tdStartIndex = source.indexOf(tdStart, thIndex);
        if (tdStartIndex == -1) return "";
        tdStartIndex += tdStart.length();
        int tdEndIndex = source.indexOf(tdEnd, tdStartIndex);
        if (tdEndIndex == -1) return "";
        return source.substring(tdStartIndex, tdEndIndex).trim();
    }

    // Helper method to extract JSON value by key
    private static String extractJsonValue(String json, String key) {
        int keyIndex = json.indexOf(key);
        if (keyIndex == -1) return "";
        int colonIndex = json.indexOf(":", keyIndex);
        if (colonIndex == -1) return "";
        int valueStart = colonIndex + 1;
        // Skip whitespace
        while (valueStart < json.length() && Character.isWhitespace(json.charAt(valueStart))) {
            valueStart++;
        }
        // Handle string value
        if (json.charAt(valueStart) == '\"') {
            int valueEnd = valueStart + 1;
            // Skip until closing quote that is not escaped
            while (valueEnd < json.length()) {
                if (json.charAt(valueEnd) == '\"' && json.charAt(valueEnd - 1) != '\\') {
                    break;
                }
                valueEnd++;
            }
            if (valueEnd == -1) return "";
            return json.substring(valueStart, valueEnd);
        }
        // Handle object/array value
        int braceStart = json.indexOf("{", valueStart);
        int braceEnd = json.indexOf("}", braceStart);
        if (braceStart != -1 && braceEnd != -1) {
            return json.substring(braceStart, braceEnd + 1);
        }
        int bracketStart = json.indexOf("[", valueStart);
        int bracketEnd = json.indexOf("]", bracketStart);
        if (bracketStart != -1 && bracketEnd != -1) {
            return json.substring(bracketStart, bracketEnd + 1);
        }
        // Fallback: extract until next commas
        int commaEnd = json.indexOf(",", valueStart);
        if (commaEnd == -1) commaEnd = json.length();
        return json.substring(valueStart, commaEnd).trim();
    }

    public static List<GreenBuilding> getNearbyGreenBuildings(GeoPoint userLocation, int maxResults) {
        List<GreenBuilding> nearbyBuildings = new ArrayList<>(green_buildings);
        System.err.println("Calculating distances from user location: " + userLocation);
        // Sort nearbyBuildings by distance
        nearbyBuildings.sort((a, b) -> {
            double da = userLocation.distanceTo(a.getLocation());
            double db = userLocation.distanceTo(b.getLocation());
            return Double.compare(da, db);
        });
        if (nearbyBuildings.size() > maxResults) {
            return nearbyBuildings.subList(0, maxResults);
        }
        return nearbyBuildings;
    }

    public static List<RecyclingBin> getNearbyRecyclingBins(GeoPoint userLocation, int maxResults) {
        List<RecyclingBin> nearbyBins = new ArrayList<>(recycling_bins);
        System.err.println("Calculating distances from user location: " + userLocation);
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

}
