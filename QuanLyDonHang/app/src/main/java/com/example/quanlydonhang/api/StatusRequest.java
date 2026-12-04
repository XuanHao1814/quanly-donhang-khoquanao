package com.example.quanlydonhang.api;

/** Du lieu gui len de bat hoac tat trang thai (PATCH .../status). */
public class StatusRequest {

    private final boolean active;

    public StatusRequest(boolean active) {
        this.active = active;
    }

    public boolean isActive() {
        return active;
    }
}