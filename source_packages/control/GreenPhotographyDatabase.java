package source_packages.control;

import source_packages.entity.Photo;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import java.lang.reflect.Type;
import java.io.*;
import java.nio.file.*;
import java.util.*;

/**
 * Handles saving, loading, and updating photo data in a JSON file (Photo.json).
 * Works as a lightweight database.
 */
public class GreenPhotographyDatabase {
    // ✅ JSON file location
    private static final String FILE_PATH = "database/Photo.json";

    // ✅ Gson instance
    private static final Gson gson = new Gson();

    // ===============================
    // 📤 Upload new photo
    // ===============================
    public static synchronized void uploadPhoto(Photo photo) {
        List<Photo> photos = getFeed();
        photos.add(photo);
        savePhotos(photos);
    }

    // ===============================
    // 📥 Get all photos
    // ===============================
    public static synchronized List<Photo> getFeed() {
        try {
            Path path = Paths.get(FILE_PATH);
            if (!Files.exists(path)) {
                return new ArrayList<>();
            }

            String json = Files.readString(path);
            if (json.trim().isEmpty()) {
                return new ArrayList<>();
            }

            Type listType = new TypeToken<List<Photo>>() {}.getType();
            List<Photo> photos = gson.fromJson(json, listType);
            return photos != null ? photos : new ArrayList<>();
        } catch (IOException e) {
            e.printStackTrace();
            return new ArrayList<>();
        }
    }

    // ===============================
    // ❤️ Toggle Like (like / unlike)
    // ===============================
    public static synchronized boolean toggleLike(String id, String username) {
        List<Photo> photos = getFeed();
        for (Photo p : photos) {
            if (p.getId().equals(id)) {
                if (p.getLikedUsers().contains(username)) {
                    p.getLikedUsers().remove(username);
                    p.setLikes(Math.max(0, p.getLikes() - 1));
                } else {
                    p.getLikedUsers().add(username);
                    p.setLikes(p.getLikes() + 1);
                }
                savePhotos(photos);
                return true;
            }
        }
        return false;
    }

    // ===============================
    // 💬 Add a comment
    // ===============================
    public static synchronized void commentPhoto(String id, String comment) {
        List<Photo> photos = getFeed();
        for (Photo p : photos) {
            if (p.getId().equals(id)) {
                p.addComment(comment);
                break;
            }
        }
        savePhotos(photos);
    }

    // ===============================
    // ❌ Delete Photo (only owner)
    // ===============================
    public static synchronized boolean deletePhoto(String id, String username) {
        List<Photo> photos = getFeed();
        Iterator<Photo> iterator = photos.iterator();
        while (iterator.hasNext()) {
            Photo p = iterator.next();
            if (p.getId().equals(id) && p.getUsername().equals(username)) {
                iterator.remove();
                savePhotos(photos);
                return true;
            }
        }
        return false;
    }

    // ===============================
    // ❌ Delete Comment (only author)
    // ===============================
    public static synchronized boolean deleteComment(String id, int index, String username) {
        List<Photo> photos = getFeed();
        for (Photo p : photos) {
            if (p.getId().equals(id)) {
                if (index >= 0 && index < p.getComments().size()) {
                    String comment = p.getComments().get(index);
                    if (comment.startsWith(username + ":")) {
                        p.getComments().remove(index);
                        savePhotos(photos);
                        return true;
                    }
                }
            }
        }
        return false;
    }

    // ===============================
    // 💾 Save list to JSON
    // ===============================
    private static synchronized void savePhotos(List<Photo> photos) {
        try {
            Path dbDir = Paths.get("database");
            if (!Files.exists(dbDir)) {
                Files.createDirectories(dbDir);
            }

            try (FileWriter writer = new FileWriter(FILE_PATH)) {
                gson.toJson(photos, writer);
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
