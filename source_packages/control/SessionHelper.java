package source_packages.control;

import com.sun.net.httpserver.HttpExchange;

public class SessionHelper {
    // Helper to extract session token from cookies
    public static String getSessionTokenFromCookies(HttpExchange exchange) {
        String cookieHeader = exchange.getRequestHeaders().getFirst("Cookie");
        if (cookieHeader != null) {
            String[] cookies = cookieHeader.split(";");
            for (String cookie : cookies) {
                String[] pair = cookie.trim().split("=", 2);
                if (pair.length == 2 && pair[0].equals("sessionToken")) {
                    return pair[1];
                }
            }
        }
        return null;
    }
}
