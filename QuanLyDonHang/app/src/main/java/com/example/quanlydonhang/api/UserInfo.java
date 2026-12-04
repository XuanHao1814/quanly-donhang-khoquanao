package com.example.quanlydonhang.api;

/** Thong tin nguoi dung may chu tra ve (UserInfoResponse). */
public class UserInfo {

    private long id;
    private String username;
    private String fullName;
    private String phone;
    private String role;
    private boolean active;
    private boolean mustChangePassword;

    public long getId() {
        return id;
    }

    public String getUsername() {
        return username;
    }

    public String getFullName() {
        return fullName;
    }

    public String getPhone() {
        return phone;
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