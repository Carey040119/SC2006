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
import java.util.Arrays;



public class HtmlHandler implements HttpHandler {
    private AuthController authController = new AuthController();
    @Override
    public void handle(HttpExchange exchange) throws IOException {
        String path = exchange.getRequestURI().getPath();
        String query = exchange.getRequestURI().getRawQuery();

        // Serve style.css directly
        if (path.equals("/style.css")) {
            Path cssPath = Paths.get("public", "style.css");
            if (Files.exists(cssPath)) {
                byte[] cssBytes = Files.readAllBytes(cssPath);
                exchange.getResponseHeaders().set("Content-Type", "text/css; charset=UTF-8");
                exchange.sendResponseHeaders(200, cssBytes.length);
                OutputStream os = exchange.getResponseBody();
                os.write(cssBytes);
                os.close();
            } else {
                send404(exchange);
            }
            return;
        }
        if (path.startsWith("/uploads/")) {
            Path imagePath = Paths.get("public", path);
            if (!Files.exists(imagePath)) {
                imagePath = Paths.get(path.substring(1));
            }
            if (Files.exists(imagePath)) {
                String contentType = Files.probeContentType(imagePath);
                exchange.getResponseHeaders().set(
                    "Content-Type", 
                    contentType != null ? contentType : "application/octet-stream"
                );
                byte[] bytes = Files.readAllBytes(imagePath);
                exchange.sendResponseHeaders(200, bytes.length);
                try (OutputStream os = exchange.getResponseBody()) {
                    os.write(bytes);
                }
                return;
            } else {
                send404(exchange);
                return;
            }
        }

        // Index page
        if (path.equals("/") || path.equals("/index.html")) {
            Path masterPath = Paths.get("public", "master.html");
            Path contentPath = Paths.get("public", "index.html");
            if (Files.exists(masterPath) && Files.exists(contentPath)) {
                String masterHtml = new String(Files.readAllBytes(masterPath), "UTF-8");
                String contentHtml = new String(Files.readAllBytes(contentPath), "UTF-8");
                String errorMsg = "";
                if (query != null && query.startsWith("error=")) {
                    String error = query.substring(6); // after "error="
                    errorMsg = "<div style='color:red;'>" + escapeHtml(java.net.URLDecoder.decode(error, "UTF-8")) + "</div>";
                }
                contentHtml = contentHtml.replace("${error}", errorMsg);
                String finalHtml = masterHtml.replace("<!--CONTENT-->", contentHtml);
                finalHtml = finalHtml.replace("<a href=\"/profile\"", "<a href=\"/profile\" style=\"display:none;\"");
                exchange.getResponseHeaders().set("Content-Type", "text/html; charset=UTF-8");
                exchange.sendResponseHeaders(200, finalHtml.getBytes().length);
                OutputStream os = exchange.getResponseBody();
                os.write(finalHtml.getBytes());
                os.close();
            } else {
                send404(exchange);
            }
            return;
        }
        // Login handling
        else if (path.equals("/login")) {
            // Accept POST, extract email/password, render home.html with values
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
                    // redirect to home.html with email and password displayed
                    exchange.getResponseHeaders().set("Location", "/home");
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
        }
        // Registration handling
        else if (path.equals("/register")) {
            // Accept POST, extract registration details, create new user
            if ("POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                String form = readRequestBody(exchange);
                String username = "", email = "", password = "", confirmPassword = "";
                for (String param : form.split("&")) {
                    String[] pair = param.split("=", 2);
                    if (pair.length == 2) {
                        if (pair[0].equals("username")) username = java.net.URLDecoder.decode(pair[1], "UTF-8");
                        if (pair[0].equals("email")) email = java.net.URLDecoder.decode(pair[1], "UTF-8");
                        if (pair[0].equals("password")) password = java.net.URLDecoder.decode(pair[1], "UTF-8");
                        if (pair[0].equals("confirm_password")) confirmPassword = java.net.URLDecoder.decode(pair[1], "UTF-8");
                    }
                }
                // validate input
                String errorMsg = null;
                if (!ValidationUtil.isValidEmail(email)) {
                    errorMsg = "Invalid email format.";
                } else if (!ValidationUtil.isValidPassword(password)) {
                    errorMsg = "Password must be at least 8 characters long and contain at least one digit.";
                } else if (!password.equals(confirmPassword)) {
                    errorMsg = "Passwords do not match.";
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
        }
        // Home page after login
        else if (path.equals("/home")) {
            User currentUser = AuthController.getCurrentUser();
            if(currentUser != null) {
                Path masterPath = Paths.get("public", "master.html");
                Path navbarPath = Paths.get("public", "navbar.html");
                Path contentPath = Paths.get("public", "home.html");
                if (Files.exists(masterPath) && Files.exists(contentPath)) {
                    String masterHtml = new String(Files.readAllBytes(masterPath), "UTF-8");
                    String navbarHtml = new String(Files.readAllBytes(navbarPath), "UTF-8");
                    String contentHtml = new String(Files.readAllBytes(contentPath), "UTF-8");
                    String finalHtml = masterHtml.replace("<!--CONTENT-->", contentHtml);
                    finalHtml = finalHtml.replace("<!--NAVBAR-->", navbarHtml);
                    exchange.getResponseHeaders().set("Content-Type", "text/html; charset=UTF-8");
                    exchange.sendResponseHeaders(200, finalHtml.getBytes().length);
                    OutputStream os = exchange.getResponseBody();
                    os.write(finalHtml.getBytes());
                    os.close();
                } else {
                    send404(exchange);
                }
            }
            return;
        }
        // map_search.html
        else if (path.equals("/map_search")) {
            Path masterPath = Paths.get("public", "master.html");
            Path contentPath = Paths.get("public", "map_search.html");
            Path navbarPath = Paths.get("public", "navbar.html");
            if (Files.exists(masterPath) && Files.exists(contentPath)) {
                String masterHtml = new String(Files.readAllBytes(masterPath), "UTF-8");
                String contentHtml = new String(Files.readAllBytes(contentPath), "UTF-8");
                String navbarHtml = new String(Files.readAllBytes(navbarPath), "UTF-8");
                String finalHtml = masterHtml.replace("<!--CONTENT-->", contentHtml);
                finalHtml = finalHtml.replace("<!--NAVBAR-->", navbarHtml);
                exchange.getResponseHeaders().set("Content-Type", "text/html; charset=UTF-8");
                exchange.sendResponseHeaders(200, finalHtml.getBytes().length);
                OutputStream os = exchange.getResponseBody();
                os.write(finalHtml.getBytes());
                os.close();
            } else {
                send404(exchange);
            }
        }
        // green_community.html
        else if (path.equals("/green_community")) {
            Path masterPath = Paths.get("public", "master.html");
            Path contentPath = Paths.get("public", "green_community.html");
            Path navbarPath = Paths.get("public", "navbar.html");
            if (Files.exists(masterPath) && Files.exists(contentPath)) {
                String masterHtml = new String(Files.readAllBytes(masterPath), "UTF-8");
                String contentHtml = new String(Files.readAllBytes(contentPath), "UTF-8");
                String navbarHtml = new String(Files.readAllBytes(navbarPath), "UTF-8");
                String finalHtml = masterHtml.replace("<!--CONTENT-->", contentHtml);
                finalHtml = finalHtml.replace("<!--NAVBAR-->", navbarHtml);
                exchange.getResponseHeaders().set("Content-Type", "text/html; charset=UTF-8");
                exchange.sendResponseHeaders(200, finalHtml.getBytes().length);
                OutputStream os = exchange.getResponseBody();
                os.write(finalHtml.getBytes());
                os.close();
            } else {
                send404(exchange);
            }
        }
        else if (path.equals("/upload")) {
            if ("POST".equalsIgnoreCase(exchange.getRequestMethod())) {
        
                // 解析 multipart/form-data
                String contentType = exchange.getRequestHeaders().getFirst("Content-Type");
                if (contentType != null && contentType.contains("multipart/form-data")) {
                    String boundary = contentType.split("boundary=")[1];
                    InputStream is = exchange.getRequestBody();
                    byte[] bodyBytes = is.readAllBytes();
                    String body = new String(bodyBytes, "ISO-8859-1");
        
                    // 解析 caption
                    String caption = "";
                    if (body.contains("name=\"caption\"")) {
                        caption = body.split("name=\"caption\"")[1].split("\r\n\r\n")[1].split("\r\n")[0];
                    }
        
                    // 提取文件
                    String fileName = "uploaded_" + System.currentTimeMillis() + ".jpg";
                    String uploadsDir = "public/uploads/";
                    Files.createDirectories(Paths.get(uploadsDir));
        
                    int fileStart = body.indexOf("\r\n\r\n", body.indexOf("name=\"file\"")) + 4;
                    int fileEnd = body.indexOf(boundary, fileStart) - 6;
                    byte[] fileData = Arrays.copyOfRange(bodyBytes, fileStart, fileEnd);
        
                    Path filePath = Paths.get(uploadsDir + fileName);
                    Files.write(filePath, fileData);
        
                    // ✅ 获取当前登录用户名（未登录则 Anonymous）
                    String username = AuthController.getCurrentUser() != null
                        ? AuthController.getCurrentUser().getName()
                        : "Anonymous";
        
                    // ✅ 创建并保存照片对象
                    Photo newPhoto = new Photo(username, caption, "/uploads/" + fileName);
                    GreenPhotographyDatabase.uploadPhoto(newPhoto);
                }
        
                // 上传完成后跳转
                exchange.getResponseHeaders().set("Location", "/green_community");
                exchange.sendResponseHeaders(302, -1);
                return;
            } 
            else {
                // GET 请求 -> 显示上传界面
                Path masterPath = Paths.get("public", "master.html");
                Path contentPath = Paths.get("public", "upload.html");
                Path navbarPath = Paths.get("public", "navbar.html");
                if (Files.exists(masterPath) && Files.exists(contentPath)) {
                    String masterHtml = new String(Files.readAllBytes(masterPath), "UTF-8");
                    String contentHtml = new String(Files.readAllBytes(contentPath), "UTF-8");
                    String navbarHtml = new String(Files.readAllBytes(navbarPath), "UTF-8");
                    String finalHtml = masterHtml.replace("<!--CONTENT-->", contentHtml);
                    finalHtml = finalHtml.replace("<!--NAVBAR-->", navbarHtml);
                    exchange.getResponseHeaders().set("Content-Type", "text/html; charset=UTF-8");
                    exchange.sendResponseHeaders(200, finalHtml.getBytes().length);
                    OutputStream os = exchange.getResponseBody();
                    os.write(finalHtml.getBytes());
                    os.close();
                } else {
                    send404(exchange);
                }
            }
        }
        

        // contact_us.html
        else if (path.equals("/contact_us")) {
            Path masterPath = Paths.get("public", "master.html");
            Path contentPath = Paths.get("public", "contact_us.html");
            Path navbarPath = Paths.get("public", "navbar.html");
            if (Files.exists(masterPath) && Files.exists(contentPath)) {
                String masterHtml = new String(Files.readAllBytes(masterPath), "UTF-8");
                String contentHtml = new String(Files.readAllBytes(contentPath), "UTF-8");
                String navbarHtml = new String(Files.readAllBytes(navbarPath), "UTF-8");
                String finalHtml = masterHtml.replace("<!--CONTENT-->", contentHtml);
                finalHtml = finalHtml.replace("<!--NAVBAR-->", navbarHtml);
                exchange.getResponseHeaders().set("Content-Type", "text/html; charset=UTF-8");
                exchange.sendResponseHeaders(200, finalHtml.getBytes().length);
                OutputStream os = exchange.getResponseBody();
                os.write(finalHtml.getBytes());
                os.close();
            } else {
                send404(exchange);
            }
        }
        // profile.html
        else if (path.equals("/profile")) {
            User currentUser = AuthController.getCurrentUser();
            if(currentUser != null) {
                Path masterPath = Paths.get("public", "master.html");
                Path contentPath = Paths.get("public", "profile.html");
                Path navbarPath = Paths.get("public", "navbar.html");
                if (Files.exists(masterPath) && Files.exists(contentPath)) {
                    String masterHtml = new String(Files.readAllBytes(masterPath), "UTF-8");
                    String navbarHtml = new String(Files.readAllBytes(navbarPath), "UTF-8");
                    String contentHtml = new String(Files.readAllBytes(contentPath), "UTF-8");
                    contentHtml = contentHtml.replace("${email}", escapeHtml(currentUser.getEmail()));
                    contentHtml = contentHtml.replace("${username}", escapeHtml(currentUser.getName()));
                    contentHtml = contentHtml.replace("${password}", "********");
                    String finalHtml = masterHtml.replace("<!--CONTENT-->", contentHtml);
                    finalHtml = finalHtml.replace("<!--NAVBAR-->", navbarHtml);
                    exchange.getResponseHeaders().set("Content-Type", "text/html; charset=UTF-8");
                    exchange.sendResponseHeaders(200, finalHtml.getBytes().length);
                    OutputStream os = exchange.getResponseBody();
                    os.write(finalHtml.getBytes());
                    os.close();
                } else {
                    send404(exchange);
                }
            }
            send404(exchange);
        }
        // Logout handling
        else if (path.equals("/logout")) {
            authController.logout();
            exchange.getResponseHeaders().set("Location", "/index.html");
            exchange.sendResponseHeaders(302, -1);
            return;
        }
        else {
            send404(exchange);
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