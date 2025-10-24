import com.sun.net.httpserver.HttpServer;
import java.net.InetAddress;
import java.io.IOException;
import java.net.InetSocketAddress;
import source_packages.boundary.HtmlHandler;
import source_packages.boundary.LocationHandler;
import source_packages.control.APIController;
import source_packages.boundary.GreenCommunityAPIHandler;
import source_packages.entity.Settings;


public class Main {
    static String url;
    public static void main(String[] args) throws IOException {
        System.out.println("Starting initialization...");
        APIController.initAsyncForGreenBuildings()
        .thenRun(() -> System.out.println("Initialization of green buildings complete!"))
        .exceptionally(ex -> { ex.printStackTrace(); return null; });
        APIController.initAsyncForTrails()
        .thenRun(() -> System.out.println("Initialization of trails complete!"))
        .exceptionally(ex -> { ex.printStackTrace(); return null; });

        int port = Settings.getPort();
        String lanIp = Settings.getLanIp();
        HttpServer server = HttpServer.create(new InetSocketAddress(lanIp, port), 0);
        server.createContext("/", new HtmlHandler());
        server.createContext("/locations", new LocationHandler());
        server.setExecutor(null); // creates a default executor
        server.createContext("/api/photos", new GreenCommunityAPIHandler());
        server.createContext("/api/photos/like", new GreenCommunityAPIHandler());
        server.createContext("/api/photos/comment", new GreenCommunityAPIHandler());
        server.createContext("/api/photos/delete", new GreenCommunityAPIHandler());
        server.createContext("/api/photos/delete_comment", new GreenCommunityAPIHandler());
        server.createContext("/api/current_user", new GreenCommunityAPIHandler());
        url = Settings.getServerUrl();
        System.out.println("Server started at " + url);
        server.start();
    }
}


