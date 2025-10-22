package source_packages.control;
import java.util.ArrayList;

import source_packages.entity.ResetToken;
import source_packages.entity.User;


public class AuthController {
    private static User currentUser;
    private static ArrayList<ResetToken> resetTokens = new ArrayList<>();
    public boolean authenticate(String email, String password) {
        User user = UserDatabaseController.getUserByEmail(email);
        password = HashingUtil.hashPassword(password);
        if (user != null && user.getPasswordHash().equals(password)) {
            // Successful login
            currentUser = user;
            return true;
        }
        // Failed login
        return false;
    }

    public boolean logout() {
        currentUser = null;
        return true;
    }

    public static User getCurrentUser() {
        return currentUser;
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
