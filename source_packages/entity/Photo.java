package source_packages.entity;

import java.util.*;
import java.text.SimpleDateFormat;

/**
 * Represents a photo post in the Green Community.
 */
public class Photo {
    private String id;
    private String username;
    private String imageUrl;
    private String caption;
    private List<String> comments;
    private int likes;
    private String createdAt;

    public Photo() {
        this.id = UUID.randomUUID().toString();
        this.comments = new ArrayList<>();
        this.likes = 0;
        this.createdAt = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date());
    }

    // ✅ Constructor used by upload form
    public Photo(String username, String imageUrl, String caption) {
        this();
        this.username = username;
        this.imageUrl = imageUrl;
        this.caption = caption;
    }

    // Getters
    public String getId() { return id; }
    public String getUsername() { return username; }
    public String getImageUrl() { return imageUrl; }
    public String getCaption() { return caption; }
    public List<String> getComments() { return comments; }
    public int getLikes() { return likes; }
    public String getCreatedAt() { return createdAt; }

    // Setters
    public void setUsername(String username) { this.username = username; }
    public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }
    public void setCaption(String caption) { this.caption = caption; }

    // Actions
    public void like() { this.likes++; }
    public void addComment(String comment) { comments.add(comment); }

    public Map<String, Object> toMap() {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", id);
        map.put("username", username);
        map.put("imageUrl", imageUrl);
        map.put("caption", caption);
        map.put("likes", likes);
        map.put("comments", comments);
        map.put("createdAt", createdAt);
        return map;
    }
}
