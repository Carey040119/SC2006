package source_packages.boundary;  
import source_packages.entity.MenuItem;
import java.util.List;

public class NavBar {

    private List<MenuItem> menuItems; 
    private boolean profileIcon;      

    public NavBar(List<MenuItem> menuItems, boolean profileIcon) {
        this.menuItems = menuItems;
        this.profileIcon = profileIcon;
    }

    public void navigateTo(MenuItem menu) {
        System.out.println("Navigating to: " + menu.getTitle());
    }

    public List<MenuItem> getMenuItems() {
        return menuItems;
    }

    public void setMenuItems(List<MenuItem> menuItems) {
        this.menuItems = menuItems;
    }

    public boolean hasProfileIcon() {
        return profileIcon;
    }

    public void setProfileIcon(boolean profileIcon) {
        this.profileIcon = profileIcon;
    }
}
