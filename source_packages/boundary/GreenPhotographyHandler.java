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

/**
 * Handles uploading new photos to the Green Community.
 * Saves photo data (username, image path, caption) into Photo.json via GreenPhotographyDatabase.
 */
public class GreenPhotographyHandler implements HttpHandler {

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        String method = exchange.getRequestMethod();

        if ("GET".equalsIgnoreCase(method)) {
            // Serve upload.html
            serveUploadPage(exchange);
        }
        else if ("POST".equalsIgnoreCase(method)) {
            handleUpload(exchange);
        }
        else {
            exchange.sendResponseHeaders(405, -1); // Method Not Allowed
        }
    }

    // ===============================
    // 📄 Serve upload.html
    // ===============================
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

    // ===============================
    // 📸 Handle file upload (POST)
    // ===============================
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
        if (AuthController.getCurrentUser() != null) {
            username = AuthController.getCurrentUser().getName();
        }

        String caption = formFields.getOrDefault("caption", "");
        String fileName = "upload_" + System.currentTimeMillis() + ".jpg";

        // ✅ 修正 1：让图片保存到 public/uploads/，而不是根目录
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

        // ✅ 修正 2：确保 JSON 里保存的是可访问路径（即 /uploads/...）
        String imageUrl = "/uploads/" + fileName;
        Photo newPhoto = new Photo(username, imageUrl, caption);
        GreenPhotographyDatabase.uploadPhoto(newPhoto);

        // ✅ 上传成功后重定向回 green_community 页面
        exchange.getResponseHeaders().set("Location", "/green_community");
        exchange.sendResponseHeaders(302, -1);
    }

    // ===============================
    // 🧩 Parse multipart/form-data
    // ===============================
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
                    // 文件
                    fileParts.put(name, data);
                } else {
                    // 普通文本字段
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

    // ===============================
    // 📨 Helper for plain text response
    // ===============================
    private void sendText(HttpExchange exchange, int statusCode, String message) throws IOException {
        exchange.getResponseHeaders().set("Content-Type", "text/plain; charset=UTF-8");
        byte[] bytes = message.getBytes(StandardCharsets.UTF_8);
        exchange.sendResponseHeaders(statusCode, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }
}
