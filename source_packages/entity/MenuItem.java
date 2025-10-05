package source_packages.entity;

public class MenuItem {
    private String title;
    private String path;  
    private String icon;

    public MenuItem(String title, String path, String icon) {
        this.title = title;
        this.path = path;
        this.icon = icon;
    }

    public String getTitle() {
        return title;
    }

    public String getPath() {
        return path;
    }

    public String getIcon() {
        return icon;
    }
}
