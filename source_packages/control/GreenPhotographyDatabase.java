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
 * Replaces the need for a database.
 */
public class GreenPhotographyDatabase {
    // ✅ Always save inside /database folder
    private static final Path FILE_PATH = Paths.get("database", "Photo.json");

    // ✅ Gson instance for JSON serialization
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
    // 📥 Retrieve all photos (feed)
    // ===============================
    public static synchronized List<Photo> getFeed() {
        try {
            // Ensure folder exists
            if (!Files.exists(FILE_PATH.getParent())) {
                Files.createDirectories(FILE_PATH.getParent());
            }

            // If file doesn't exist, return empty list
            if (!Files.exists(FILE_PATH)) {
                return new ArrayList<>();
            }

            String json = Files.readString(FILE_PATH);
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
    // ❤️ Like a photo by ID
    // ===============================
    public static synchronized void likePhoto(String id) {
        List<Photo> photos = getFeed();
        for (Photo p : photos) {
            if (p.getId().equals(id)) {
                p.like();
                break;
            }
        }
        savePhotos(photos);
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
    // 💾 Save list of photos to JSON
    // ===============================
    private static synchronized void savePhotos(List<Photo> photos) {
        try {
            // Ensure folder exists
            if (!Files.exists(FILE_PATH.getParent())) {
                Files.createDirectories(FILE_PATH.getParent());
            }

            try (Writer writer = Files.newBufferedWriter(FILE_PATH)) {
                gson.toJson(photos, writer);
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
