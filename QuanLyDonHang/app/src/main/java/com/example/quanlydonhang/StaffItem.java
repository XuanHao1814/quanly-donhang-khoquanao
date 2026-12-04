package com.example.quanlydonhang;

/** Mot tai khoan nguoi dung do may chu tra ve. Khong co truong mat khau. */
public class StaffItem {

    public static final String ROLE_OWNER = "OWNER";
    public static final String ROLE_STAFF = "STAFF";

    private final long id;
    private final String username;
    private final String fullName;
    private final String role;
    private final boolean active;
    private final boolean mustChangePassword;

    public StaffItem(long id, String username, String fullName, String role, boolean active) {
        this(id, username, fullName, role, active, false);
    }

    public StaffItem(long id, String username, String fullName, String role, boolean active,
                     boolean mustChangePassword) {
        this.id = id;
        this.username = username;
        this.fullName = fullName;
        this.role = role;
        this.active = active;
        this.mustChangePassword = mustChangePassword;
    }

    public boolean isOwner() {
        return ROLE_OWNER.equals(role);
    }

    public long getId() {
        return id;
    }

    public String getUsername() {
        return username;
    }

    public String getFullName() {
        return fullName;
    }

    public String getRole() {
        return role;
    }

    public boolean isActive() {
        return active;
    }

    public boolean isMustChangePassword() {
        return mustChangePassword;
    }
}