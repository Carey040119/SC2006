package source_packages.boundary;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.google.gson.Gson;
import source_packages.control.GreenPhotographyDatabase;
import source_packages.control.AuthController;
import source_packages.entity.Photo;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.*;
import static source_packages.control.SessionHelper.getSessionTokenFromCookies;

public class GreenCommunityAPIHandler implements HttpHandler {

    private static final Gson gson = new Gson();

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        String path = exchange.getRequestURI().getPath();
        String method = exchange.getRequestMethod();

        switch (path) {
            case "/api/photos":
                if ("GET".equalsIgnoreCase(method)) handleGetPhotos(exchange);
                else exchange.sendResponseHeaders(405, -1);
                break;

            case "/api/photos/like":
                if ("POST".equalsIgnoreCase(method)) handleLike(exchange);
                else exchange.sendResponseHeaders(405, -1);
                break;

            case "/api/photos/comment":
                if ("POST".equalsIgnoreCase(method)) handleComment(exchange);
                else exchange.sendResponseHeaders(405, -1);
                break;

            case "/api/photos/delete":
                if ("POST".equalsIgnoreCase(method)) handleDelete(exchange);
                else exchange.sendResponseHeaders(405, -1);
                break;

            case "/api/photos/delete_comment":
                if ("POST".equalsIgnoreCase(method)) handleDeleteComment(exchange);
                else exchange.sendResponseHeaders(405, -1);
                break;

            case "/api/current_user":
                if ("GET".equalsIgnoreCase(method)) handleCurrentUser(exchange);
                else exchange.sendResponseHeaders(405, -1);
                break;

            default:
                exchange.sendResponseHeaders(404, -1);
                break;
        }
    }

    private void handleGetPhotos(HttpExchange exchange) throws IOException {
        List<Photo> photos = GreenPhotographyDatabase.getFeed();

        photos.sort((a, b) -> Long.compare(b.getTimestamp(), a.getTimestamp()));

        String json = gson.toJson(photos);
        sendJson(exchange, 200, json);
    }


    private void handleLike(HttpExchange exchange) throws IOException {
        String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
        String id = extractField(body, "id");
        String username = getCurrentUsername(exchange);

        boolean liked = GreenPhotographyDatabase.toggleLike(id, username);
        sendJson(exchange, 200, "{\"liked\":" + liked + "}");
    }


    private void handleComment(HttpExchange exchange) throws IOException {
        String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
        String id = extractField(body, "id");
        String commentText = extractField(body, "comment");
        String username = getCurrentUsername(exchange);

        if (commentText != null && !commentText.isEmpty()) {
            GreenPhotographyDatabase.commentPhoto(id, username, commentText);
        }

        sendJson(exchange, 200, "{\"commented\":true}");
    }

    private void handleDelete(HttpExchange exchange) throws IOException {
        String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
        String id = extractField(body, "id");
        String username = getCurrentUsername(exchange);

        boolean deleted = GreenPhotographyDatabase.deletePhoto(id, username);
        sendJson(exchange, 200, "{\"deleted\":" + deleted + "}");
    }


    private void handleDeleteComment(HttpExchange exchange) throws IOException {
        String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
        String id = extractField(body, "id");
        int index = Integer.parseInt(extractField(body, "index"));
        String username = getCurrentUsername(exchange);

        boolean deleted = GreenPhotographyDatabase.deleteComment(id, index, username);
        sendJson(exchange, 200, "{\"deleted\":" + deleted + "}");
    }


    private void handleCurrentUser(HttpExchange exchange) throws IOException {
        String username = getCurrentUsername(exchange);
        String json = "{\"username\":\"" + username + "\"}";
        sendJson(exchange, 200, json);
    }

    private String extractField(String body, String key) {
        if (body == null || key == null) return "";
        String pattern = "\"" + key + "\":";
        int start = body.indexOf(pattern);
        if (start == -1) return "";
        start += pattern.length();
        int end = body.indexOf(",", start);
        if (end == -1) end = body.length();
        String value = body.substring(start, end).replaceAll("[\"{}]", "").trim();
        return value;
    }

    private String getCurrentUsername(HttpExchange exchange) {
        String sessionToken = getSessionTokenFromCookies(exchange);
        if (AuthController.getCurrentUser(sessionToken) != null) {
            return AuthController.getCurrentUser(sessionToken).getName();
        }
        return "Anonymous";
    }

    private void sendJson(HttpExchange exchange, int statusCode, String json) throws IOException {
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
        exchange.sendResponseHeaders(statusCode, json.getBytes(StandardCharsets.UTF_8).length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(json.getBytes(StandardCharsets.UTF_8));
        }
    }
}
