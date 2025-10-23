package source_packages.control;

import java.util.*;

import com.sun.net.httpserver.HttpExchange;

import source_packages.entity.Category;
import java.io.*;
import source_packages.entity.User;
import static source_packages.control.SessionHelper.getSessionTokenFromCookies;

public class UserDatabaseController {
    private static final String USER_DB_PATH = "database/User.csv";
    private static List<User> userList = getDB();

    // Update the CSV database with the given user list
    public static void updateDB(List<User> userList) {
        try (PrintWriter pw = new PrintWriter(new FileWriter(USER_DB_PATH))) {
            pw.println("userId,name,email,passwordHash,saved_buildings,saved_trails,saved_bins");
            for (User user : userList) {
                pw.printf("%s,%s,%s,%s,%s,%s,%s%n", user.getUserId(), user.getName(), user.getEmail(), user.getPasswordHash(), user.getSavedBuildings(), user.getSavedTrails(), user.getSavedBins());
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
                // ignore commas within quotes
                String[] parts = line.split(",(?=(?:[^\"]*\"[^\"]*\")*[^\"]*$)", -1);
                if (parts.length == 7) {
                    users.add(new User(parts[0], parts[1], parts[2], parts[3], parts[4], parts[5], parts[6]));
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
        User newUser = new User(newId, name, email, passwordHash, "", "", "");
        userList.add(newUser);
        updateDB(userList);
        return true;
    }

    public static boolean updateUserPassword(String userId, String newPasswordHash) {
        for (User user : userList) {
            if (user.getUserId().equals(userId)) {
                User updatedUser = new User(user.getUserId(), user.getName(), user.getEmail(), newPasswordHash, user.getSavedBuildings(), user.getSavedTrails(), user.getSavedBins());
                userList.remove(user);
                userList.add(updatedUser);
                updateDB(userList);
                return true;
            }
        }
        return false;
    }

    public static String add_remove_saved_places(HttpExchange exchange, Category category, String id) {
        User user = AuthController.getCurrentUser(getSessionTokenFromCookies(exchange));
        String message = "";
        if (user != null) {
            switch (category) {
                case Category.GREEN_BUILDINGS:
                    if (user.hasSavedBuilding(id)){
                        user.removeSavedBuilding(id);
                        message = "Removed from saved buildings";
                    } else {
                        user.addSavedBuilding(id);
                        message = "Added to saved buildings";
                    }
                    break;
                case Category.GREEN_TRAILS:
                    if (user.hasSavedTrail(id)){
                        user.removeSavedTrail(id);
                        message = "Removed from saved trails";
                    } else {
                        user.addSavedTrail(id);
                        message = "Added to saved trails";
                    }
                    break;
                case Category.RECYCLING_BINS:
                    if (user.hasSavedBin(id)){
                        user.removeSavedBin(id);
                        message = "Removed from saved bins";
                    } else {
                        user.addSavedBin(id);
                        message = "Added to saved bins";
                    }
                    break;
                default:
                    System.out.println("Invalid category");
                    return null;
            }
            updateDB(userList);
            return message;
        }
        return null;
    }
}