package source_packages.control;
import source_packages.entity.User;


public class AuthController {
    private static User currentUser;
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
}
