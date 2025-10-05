package source_packages.entity;

public class MenuItem {

    private String title; 
    private String icon;  

    public MenuItem(String title, String icon) {
        this.title = title;
        this.icon = icon;
    }

    public void onClick(NavBar navbar) {
        System.out.println("Clicked on menu: " + title);
        navbar.navigateTo(this); 
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getIcon() {
        return icon;
    }

    public void setIcon(String icon) {
        this.icon = icon;
    }
}
