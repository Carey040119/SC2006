package source_packages.entity;

import java.util.*;

public class Photo {
    private String id;
    private String username;
    private String caption;
    private String imageUrl;
    private int likes;
    private long timestamp;
    private List<String> likedUsers = new ArrayList<>();
    private List<String> comments = new ArrayList<>();

    // ✅ Constructor
    public Photo(String username, String caption, String imageUrl) {
        this.id = UUID.randomUUID().toString();
        this.username = username;
        this.caption = caption;
        this.imageUrl = imageUrl;
        this.likes = 0;
        this.timestamp = System.currentTimeMillis();
    }

    // ✅ Getters
    public String getId() { return id; }
    public String getUsername() { return username; }
    public String getCaption() { return caption; }
    public String getImageUrl() { return imageUrl; }
    public int getLikes() { return likes; }
    public long getTimestamp() { return timestamp; }
    public List<String> getLikedUsers() { return likedUsers; }
    public List<String> getComments() { return comments; }

    // ✅ Setters
    public void setLikes(int likes) { this.likes = likes; }

    // ✅ Add comment
    public void addComment(String comment) {
        comments.add(comment);
    }
}
