package com.quanly.api.dto;

import com.quanly.api.entity.User;

public record UserInfoResponse(
        Long id,
        String username,
        String fullName,
        String phone,
        String role,
        boolean active,
        boolean mustChangePassword) {

    public static UserInfoResponse from(User user) {
        return new UserInfoResponse(
                user.getId(),
                user.getUsername(),
                user.getFullName(),
                user.getPhone(),
                user.getRole(),
                Boolean.TRUE.equals(user.getActive()),
                Boolean.TRUE.equals(user.getMustChangePassword()));
    }
}