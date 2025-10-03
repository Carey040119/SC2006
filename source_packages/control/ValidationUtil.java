package source_packages.control;

public class ValidationUtil {
    public static boolean isValidEmail(String email) {
        String emailRegex = "^[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,}$";
        return email != null && email.matches(emailRegex);
    }

    public static boolean isValidPassword(String password) {
        // Password must be at least 8 characters long and contain at least one digit
        String passwordRegex = "^(?=.*[0-9]).{8,}$";
        return password != null && password.matches(passwordRegex);
    }
}
