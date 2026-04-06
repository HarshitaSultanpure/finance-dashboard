package finance_dashboard.security;

import finance_dashboard.enums.Role;
import finance_dashboard.model.User;

public class UserContext {
    private static final ThreadLocal<User> currentUser = new ThreadLocal<>();

    public static void setCurrentUser(User user) {
        currentUser.set(user);
    }
    public static User getCurrentUser() {
        return currentUser.get();
    }
    public static void clear() {
        currentUser.remove();
    }
    public static Role getCurrentRole() {
        User user = getCurrentUser();
        if (user == null) return null;
        return user.getRole();
    }
    public static boolean isAdmin() {
        return Role.ADMIN.equals(getCurrentRole());
    }

    public static boolean isAnalyst() {
        return Role.ANALYST.equals(getCurrentRole());
    }

    public static boolean isViewer() {
        return Role.VIEWER.equals(getCurrentRole());
    }

    public static boolean canViewAnalytics() {
        Role role = getCurrentRole();
        return Role.ANALYST.equals(role) || Role.ADMIN.equals(role);
    }
}
