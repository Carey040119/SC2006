package source_packages.entity;

import java.util.*;

public class Photo {
    private String id;
    private String username;
    private String imageUrl;
    private String caption;
    private int likes;
    private List<String> comments = new ArrayList<>();
    private long timestamp;
    private Set<String> likedUsers = new HashSet<>();

    // ✅ 构造函数
    public Photo(String username, String imageUrl, String caption) {
        this.id = UUID.randomUUID().toString();
        this.username = username;
        this.imageUrl = imageUrl;
        this.caption = caption;
        this.likes = 0;
        this.timestamp = System.currentTimeMillis();
    }

    // ✅ 无参构造函数（Gson 反序列化需要）
    public Photo() {}

    // ========== Getter & Setter ==========
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }

    public String getImageUrl() { return imageUrl; }
    public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }

    public String getCaption() { return caption; }
    public void setCaption(String caption) { this.caption = caption; }

    public int getLikes() { return likes; }
    public void setLikes(int likes) { this.likes = likes; }

    public long getTimestamp() { return timestamp; }
    public void setTimestamp(long timestamp) { this.timestamp = timestamp; }

    public List<String> getComments() { return comments; }
    public void setComments(List<String> comments) { this.comments = comments; }

    public Set<String> getLikedUsers() { return likedUsers; }
    public void setLikedUsers(Set<String> likedUsers) { this.likedUsers = likedUsers; }

    // ========== Helper Methods ==========
    public void addComment(String comment) {
        comments.add(comment);
    }

    public void like() {
        likes++;
    }

    @Override
    public String toString() {
        return "Photo{" +
                "id='" + id + '\'' +
                ", username='" + username + '\'' +
                ", caption='" + caption + '\'' +
                ", likes=" + likes +
                ", timestamp=" + timestamp +
                '}';
    }
}
