package source_packages.control;
import source_packages.entity.User;


public class AuthController {
    private User currentUser;
    public boolean authenticate(String username, String password) {
        User user = DatabaseController.getUserByEmail(username);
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

    public User getCurrentUser() {
        return currentUser;
    }
}
