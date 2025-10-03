package source_packages.boundary;

import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpExchange;
import java.io.OutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.nio.file.Path;
import java.io.InputStream;
import source_packages.control.*;
import source_packages.entity.*;


public class HtmlHandler implements HttpHandler {
    private AuthController authController = new AuthController();
    @Override
    public void handle(HttpExchange exchange) throws IOException {
        String path = exchange.getRequestURI().getPath();
        String query = exchange.getRequestURI().getRawQuery();
        Path filePath;

        if (path.equals("/") || path.equals("/index.html")) {
            filePath = Paths.get("public", "index.html");
            if (Files.exists(filePath)) {
                String html = new String(Files.readAllBytes(filePath), "UTF-8");
                String errorMsg = "";
                if (query != null && query.startsWith("error=")) {
                    String error = query.substring(6); // after "error="
                    errorMsg = "<div style='color:red;'>" + escapeHtml(java.net.URLDecoder.decode(error, "UTF-8")) + "</div>";
                }
                html = html.replace("${error}", errorMsg);
                exchange.getResponseHeaders().set("Content-Type", "text/html; charset=UTF-8");
                exchange.sendResponseHeaders(200, html.getBytes().length);
                OutputStream os = exchange.getResponseBody();
                os.write(html.getBytes());
                os.close();
            } else {
                send404(exchange);
            }
            return;
        } else if (path.equals("/login")) {
            // Accept POST, extract email/password, render second.html with values
            if ("POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                String form = readRequestBody(exchange);
                String email = "", password = "";
                for (String param : form.split("&")) {
                    String[] pair = param.split("=", 2);
                    if (pair.length == 2) {
                        if (pair[0].equals("email")) email = java.net.URLDecoder.decode(pair[1], "UTF-8");
                        if (pair[0].equals("password")) password = java.net.URLDecoder.decode(pair[1], "UTF-8");
                    }
                }
                // Authenticate using AuthController
                boolean authenticated = authController.authenticate(email, password);
                if (authenticated) {
                    // redirect to second.html with email and password displayed
                    exchange.getResponseHeaders().set("Location", "/second.html");
                    exchange.sendResponseHeaders(302, -1);
                } else {
                    // Redirect to /index.html with error message
                    String errorMsg = java.net.URLEncoder.encode("Invalid username or password", "UTF-8");
                    exchange.getResponseHeaders().set("Location", "/index.html?error=" + errorMsg);
                    exchange.sendResponseHeaders(302, -1);
                }
                return;
            } else {
                exchange.sendResponseHeaders(405, -1);
                exchange.close();
                return;
            }
        } else if (path.equals("/register")) {
            // Accept POST, extract registration details, create new user
            if ("POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                String form = readRequestBody(exchange);
                String username = "", email = "", password = "";
                for (String param : form.split("&")) {
                    String[] pair = param.split("=", 2);
                    if (pair.length == 2) {
                        if (pair[0].equals("username")) username = java.net.URLDecoder.decode(pair[1], "UTF-8");
                        if (pair[0].equals("email")) email = java.net.URLDecoder.decode(pair[1], "UTF-8");
                        if (pair[0].equals("password")) password = java.net.URLDecoder.decode(pair[1], "UTF-8");
                    }
                }
                // validate input
                String errorMsg = null;
                if (!ValidationUtil.isValidEmail(email)) {
                    errorMsg = "Invalid email format.";
                } else if (!ValidationUtil.isValidPassword(password)) {
                    errorMsg = "Password must be at least 8 characters long and contain at least one digit.";
                }
                if (errorMsg != null) {
                    // Redirect to /index.html with error message
                    String encodedMsg = java.net.URLEncoder.encode(errorMsg, "UTF-8");
                    exchange.getResponseHeaders().set("Location", "/index.html?error=" + encodedMsg);
                    exchange.sendResponseHeaders(302, -1);
                    return;
                } else {
                    boolean registered = authController.register(username, email, password);
                    String msg;
                    if (registered) {
                        msg = "<div style='color:green;'>Registration successful! Please log in.</div>";
                    } else {
                        msg = "<div style='color:red;'>Registration failed. Email may already be in use.</div>";
                    }
                    String encodedMsg = java.net.URLEncoder.encode(msg, "UTF-8");
                    exchange.getResponseHeaders().set("Location", "/index.html?error=" + encodedMsg);
                    exchange.sendResponseHeaders(302, -1);
                }
                return;
            } else {
                exchange.sendResponseHeaders(405, -1);
                exchange.close();
                return;
            }
        } else if (path.equals("/second.html")) {
            User currentUser = AuthController.getCurrentUser();
            if(currentUser != null) {
                filePath = Paths.get("public", "second.html");
                if (Files.exists(filePath)) {
                    String html = new String(Files.readAllBytes(filePath), "UTF-8");
                    // Replace placeholders with actual values
                    String email = currentUser.getEmail();
                    String username = currentUser.getName();
                    String password = "********"; // Masked password
                    html = html.replace("${email}", escapeHtml(email));
                    html = html.replace("${username}", escapeHtml(username));
                    html = html.replace("${password}", escapeHtml(password));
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