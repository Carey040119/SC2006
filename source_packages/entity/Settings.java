package source_packages.entity;
import java.net.InetAddress;
import java.net.UnknownHostException;

public class Settings {
    private static int port = 8080;
    private static String lanIp;
    static {
        try {
            lanIp = InetAddress.getLocalHost().getHostAddress();
        } catch (UnknownHostException e) {
            lanIp = "127.0.0.1"; // fallback to localhost
            e.printStackTrace();
        }
    }

    public static int getPort() {
        return port;
    }

    public static String getLanIp() {
        return lanIp;
    }

    public static String getServerUrl() {
        return "http://" + getLanIp() + ":" + getPort();
    }
}