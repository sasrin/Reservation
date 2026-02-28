import java.util.HashMap;
import java.util.Map;

public class AuthenticationService {
    private static final Map<String, String> users = new HashMap<>();
    
    static {
        users.put("admin", "admin123");
        users.put("manager", "manager123");
        users.put("staff", "staff123");
    }
    
    public static boolean authenticate(String username, String password) {
        return users.containsKey(username) && users.get(username).equals(password);
    }
    
    public static boolean userExists(String username) {
        return users.containsKey(username);
    }
}
