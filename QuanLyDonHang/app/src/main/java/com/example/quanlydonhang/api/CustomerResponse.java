package com.example.quanlydonhang.api;

import com.example.quanlydonhang.CustomerItem;

/** Khach hang do may chu tra ve (GET /api/customers). */
public class CustomerResponse {

    private long id;
    private String fullName;
    private String phone;
    private String email;
    private String address;
    private String note;

    public long getId() {
        return id;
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

    /** Doi sang CustomerItem de dung voi giao dien hien co (API khong co so don nen de 0). */
    public CustomerItem toItem() {
        return new CustomerItem(id,
                fullName == null ? "" : fullName,
                phone == null ? "" : phone,
                email, address, note, 0);
    }
}