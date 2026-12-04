package com.example.quanlydonhang.api;

/** Du lieu gui kem khi xac nhan, giao hang, hoan tat (ghi chu la tuy chon). */
public class OrderActionRequest {

    private final String note; // null = khong gui

    public OrderActionRequest(String note) {
        this.note = note;
    }

    public String getNote() {
        return note;
    }
}