package com.example.quanlydonhang.api;

/** Du lieu gui len de them hoac sua khach (POST va PUT /api/customers). */
public class CustomerRequest {

    private final String fullName;
    private final String phone;
    private final String email;
    private final String address;
    private final String note;

    public CustomerRequest(String fullName, String phone, String email,
                           String address, String note) {
        this.fullName = fullName;
        this.phone = phone;
        this.email = email;
        this.address = address;
        this.note = note;
    }

    public String getFullName() {
        return fullName;
    }

    public String getPhone() {
        return phone;
    }

    public String getEmail() {
        return email;
    }

    public String getAddress() {
        return address;
    }

    public String getNote() {
        return note;
    }
}