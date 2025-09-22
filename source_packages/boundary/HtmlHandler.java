package source_packages.boundary;

import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpExchange;
import java.io.OutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.nio.file.Path;
import java.io.InputStream;
import source_packages.control.AuthController;


public class HtmlHandler implements HttpHandler {
    private AuthController authController = new AuthController();
    @Override
    public void handle(HttpExchange exchange) throws IOException {
        String path = exchange.getRequestURI().getPath();
        Path filePath;

        if (path.equals("/") || path.equals("/index.html")) {
            filePath = Paths.get("public", "index.html");
            if (Files.exists(filePath)) {
                byte[] htmlBytes = Files.readAllBytes(filePath);
                exchange.getResponseHeaders().set("Content-Type", "text/html; charset=UTF-8");
                exchange.sendResponseHeaders(200, htmlBytes.length);
                OutputStream os = exchange.getResponseBody();
                os.write(htmlBytes);
                os.close();
            } else {
                send404(exchange);
            }
            return;
        } else if (path.equals("/redirect")) {
            // Accept POST, extract username/password, render second.html with values
            if ("POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                String form = readRequestBody(exchange);
                String username = "", password = "";
                for (String param : form.split("&")) {
                    String[] pair = param.split("=", 2);
                    if (pair.length == 2) {
                        if (pair[0].equals("username")) username = java.net.URLDecoder.decode(pair[1], "UTF-8");
                        if (pair[0].equals("password")) password = java.net.URLDecoder.decode(pair[1], "UTF-8");
                    }
                }
                // Authenticate using AuthController
                boolean authenticated = authController.authenticate(username, password);
                if (authenticated) {
                    Path secondHtmlPath = Paths.get("public", "second.html");
                    if (Files.exists(secondHtmlPath)) {
                        String html = new String(Files.readAllBytes(secondHtmlPath), "UTF-8")
                            .replace("${username}", escapeHtml(username))
                            .replace("${password}", escapeHtml(password));
                        exchange.getResponseHeaders().set("Content-Type", "text/html; charset=UTF-8");
                        exchange.sendResponseHeaders(200, html.getBytes().length);
                        OutputStream os = exchange.getResponseBody();
                        os.write(html.getBytes());
                        os.close();
                    } else {
                        send404(exchange);
                    }
                } else {
                    // Show error message on login page
                    Path indexHtmlPath = Paths.get("public", "index.html");
                    if (Files.exists(indexHtmlPath)) {
                        String html = new String(Files.readAllBytes(indexHtmlPath), "UTF-8");
                        // Insert error message (simple replace, assumes a placeholder in index.html)
                        html = html.replace("${error}", "<div style='color:red;'>Invalid username or password</div>");
                        exchange.getResponseHeaders().set("Content-Type", "text/html; charset=UTF-8");
                        exchange.sendResponseHeaders(200, html.getBytes().length);
                        OutputStream os = exchange.getResponseBody();
                        os.write(html.getBytes());
                        os.close();
                    } else {
                        send404(exchange);
                    }
                }
                return;
            } else {
                exchange.sendResponseHeaders(405, -1);
                exchange.close();
                return;
            }
        } else {
            filePath = null;
        }
    }

    private void send404(HttpExchange exchange) throws IOException {
        String notFound = "<h1>404 Not Found</h1>";
        exchange.getResponseHeaders().set("Content-Type", "text/html; charset=UTF-8");
        exchange.sendResponseHeaders(404, notFound.getBytes().length);
        OutputStream os = exchange.getResponseBody();
        os.write(notFound.getBytes());
        os.close();
    }

    private String readRequestBody(HttpExchange exchange) throws IOException {
        InputStream is = exchange.getRequestBody();
        StringBuilder sb = new StringBuilder();
        int i;
        while ((i = is.read()) != -1) {
            sb.append((char) i);
        }
        return sb.toString();
    }

    // Simple HTML escape
    private String escapeHtml(String s) {
        if (s == null) return "";
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                .replace("\"", "&quot;").replace("'", "&#39;");
    }
}