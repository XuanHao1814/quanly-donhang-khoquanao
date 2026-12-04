package com.example.quanlydonhang.api;

/** Ket qua xoa khach do may chu tra ve: result la DELETED hoac MARKED_DELETED. */
public class CustomerDeleteResponse {

    private String result;
    private String message;

    public String getResult() {
        return result;
    }

    public String getMessage() {
        return message;
    }
}