package com.example.quanlydonhang.api;

/** Doi ngay gio dang ISO cua may chu (2026-11-07T10:20:30...) sang dd/MM/yyyy HH:mm. */
public final class ApiDates {

    private ApiDates() {
    }

    public static String display(String iso) {
        if (iso == null || iso.length() < 16 || iso.charAt(10) != 'T') {
            return iso == null ? "" : iso;
        }
        try {
            String year = iso.substring(0, 4);
            String month = iso.substring(5, 7);
            String day = iso.substring(8, 10);
            String time = iso.substring(11, 16);
            return day + "/" + month + "/" + year + " " + time;
        } catch (RuntimeException e) {
            return iso;
        }
    }
}