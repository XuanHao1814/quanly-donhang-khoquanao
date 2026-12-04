package com.example.quanlydonhang.api;

/** Du lieu gui khi huy don: ly do bat buoc, toi da 240 ky tu. */
public class OrderCancelRequest {

    private final String reason;

    public OrderCancelRequest(String reason) {
        this.reason = reason;
    }

    public String getReason() {
        return reason;
    }
}