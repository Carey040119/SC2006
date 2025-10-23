package source_packages.control;
import java.util.ArrayList;

import source_packages.entity.ResetToken;
import source_packages.entity.User;



import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class AuthController {
    // Map session token to User
    private static Map<String, User> activeSessions = new HashMap<>();
    private static ArrayList<ResetToken> resetTokens = new ArrayList<>();

    /**
     * Authenticate user and create a session token if successful.
     * @param email User email
     * @param password User password
     * @return session token if successful, null otherwise
     */
    public String authenticate(String email, String password) {
        User user = UserDatabaseController.getUserByEmail(email);
        password = HashingUtil.hashPassword(password);
        if (user != null && user.getPasswordHash().equals(password)) {
            // Successful login, generate session token
            String sessionToken = UUID.randomUUID().toString();
            activeSessions.put(sessionToken, user);
            return sessionToken;
        }
        // Failed login
        return null;
    }

    /**
     * Logout user by session token.
     * @param sessionToken Session token
     * @return true if session existed and was removed, false otherwise
     */
    public boolean logout(String sessionToken) {
        return activeSessions.remove(sessionToken) != null;
    }

    /**
     * Get current user by session token.
     * @param sessionToken Session token
     * @return User if session exists, null otherwise
     */
    public static User getCurrentUser(String sessionToken) {
        return activeSessions.get(sessionToken);
    }

    public boolean register(String name, String email, String password) {
        // Register new user
        password = HashingUtil.hashPassword(password);
        boolean registered = UserDatabaseController.addUser(name, email, password);
        return registered;
    }

    public boolean changePassword(String email, String newPassword) {
        User user = UserDatabaseController.getUserByEmail(email);
        if (user != null) {
            newPassword = HashingUtil.hashPassword(newPassword);
            boolean updated = UserDatabaseController.updateUserPassword(user.getUserId(), newPassword);
            return updated;
        }
        return false;
    }

    public static void sendPasswordResetEmail(String email) {
        // Generate a unique token and send email
        String token = HashingUtil.generateRandomToken();
        resetTokens.add(new ResetToken(token, email));
        // Send email with reset link
        EmailSender.sendResetLink(email, token);
    }

    public static String getEmailFromResetToken(String token) {
        for (ResetToken resetToken : resetTokens) {
            if (resetToken.getToken().equals(token)) {
                return resetToken.getUserEmail();
            }
        }
        return null;
    }

    public static void removeResetToken(String token) {
        resetTokens.removeIf(resetToken -> resetToken.getToken().equals(token));
    }
}
