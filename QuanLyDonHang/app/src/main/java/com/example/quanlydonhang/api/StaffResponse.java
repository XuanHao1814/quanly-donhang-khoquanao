package com.example.quanlydonhang.api;

import com.example.quanlydonhang.StaffItem;

/** Tai khoan nguoi dung do GET /api/users (va cac lenh khoa, tao) tra ve. Khong co mat khau. */
public class StaffResponse {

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

    public StaffItem toItem() {
        return new StaffItem(id, username, fullName, role, active, mustChangePassword);
    }
}