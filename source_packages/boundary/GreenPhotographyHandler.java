package source_packages.boundary;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import source_packages.entity.Photo;
import source_packages.control.GreenPhotographyDatabase;
import source_packages.control.AuthController;
import java.nio.file.Files;

import java.io.*;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.*;
import static source_packages.control.SessionHelper.getSessionTokenFromCookies;

public class GreenPhotographyHandler implements HttpHandler {

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        String method = exchange.getRequestMethod();

        if ("GET".equalsIgnoreCase(method)) {
            serveUploadPage(exchange);
        }
        else if ("POST".equalsIgnoreCase(method)) {
            handleUpload(exchange);
        }
        else {
            exchange.sendResponseHeaders(405, -1); 
        }
    }

    private void serveUploadPage(HttpExchange exchange) throws IOException {
        File uploadPage = new File("public/upload.html");
        if (!uploadPage.exists()) {
            sendText(exchange, 404, "Upload page not found.");
            return;
        }

        byte[] htmlBytes = Files.readAllBytes(uploadPage.toPath());
        exchange.getResponseHeaders().set("Content-Type", "text/html; charset=UTF-8");
        exchange.sendResponseHeaders(200, htmlBytes.length);

        try (OutputStream os = exchange.getResponseBody()) {
            os.write(htmlBytes);
        }
    }

    private void handleUpload(HttpExchange exchange) throws IOException {
        String contentType = exchange.getRequestHeaders().getFirst("Content-Type");
        if (contentType == null || !contentType.contains("multipart/form-data")) {
            sendText(exchange, 400, "Invalid form submission.");
            return;
        }

        Map<String, byte[]> fileParts = new HashMap<>();
        Map<String, String> formFields = new HashMap<>();
        parseMultipartForm(exchange, fileParts, formFields);

        String username = "Anonymous";
        String sessionToken = getSessionTokenFromCookies(exchange);
        if (sessionToken != null) {
            if (AuthController.getCurrentUser(sessionToken) != null) {
                username = AuthController.getCurrentUser(sessionToken).getName();
            }
        }

        String caption = formFields.getOrDefault("caption", "");
        String fileName = "upload_" + System.currentTimeMillis() + ".jpg";

        File uploadDir = new File("public/uploads");
        if (!uploadDir.exists()) uploadDir.mkdirs();

        if (fileParts.containsKey("image")) {
            File imageFile = new File(uploadDir, fileName);
            try (FileOutputStream fos = new FileOutputStream(imageFile)) {
                fos.write(fileParts.get("image"));
            }
        } else {
            sendText(exchange, 400, "No image file uploaded.");
            return;
        }

        String imageUrl = "/uploads/" + fileName;
        Photo newPhoto = new Photo(username, imageUrl, caption);
        GreenPhotographyDatabase.uploadPhoto(newPhoto);

        exchange.getResponseHeaders().set("Location", "/green_community");
        exchange.sendResponseHeaders(302, -1);
    }

    private void parseMultipartForm(HttpExchange exchange, Map<String, byte[]> fileParts, Map<String, String> formFields) throws IOException {
        String contentType = exchange.getRequestHeaders().getFirst("Content-Type");
        String boundary = "--" + contentType.split("boundary=")[1];
        byte[] body = exchange.getRequestBody().readAllBytes();
        String bodyStr = new String(body, StandardCharsets.ISO_8859_1);

        String[] parts = bodyStr.split(boundary);
        for (String part : parts) {
            if (part.contains("Content-Disposition")) {
                String name = extractValue(part, "name");
                String filename = extractValue(part, "filename");

                int dataIndex = part.indexOf("\r\n\r\n");
                if (dataIndex == -1) continue;
                byte[] data = part.substring(dataIndex + 4).getBytes(StandardCharsets.ISO_8859_1);

                if (filename != null && !filename.isEmpty()) {
                    fileParts.put(name, data);
                } else {
                    String value = new String(data, StandardCharsets.UTF_8).trim();
                    formFields.put(name, URLDecoder.decode(value, StandardCharsets.UTF_8));
                }
            }
        }
    }

    private String extractValue(String part, String key) {
        String pattern = key + "=\"";
        int start = part.indexOf(pattern);
        if (start == -1) return null;
        start += pattern.length();
        int end = part.indexOf("\"", start);
        if (end == -1) return null;
        return part.substring(start, end);
    }

    private void sendText(HttpExchange exchange, int statusCode, String message) throws IOException {
        exchange.getResponseHeaders().set("Content-Type", "text/plain; charset=UTF-8");
        byte[] bytes = message.getBytes(StandardCharsets.UTF_8);
        exchange.sendResponseHeaders(statusCode, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }
}
