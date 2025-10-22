package source_packages.entity;

public class ResetToken {
    private String token;
    private String userEmail;

    public ResetToken(String token, String userEmail) {
        this.token = token;
        this.userEmail = userEmail;
    }

    public String getToken() {
        return token;
    }

    public String getUserEmail() {
        return userEmail;
    }
}
