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
    public String getTrailId() { return trailId; }
    public String getDescription() { return "Length: " + length + " meters"; }
}
