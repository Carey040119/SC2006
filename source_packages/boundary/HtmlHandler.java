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
import static source_packages.control.SessionHelper.getSessionTokenFromCookies;

public class HtmlHandler implements HttpHandler {

    // Stub for email existence check
    private boolean emailExistsStub(String email) {
        return UserDatabaseController.getUserByEmail(email) != null;
    }

    private AuthController authController = new AuthController();

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        String path = exchange.getRequestURI().getPath();
        String query = exchange.getRequestURI().getRawQuery();
        String method = exchange.getRequestMethod();

        switch (path) {
            case "/style.css":
                handleCss(exchange);
                break;
            case "/":
            case "/index":
                handleIndexPage(exchange, method);
                break;
            case "/login":
                handleLogin(exchange, method);
                break;
            case "/register":
                handleRegister(exchange, method);
                break;
            case "/forget_password":
                handleForgetPassword(exchange, method);
                break;
            case "/reset_password":
                handleResetPassword(exchange, method, query);
                break;
            case "/home":
                handleHtmlPage(exchange, "home.html");
                break;
            case "/map_search":
                handleHtmlPage(exchange, "map_search.html");
                break;
            case "/green_community":
                handleHtmlPage(exchange, "green_community.html");
                break;
            case "/upload":
                handleUpload(exchange, method);
                break;
            case "/contact_us":
                handleHtmlPage(exchange, "contact_us.html");
                break;
            case "/profile":
                handleProfile(exchange);
                break;
            case "/logout": {
                String sessionToken = getSessionTokenFromCookies(exchange);
                if (sessionToken != null) {
                    authController.logout(sessionToken);
                    // Remove cookie by setting it expired
                    exchange.getResponseHeaders().add("Set-Cookie", "sessionToken=deleted; Path=/; Expires=Thu, 01 Jan 1970 00:00:00 GMT");
                }
                exchange.getResponseHeaders().set("Location", "/index");
                exchange.sendResponseHeaders(302, -1);
                break;
            }
            default:
                if (path.startsWith("/uploads/")) {
                    handleUploads(exchange, path);
                } else {
                    send404(exchange);
                }
                break;
        }
    }
    private void handleIndexPage(HttpExchange exchange, String method) throws IOException {
        String finalHtml = handleHtmlPage(exchange, "index.html", false, true);
        if (finalHtml == null) {
            return;
        }
        if (exchange.getRequestURI().getRawQuery() != null && exchange.getRequestURI().getRawQuery().contains("error=")) {
            String error = exchange.getRequestURI().getRawQuery().split("error=")[1];
            String decodedError = java.net.URLDecoder.decode(error, "UTF-8");
            String errorMsg = "<div>" + escapeHtml(decodedError) + "</div>";
            finalHtml = finalHtml.replace("${error}", errorMsg);
        } else {
            finalHtml = finalHtml.replace("${error}", "");
        }
        exchange.getResponseHeaders().set("Content-Type", "text/html; charset=UTF-8");
        exchange.sendResponseHeaders(200, finalHtml.getBytes().length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(finalHtml.getBytes());
        }
    }
    private void handleResetPassword(HttpExchange exchange, String method, String query) throws IOException {
        if ("POST".equalsIgnoreCase(method)) {
            String form = readRequestBody(exchange);
            String token = "", newPassword = "", confirmPassword = "";
            for (String param : form.split("&")) {
                String[] pair = param.split("=", 2);
                if (pair.length == 2) {
                    if (pair[0].equals("token")) token = java.net.URLDecoder.decode(pair[1], "UTF-8");
                    if (pair[0].equals("new_password")) newPassword = java.net.URLDecoder.decode(pair[1], "UTF-8");
                    if (pair[0].equals("confirm_password")) confirmPassword = java.net.URLDecoder.decode(pair[1], "UTF-8");
                }
            }
            String email = AuthController.getEmailFromResetToken(token);
            String errorMsg = null;
            if (email == null) {
                errorMsg = "Invalid or expired token.";
            } else if (!ValidationUtil.isValidPassword(newPassword)) {
                errorMsg = "Password must be at least 8 characters long and contain at least one digit.";
            } else if (!newPassword.equals(confirmPassword)) {
                errorMsg = "Passwords do not match.";
            }
            if (errorMsg != null) {
                String encodedMsg = java.net.URLEncoder.encode(errorMsg, "UTF-8");
                exchange.getResponseHeaders().set("Location", "/reset_password?token=" + java.net.URLEncoder.encode(token, "UTF-8") + "&error=" + encodedMsg);
                exchange.sendResponseHeaders(302, -1);
            } else {
                boolean changed = authController.changePassword(email, newPassword);
                String msg;
                if (changed) {
                    AuthController.removeResetToken(token);
                    msg = "Password reset successful! Please log in.";
                } else {
                    msg = "Password reset failed.";
                }
                String encodedMsg = java.net.URLEncoder.encode(msg, "UTF-8");
                exchange.getResponseHeaders().set("Location", "/index?error=" + encodedMsg);
                exchange.sendResponseHeaders(302, -1);
            }
        }
        else {
            String token = query.startsWith("token=") ? query.substring(6) : null;
            if (token != null && query.contains("&")) {
                token = token.split("&")[0];
            }
            if (token == null) {
                send404(exchange);
                return;
            }
            String email = AuthController.getEmailFromResetToken(token);
            if (email != null) {
                // Show reset password form
                String finalHtml = handleHtmlPage(exchange, "reset_password.html", false, true);
                if (finalHtml == null) {
                    return;
                }
                finalHtml = finalHtml.replace("${token}", escapeHtml(token));
                if (query.contains("error=")) {
                    String error = query.split("error=")[1];
                    String decodedError = java.net.URLDecoder.decode(error, "UTF-8");
                    String errorMsg = "<div>" + escapeHtml(decodedError) + "</div>";
                    finalHtml = finalHtml.replace("${error}", errorMsg);
                }
                exchange.getResponseHeaders().set("Content-Type", "text/html; charset=UTF-8");
                exchange.sendResponseHeaders(200, finalHtml.getBytes().length);
                try (OutputStream os = exchange.getResponseBody()) {
                    os.write(finalHtml.getBytes());
                }
            } else {
                send404(exchange);
            }
        }
    }

    // Handles forget password requests
    private void handleForgetPassword(HttpExchange exchange, String method) throws IOException {
        if ("POST".equalsIgnoreCase(method)) {
            String form = readRequestBody(exchange);
            String email = "";
            for (String param : form.split("&")) {
                String[] pair = param.split("=", 2);
                if (pair.length == 2 && pair[0].equals("email")) {
                    email = java.net.URLDecoder.decode(pair[1], "UTF-8");
                }
            }
            String errorMsg = null;
            if (!ValidationUtil.isValidEmail(email)) {
                errorMsg = "Invalid email format.";
            } else if (!emailExistsStub(email)) {
                errorMsg = "Email not found.";
            }
            if (errorMsg != null) {
                String encodedMsg = java.net.URLEncoder.encode(errorMsg, "UTF-8");
                exchange.getResponseHeaders().set("Location", "/forget_password?error=" + encodedMsg);
                exchange.sendResponseHeaders(302, -1);
            } else {
                // Send email with reset link
                AuthController.sendPasswordResetEmail(email);
                String msg = "A password reset link has been sent to your email.";
                String encodedMsg = java.net.URLEncoder.encode(msg, "UTF-8");
                exchange.getResponseHeaders().set("Location", "/forget_password?error=" + encodedMsg);
                exchange.sendResponseHeaders(302, -1);
            }
        } else {
            handleHtmlPage(exchange, "forget_password.html", false);
        }
    }
    
    private void handleCss(HttpExchange exchange) throws IOException {
        Path cssPath = Paths.get("public", "style.css");
        if (Files.exists(cssPath)) {
            byte[] cssBytes = Files.readAllBytes(cssPath);
            exchange.getResponseHeaders().set("Content-Type", "text/css; charset=UTF-8");
            exchange.sendResponseHeaders(200, cssBytes.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(cssBytes);
            }
        } else {
            send404(exchange);
        }
    }

    private void handleUploads(HttpExchange exchange, String path) throws IOException {
        String sessionToken = getSessionTokenFromCookies(exchange);
        User currentUser = AuthController.getCurrentUser(sessionToken);
        if(currentUser != null) {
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
            } else {
                send404(exchange);
            }
        } else {
            send404(exchange);
        }
    }

    private void handleLogin(HttpExchange exchange, String method) throws IOException {
        if ("POST".equalsIgnoreCase(method)) {
            String form = readRequestBody(exchange);
            String email = "", password = "";
            for (String param : form.split("&")) {
                String[] pair = param.split("=", 2);
                if (pair.length == 2) {
                    if (pair[0].equals("email")) email = java.net.URLDecoder.decode(pair[1], "UTF-8");
                    if (pair[0].equals("password")) password = java.net.URLDecoder.decode(pair[1], "UTF-8");
                }
            }
            String sessionToken = authController.authenticate(email, password);
            if (sessionToken != null) {
                // Set session token as cookie
                exchange.getResponseHeaders().add("Set-Cookie", "sessionToken=" + sessionToken + "; Path=/; HttpOnly");
                exchange.getResponseHeaders().set("Location", "/home");
                exchange.sendResponseHeaders(302, -1);
            } else {
                String errorMsg = java.net.URLEncoder.encode("Invalid username or password", "UTF-8");
                exchange.getResponseHeaders().set("Location", "/index?error=" + errorMsg);
                exchange.sendResponseHeaders(302, -1);
            }
        } else {
            exchange.sendResponseHeaders(405, -1);
        }
    }

    private void handleRegister(HttpExchange exchange, String method) throws IOException {
        if ("POST".equalsIgnoreCase(method)) {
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
            String errorMsg = null;
            if (!ValidationUtil.isValidEmail(email)) {
                errorMsg = "Invalid email format.";
            } else if (!ValidationUtil.isValidPassword(password)) {
                errorMsg = "Password must be at least 8 characters long and contain at least one digit.";
            } else if (!password.equals(confirmPassword)) {
                errorMsg = "Passwords do not match.";
            }
            if (errorMsg != null) {
                String encodedMsg = java.net.URLEncoder.encode(errorMsg, "UTF-8");
                exchange.getResponseHeaders().set("Location", "/index?error=" + encodedMsg);
                exchange.sendResponseHeaders(302, -1);
            } else {
                boolean registered = authController.register(username, email, password);
                String msg;
                if (registered) {
                    msg = "Registration successful! Please log in.";
                } else {
                    msg = "Registration failed. Email may already be in use.";
                }
                String encodedMsg = java.net.URLEncoder.encode(msg, "UTF-8");
                exchange.getResponseHeaders().set("Location", "/index?error=" + encodedMsg);
                exchange.sendResponseHeaders(302, -1);
            }
        } else {
            exchange.sendResponseHeaders(405, -1);
        }
    }

    private void handleHtmlPage(HttpExchange exchange, String page) throws IOException {
        handleHtmlPage(exchange, page, true);
    }

    private void handleHtmlPage(HttpExchange exchange, String page, boolean checkUser) throws IOException {
        handleHtmlPage(exchange, page, checkUser, false);
    }

    private String handleHtmlPage(HttpExchange exchange, String page, boolean checkUser, boolean needReplaceContent) throws IOException {
        String sessionToken = getSessionTokenFromCookies(exchange);
        User currentUser = AuthController.getCurrentUser(sessionToken);
        if(currentUser != null || !checkUser) {
            Path masterPath = Paths.get("public", "master.html");
            Path contentPath = Paths.get("public", page);
            Path navbarPath = Paths.get("public", "navbar.html");
            if (Files.exists(masterPath) && Files.exists(contentPath)) {
                String masterHtml = new String(Files.readAllBytes(masterPath), "UTF-8");
                String contentHtml = new String(Files.readAllBytes(contentPath), "UTF-8");
                String navbarHtml = new String(Files.readAllBytes(navbarPath), "UTF-8");
                String finalHtml = masterHtml.replace("<!--CONTENT-->", contentHtml);
                if (!checkUser) {
                    finalHtml = finalHtml.replace("<a href=\"/profile\"", "<a href=\"/profile\" style=\"display:none;\"");
                } else {
                    finalHtml = finalHtml.replace("<!--NAVBAR-->", navbarHtml);
                }
                if (needReplaceContent) {
                    return finalHtml;
                }
                exchange.getResponseHeaders().set("Content-Type", "text/html; charset=UTF-8");
                exchange.sendResponseHeaders(200, finalHtml.getBytes().length);
                try (OutputStream os = exchange.getResponseBody()) {
                    os.write(finalHtml.getBytes());
                }
            } else {
                send404(exchange);
            }
        } else {
            send404(exchange);
        }   
        return null;
    }

    private void handleUpload(HttpExchange exchange, String method) throws IOException {
        if ("POST".equalsIgnoreCase(method)) {
            String contentType = exchange.getRequestHeaders().getFirst("Content-Type");
            if (contentType != null && contentType.contains("multipart/form-data")) {
                String boundary = contentType.split("boundary=")[1];
                InputStream is = exchange.getRequestBody();
                byte[] bodyBytes = is.readAllBytes();
                String body = new String(bodyBytes, "ISO-8859-1");

                String caption = "";
                if (body.contains("name=\"caption\"")) {
                    caption = body.split("name=\"caption\"")[1].split("\r\n\r\n")[1].split("\r\n")[0];
                }

                String fileName = "uploaded_" + System.currentTimeMillis() + ".jpg";
                String uploadsDir = "public/uploads/";
                Files.createDirectories(Paths.get(uploadsDir));

                int fileStart = body.indexOf("\r\n\r\n", body.indexOf("name=\"file\"")) + 4;
                int fileEnd = body.indexOf(boundary, fileStart) - 6;
                byte[] fileData = Arrays.copyOfRange(bodyBytes, fileStart, fileEnd);

                Path filePath = Paths.get(uploadsDir + fileName);
                Files.write(filePath, fileData);

                String sessionToken = getSessionTokenFromCookies(exchange);
                User user = AuthController.getCurrentUser(sessionToken);
                String username = user != null ? user.getName() : "Anonymous";

                Photo newPhoto = new Photo(username, caption, "/uploads/" + fileName);
                GreenPhotographyDatabase.uploadPhoto(newPhoto);
            }

            exchange.getResponseHeaders().set("Location", "/green_community");
            exchange.sendResponseHeaders(302, -1);
        } else {
            handleHtmlPage(exchange, "upload.html");
        }
    }

    private void handleProfile(HttpExchange exchange) throws IOException {
        String sessionToken = getSessionTokenFromCookies(exchange);
        User currentUser = AuthController.getCurrentUser(sessionToken);
        String finalHtml = handleHtmlPage(exchange, "profile.html", true, true);
        if (finalHtml == null) {
            return;
        }
        finalHtml = finalHtml.replace("${email}", escapeHtml(currentUser.getEmail()));
        finalHtml = finalHtml.replace("${username}", escapeHtml(currentUser.getName()));
        finalHtml = finalHtml.replace("${password}", "********");
        exchange.getResponseHeaders().set("Content-Type", "text/html; charset=UTF-8");
        exchange.sendResponseHeaders(200, finalHtml.getBytes().length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(finalHtml.getBytes());
        }
    }

    private void send404(HttpExchange exchange) throws IOException {
        String notFound = "<h1>404 Not Found</h1>";
        exchange.getResponseHeaders().set("Content-Type", "text/html; charset=UTF-8");
        exchange.sendResponseHeaders(404, notFound.getBytes().length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(notFound.getBytes());
        }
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

    private String escapeHtml(String s) {
        if (s == null) return "";
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                .replace("\"", "&quot;").replace("'", "&#39;");
    }
}