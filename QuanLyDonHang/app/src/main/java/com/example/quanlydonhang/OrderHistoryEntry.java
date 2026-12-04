package com.example.quanlydonhang;

/** Mot dong lich su doi trang thai cua don hang (du lieu mau). */
public class OrderHistoryEntry {

    private final String status;
    private final String time;
    private final String note; // co the null

    public OrderHistoryEntry(String status, String time, String note) {
        this.status = status;
        this.time = time;
        this.note = note;
    }

    public String getStatus() {
        return status;
    }

    public String getTime() {
        return time;
    }

    public String getNote() {
        return note;
    }
}