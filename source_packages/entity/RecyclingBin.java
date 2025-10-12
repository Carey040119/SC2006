package source_packages.entity;

public class RecyclingBin {
    private String name;
    private GeoPoint location;
    private String address;
    private String postalCode;
    private String description;

    public RecyclingBin(String name, String address, String postalCode, String description, GeoPoint location) {
        this.name = name;
        this.address = address;
        this.postalCode = postalCode;
        this.description = description;
        this.location = location;
    }

    public void viewDetails() {
        System.out.println("Recycling Bin: " + name + " | Address: " + address + ", " + postalCode);
    }

    public void setLocation(GeoPoint location) {
        this.location = location;
    }
    public GeoPoint getLocation() {
        return location;
    }
    public String getDescription() {
        return String.format("Name: %s, Description: %s", name, description);
    }
    public String getName() {
        return name;
    }
    public String getAddress() {
        return address;
    }
}
