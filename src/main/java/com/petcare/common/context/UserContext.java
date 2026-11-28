package com.petcare.common.context;

public final class UserContext {

    private static final ThreadLocal<LoginUser> HOLDER = new ThreadLocal<>();

    private UserContext() {
    }

    public static void set(LoginUser user) {
        HOLDER.set(user);
    }

    public static LoginUser get() {
        return HOLDER.get();
    }

    public static Long getUserId() {
        LoginUser user = HOLDER.get();
        return user == null ? null : user.getUserId();
    }

    public static String getUsername() {
        LoginUser user = HOLDER.get();
        return user == null ? null : user.getUsername();
    }

    public static String getRoleCode() {
        LoginUser user = HOLDER.get();
        return user == null ? null : user.getRoleCode();
    }

    public static void clear() {
        HOLDER.remove();
    }

    public static class LoginUser {
        private Long userId;
        private String username;
        private String roleCode;

        public LoginUser() {
        }

        public LoginUser(Long userId, String username, String roleCode) {
            this.userId = userId;
            this.username = username;
            this.roleCode = roleCode;
        }

        public Long getUserId() {
            return userId;
        }

        public void setUserId(Long userId) {
            this.userId = userId;
        }

        public String getUsername() {
            return username;
        }

        public void setUsername(String username) {
            this.username = username;
        }

        public String getRoleCode() {
            return roleCode;
        }

        public void setRoleCode(String roleCode) {
            this.roleCode = roleCode;
        }
    }
}
