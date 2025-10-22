package source_packages.entity;

import java.util.List;

public class Trail {
    private String trailId;
    private String name;
    private List<List<GeoPoint>> locations;
    private String length;
    public GeoPoint nearestPoint; // used for sorting nearby trails

    public Trail(String trailId, String name, List<List<GeoPoint>> locations, String length) {
        this.trailId = trailId;
        this.name = name;
        this.locations = locations;
        this.length = length;
        // set default nearestPoint to first point of first segment
        this.nearestPoint = locations.get(0).get(0);
    }

    public void viewDetails() {
        System.out.println("Trail: " + name);
        System.out.println("Length: " + length + " meters");
        System.err.println("Coordinates: " + locations.toString());
    }

    public void navigate() {
        // To be done
    }

    public String getName() { return name; }
    public List<List<GeoPoint>> getCoordinates() { return locations; }
    public String getLength() { return length; }
    public String getId() { return trailId; }
    public String getDescription() { 
        try {
            double meters = Double.parseDouble(length);
            double km = meters / 1000.0;
            return String.format("Length: %.2f km", km);
        } catch (Exception e) {
            return "Length: " + length + " meters";
        }
    }
}
