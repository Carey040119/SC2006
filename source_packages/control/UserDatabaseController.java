package source_packages.control;

import java.util.*;
import java.io.*;
import source_packages.entity.User;

public class UserDatabaseController {
    private static final String USER_DB_PATH = "database/User.csv";
    private static List<User> userList = getDB();

    // Update the CSV database with the given user list
    public static void updateDB(List<User> userList) {
        try (PrintWriter pw = new PrintWriter(new FileWriter(USER_DB_PATH))) {
            pw.println("userId,name,email,passwordHash");
            for (User user : userList) {
                pw.printf("%s,%s,%s,%s%n", user.getUserId(), user.getName(), user.getEmail(), user.getPasswordHash());
            }
            UserDatabaseController.userList = new ArrayList<>(userList);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    // Read the CSV database and return a list of users
    public static List<User> getDB() {
        List<User> users = new ArrayList<>();
        try (BufferedReader br = new BufferedReader(new FileReader(USER_DB_PATH))) {
            String line = br.readLine(); // skip header
            while ((line = br.readLine()) != null) {
                String[] parts = line.split(",", 4);
                if (parts.length == 4) {
                    users.add(new User(parts[0], parts[1], parts[2], parts[3]));
                }
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
        return users;
    }

    // Get a user by their userId
    public static User getUserById(String id) {
        for (User user : userList) {
            if (user.getUserId().equals(id)) {
                return user;
            }
        }
        return null;
    }

    // Get a user by their email
    public static User getUserByEmail(String email) {
        for (User user : userList) {
            if (user.getEmail().equalsIgnoreCase(email)) {
                return user;
            }
        }
        return null;
    }

    // Add a new user to the database
    public static boolean addUser(String name, String email, String passwordHash) {
        // Check for duplicate email
        if (getUserByEmail(email) != null) {
            return false;
        }
        // Generate new userId
        String newId = String.format("U%03d", userList.size() + 1);
        User newUser = new User(newId, name, email, passwordHash);
        userList.add(newUser);
        updateDB(userList);
        return true;
    }

    public static boolean updateUserPassword(String userId, String newPasswordHash) {
        for (User user : userList) {
            if (user.getUserId().equals(userId)) {
                User updatedUser = new User(user.getUserId(), user.getName(), user.getEmail(), newPasswordHash);
                userList.remove(user);
                userList.add(updatedUser);
                updateDB(userList);
                return true;
            }
        }
        return false;
    }
}