package com.example.quanlydonhang;

/** Mot khach hang (du lieu mau). Cac truong theo CustomerResponse cua API, them orderCount de hien thi. */
public class CustomerItem {

    private final long id;
    private final String name;
    private final String phone;
    private final String email;
    private final String address;
    private final String note;
    private final int orderCount;

    public CustomerItem(long id, String name, String phone, String email,
                        String address, String note, int orderCount) {
        this.id = id;
        this.name = name;
        this.phone = phone;
        this.email = email == null ? "" : email;
        this.address = address == null ? "" : address;
        this.note = note == null ? "" : note;
        this.orderCount = orderCount;
    }

    public long getId() {
        return id;
    }

    public String getName() {
        return name;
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

    public int getOrderCount() {
        return orderCount;
    }
}