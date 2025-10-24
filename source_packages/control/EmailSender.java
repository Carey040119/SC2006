package source_packages.control;
import jakarta.mail.*;
import source_packages.entity.Settings;

public class EmailSender {
    // Sends a password reset link to the user's email using JavaMail
    public static void sendResetLink(String email, String token) {
        // SMTP server configuration
        final String username = "projectemailsender15@gmail.com"; // sender email
        final String password = "okjs palc gouv zclh"; // app password or email password
        String host = "smtp.gmail.com";
        java.util.Properties props = new java.util.Properties();
        props.put("mail.smtp.auth", "true");
        props.put("mail.smtp.starttls.enable", "true");
        props.put("mail.smtp.host", host);
        props.put("mail.smtp.port", "465");
        props.put("mail.smtp.socketFactory.port", "465");
        props.put("mail.smtp.socketFactory.class", "javax.net.ssl.SSLSocketFactory");

        jakarta.mail.Session session = jakarta.mail.Session.getInstance(props,
            new jakarta.mail.Authenticator() {
                protected jakarta.mail.PasswordAuthentication getPasswordAuthentication() {
                    return new jakarta.mail.PasswordAuthentication(username, password);
                }
            });
        try {
            jakarta.mail.Message message = new jakarta.mail.internet.MimeMessage(session);
            message.setFrom(new jakarta.mail.internet.InternetAddress(username));
            message.setRecipients(jakarta.mail.Message.RecipientType.TO,
                jakarta.mail.internet.InternetAddress.parse(email));
            message.setSubject("Password Reset Request");
            String resetLink = Settings.getServerUrl() + "/reset_password?token=" + token;
            String content = "<p>Click the link below to reset your password:</p>"
                + "<a href='" + resetLink + "'>Reset Password</a>";
            message.setContent(content, "text/html; charset=utf-8");
            jakarta.mail.Transport.send(message);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
