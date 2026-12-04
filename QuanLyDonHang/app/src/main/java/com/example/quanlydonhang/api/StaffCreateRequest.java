package com.example.quanlydonhang.api;

/**
 * Du lieu gui len khi tao nhan vien. Mat khau chi duoc gui di mot lan, ung dung khong giu lai.
 * Vai tro khong gui di: may chu luon tao tai khoan STAFF.
 */
public class StaffCreateRequest {

    private final String username;
    private final String password;
    private final String fullName;
    private final String phone;

    public StaffCreateRequest(String username, String password, String fullName, String phone) {
        this.username = username;
        this.password = password;
        this.fullName = fullName;
        this.phone = phone;
    }
}