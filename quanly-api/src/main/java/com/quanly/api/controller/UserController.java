package com.quanly.api.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.quanly.api.dto.CreateUserRequest;
import com.quanly.api.dto.MessageResponse;
import com.quanly.api.dto.ResetPasswordRequest;
import com.quanly.api.dto.UpdateStatusRequest;
import com.quanly.api.dto.UpdateUserRequest;
import com.quanly.api.dto.UserInfoResponse;
import com.quanly.api.service.UserManagementService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserManagementService userService;

    public UserController(UserManagementService userService) {
        this.userService = userService;
    }

    @GetMapping
    public List<UserInfoResponse> list() {
        return userService.list();
    }

    @PostMapping
    public ResponseEntity<UserInfoResponse> create(@Valid @RequestBody CreateUserRequest request) {
        UserInfoResponse created = userService.create(
                request.username(), request.password(), request.fullName(), request.phone());
        return ResponseEntity.status(201).body(created);
    }

    @GetMapping("/{id}")
    public UserInfoResponse get(@PathVariable Long id) {
        return userService.get(id);
    }

    @PutMapping("/{id}")
    public UserInfoResponse update(@PathVariable Long id,
                                   @Valid @RequestBody UpdateUserRequest request) {
        return userService.update(id, request.fullName(), request.phone());
    }

    @PatchMapping("/{id}/status")
    public UserInfoResponse setStatus(Authentication authentication,
                                      @PathVariable Long id,
                                      @Valid @RequestBody UpdateStatusRequest request) {
        return userService.setStatus(currentUserId(authentication), id, request.active());
    }

    @PatchMapping("/{id}/reset-password")
    public MessageResponse resetPassword(@PathVariable Long id,
                                         @Valid @RequestBody ResetPasswordRequest request) {
        userService.resetPassword(id, request.newPassword());
        return new MessageResponse("Đã đặt lại mật khẩu. Nhân viên đăng nhập được ngay bằng mật khẩu mới");
    }

    private static Long currentUserId(Authentication authentication) {
        Jwt jwt = (Jwt) authentication.getPrincipal();
        return Long.valueOf(jwt.getSubject());
    }
}