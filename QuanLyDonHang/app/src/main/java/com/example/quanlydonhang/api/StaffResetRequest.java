package com.example.quanlydonhang.api;

/** Dat lai mat khau cho nhan vien (chi OWNER). Mat khau chi gui di mot lan. */
public class StaffResetRequest {

    private final String newPassword;

    public StaffResetRequest(String newPassword) {
        this.newPassword = newPassword;
    }
}