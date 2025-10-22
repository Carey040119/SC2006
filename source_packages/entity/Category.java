package source_packages.entity;

public enum Category {
    GREEN_BUILDINGS("Green Buildings"),
    RECYCLING_BINS("Recycling Bins"),
    GREEN_TRAILS("Green Trails");

    private final String label;
    Category(String label) { this.label = label; }
    public String getLabel() { return label; }
    public static Category fromLabel(String label) {
        for (Category c : Category.values()) {
            if (c.label.equals(label)) return c;
        }
        return null;
    }
}
