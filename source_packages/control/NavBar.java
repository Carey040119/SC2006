package source_packages.control;

import source_packages.entity.MenuItem;
import java.util.Arrays;
import java.util.List;

public class NavBar {

    private final List<MenuItem> menuItems;
    private final boolean profileIcon;

    public NavBar(boolean profileIcon) {
        this.profileIcon = profileIcon;

        this.menuItems = Arrays.asList(
            new MenuItem("Home", "/home", "🏠"),
            new MenuItem("Map", "/map_search", "🗺️"),
            new MenuItem("Green Community", "/green_community", "🌱"),
            new MenuItem("Contact Us", "/contact_us", "📞")
        );
    }

    public List<MenuItem> getMenuItems() {
        return menuItems;
    }

    public boolean hasProfileIcon() {
        return profileIcon;
    }

    public String navigateTo(MenuItem menu) {
        System.out.println("Redirecting to: " + menu.getPath());
        return menu.getPath();
    }
}
