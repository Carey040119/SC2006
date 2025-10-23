package source_packages.entity;

public class GreenBuilding {
    private String id;
    private String name;
    private GeoPoint location;
    private String postalCode;
    private String award;

    public GreenBuilding(String id, String buildingName, String postalCode, String award, String coordinates) {
        this.id = id;
        this.name = buildingName;
        this.postalCode = postalCode;
        this.award = award;
        setCoordinates(coordinates);
        // regex check id kml_2812
        if (!id.matches("kml_\\d+")) {
            System.err.println("Invalid Green Building ID format: " + id + " " + name + " " + postalCode + " " + award + " " + coordinates);
        }
    }

    public void viewDetails() {
        System.out.println("Green Building: " + name + " | Address: " + postalCode + " | Award: " + award);
    }

    public void navigate() {
        //To be done
    }
    public void setLocation(GeoPoint location) {
        this.location = location;
    }
    public void setCoordinates(String coordinates) {
        // Parse coordinates string to extract latitude and longitude
        String[] coords = coordinates.replaceAll("[\\[\\]\\s]", "").split(",");
        if (coords.length == 3) {
            try {
                double lon = Double.parseDouble(coords[0]);
                double lat = Double.parseDouble(coords[1]);
                this.location = new GeoPoint(lat, lon);
            } catch (NumberFormatException e) {
                e.printStackTrace();
                this.location = new GeoPoint(0, 0); // Default to (0,0) on parse error
            }
        } else {
            this.location = new GeoPoint(0, 0); // Default to (0,0) if format is unexpected
        }
    }
    public GeoPoint getLocation() {
        return location;
    }
    public String getName() {
        return name;
    }
    public String getDescription() {
        return String.format("Award: %s, Postal Code: %s", award, postalCode);
    }

    public String getId() {
        return id;
    }

}
