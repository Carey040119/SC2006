import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import source_packages.boundary.HtmlHandler;
import source_packages.boundary.LocationHandler;
import source_packages.control.APIController;
import source_packages.boundary.GreenCommunityAPIHandler;


public class Main {
    public static void main(String[] args) throws IOException {
        System.out.println("Starting initialization...");
        APIController.initAsyncForGreenBuildings()
        .thenRun(() -> System.out.println("Initialization of green buildings complete!"))
        .exceptionally(ex -> { ex.printStackTrace(); return null; });
        APIController.initAsyncForTrails()
        .thenRun(() -> System.out.println("Initialization of trails complete!"))
        .exceptionally(ex -> { ex.printStackTrace(); return null; });

        int port = 8080;
        HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);
        server.createContext("/", new HtmlHandler());
        server.createContext("/locations", new LocationHandler());
        server.setExecutor(null); // creates a default executor
        server.createContext("/api/photos", new GreenCommunityAPIHandler());
        server.createContext("/api/photos/like", new GreenCommunityAPIHandler());
        server.createContext("/api/photos/comment", new GreenCommunityAPIHandler());
        server.createContext("/api/photos/delete", new GreenCommunityAPIHandler());
        server.createContext("/api/photos/delete_comment", new GreenCommunityAPIHandler());
        server.createContext("/api/current_user", new GreenCommunityAPIHandler());

        System.out.println("Server started at http://localhost:" + port);
        server.start();
    }
}


