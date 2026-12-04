package com.quanly.api.security;

import java.io.IOException;

import jakarta.servlet.http.HttpServletResponse;

public final class JsonErrorWriter {

    private JsonErrorWriter() {
    }

    /**
     * Chi truyen vao chuoi co dinh (khong chua dau nhay kep), khong truyen du lieu nguoi dung.
     */
    public static void write(HttpServletResponse response, int status, String error, String message)
            throws IOException {
        response.setStatus(status);
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        String body = "{\"status\":" + status
                + ",\"error\":\"" + error + "\""
                + ",\"message\":\"" + message + "\"}";
        response.getWriter().write(body);
    }
}