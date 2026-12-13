package lt.carrisk.auth;

import org.mindrot.jbcrypt.BCrypt;

public final class PasswordUtils {

    private PasswordUtils() {
    }

    public static String hash(String password) {
        return BCrypt.hashpw(password, BCrypt.gensalt());
    }

    public static boolean check(String password, String storedHash) {
        if (password == null || storedHash == null) {
            return false;
        }
        return BCrypt.checkpw(password, storedHash);
    }
}
