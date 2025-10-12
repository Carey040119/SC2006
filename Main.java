import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import source_packages.boundary.HtmlHandler;
import source_packages.boundary.LocationHandler;
import source_packages.control.APIController;

public class Main {
    public static void main(String[] args) throws IOException {
        System.out.println("Starting initialization...");
        APIController.initAsync()
        .thenRun(() -> System.out.println("Initialization complete!"))
        .exceptionally(ex -> { ex.printStackTrace(); return null; });

        int port = 8080;
        HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);
        server.createContext("/", new HtmlHandler());
        server.createContext("/locations", new LocationHandler());
        server.setExecutor(null); // creates a default executor
        System.out.println("Server started at http://localhost:" + port);
        server.start();
    }
}


