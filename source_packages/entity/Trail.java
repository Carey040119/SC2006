package source_packages.entity;

public class Trail {
    private String trailId;
    private String name;
    private GeoPoint location;
    private double length;
    private String difficulty;
    private int greeneryScore;

    public Trail(String trailId, String name, GeoPoint location, double length, String difficulty, int greeneryScore) {
        this.trailId = trailId;
        this.name = name;
        this.location = location;
        this.length = length;
        this.difficulty = difficulty;
        this.greeneryScore = greeneryScore;
    }

    public void viewDetails() {
        System.out.println("Trail: " + name + " | Difficulty: " + difficulty + " | Length: " + length + "km");
    }

    public void navigate() {
        // To be done
    }

    public String getName() { return name; }
}
