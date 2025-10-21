package source_packages.control;

import source_packages.entity.Photo;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import java.lang.reflect.Type;
import java.io.*;
import java.nio.file.*;
import java.util.*;


public class GreenPhotographyDatabase {
    private static final String FILE_PATH = "database/Photo.json";

    private static final Gson gson = new Gson();

    static {
        try {
            Path dbDir = Paths.get("database");
            if (!Files.exists(dbDir)) {
                Files.createDirectories(dbDir);
                System.out.println("✅ Created database folder.");
            }

            Path filePath = Paths.get(FILE_PATH);
            if (!Files.exists(filePath)) {
                Files.writeString(filePath, "[]");
                System.out.println("✅ Created empty Photo.json file.");
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    // ===============================
    // 📤 Upload new photo
    // ===============================
    public static synchronized void uploadPhoto(Photo photo) {
        List<Photo> photos = getFeed();
        photos.add(photo);
        savePhotos(photos);
        System.out.println("🟢 Uploaded: " + photo.getUsername() + " — " + photo.getCaption());
    }

    // ===============================
    // 📥 Get all photos (latest first)
    // ===============================
    public static synchronized List<Photo> getFeed() {
        try {
            Path path = Paths.get(FILE_PATH);
            if (!Files.exists(path)) return new ArrayList<>();

            String json = Files.readString(path);
            if (json.trim().isEmpty()) return new ArrayList<>();

            Type listType = new TypeToken<List<Photo>>() {}.getType();
            List<Photo> photos = gson.fromJson(json, listType);
            if (photos == null) return new ArrayList<>();

            photos.sort(Comparator.comparingLong(Photo::getTimestamp).reversed());
            return photos;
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
                    System.out.println("💔 " + username + " unliked " + id);
                } else {
                    p.getLikedUsers().add(username);
                    p.setLikes(p.getLikes() + 1);
                    System.out.println("❤️ " + username + " liked " + id);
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
    public static synchronized void commentPhoto(String id, String username, String comment) {
        List<Photo> photos = getFeed();
        for (Photo p : photos) {
            if (p.getId().equals(id)) {
                p.addComment((username + ": " + comment).replace("\\n", "\n"));
                break;
            }
        }
        savePhotos(photos);
        System.out.println("💬 " + username + " commented on " + id);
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
                System.out.println("🗑️ " + username + " deleted photo " + id);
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
                        System.out.println("💭 " + username + " deleted comment on " + id);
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
            if (!Files.exists(dbDir)) Files.createDirectories(dbDir);

            try (FileWriter writer = new FileWriter(FILE_PATH)) {
                gson.toJson(photos, writer);
            }
            System.out.println("💾 Saved " + photos.size() + " photo(s) to JSON.");
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
