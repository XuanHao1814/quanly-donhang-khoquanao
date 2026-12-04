package com.example.quanlydonhang.api;

/** Ket qua GET /api/health. Ten truong phai trung ten truong trong JSON cua may chu. */
public class HealthResponse {

    private String status;
    private String message;
    private String time;

    public String getStatus() {
        return status;
    }

    public String getMessage() {
        return message;
    }

    public String getTime() {
        return time;
    }
}