package com.quanly.api.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.quanly.api.dto.ChangePasswordRequest;
import com.quanly.api.dto.LoginRequest;
import com.quanly.api.dto.MessageResponse;
import com.quanly.api.dto.RefreshRequest;
import com.quanly.api.dto.TokenResponse;
import com.quanly.api.dto.UserInfoResponse;
import com.quanly.api.service.AuthService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    public TokenResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request.username(), request.password(), request.deviceName());
    }

    @PostMapping("/refresh")
    public TokenResponse refresh(@Valid @RequestBody RefreshRequest request) {
        return authService.refresh(request.refreshToken());
    }

    /** Luon tra 204, ke ca khi token khong ton tai hoac khong gui noi dung. */
    @PostMapping("/logout")
    public ResponseEntity<Void> logout(@RequestBody(required = false) RefreshRequest request) {
        authService.logout(request == null ? null : request.refreshToken());
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/me")
    public UserInfoResponse me(Authentication authentication) {
        return authService.me(currentUserId(authentication));
    }

    @PostMapping("/change-password")
    public MessageResponse changePassword(Authentication authentication,
                                          @Valid @RequestBody ChangePasswordRequest request) {
        authService.changePassword(currentUserId(authentication),
                request.currentPassword(), request.newPassword());
        return new MessageResponse("Đổi mật khẩu thành công. Vui lòng đăng nhập lại");
    }

    private static Long currentUserId(Authentication authentication) {
        Jwt jwt = (Jwt) authentication.getPrincipal();
        return Long.valueOf(jwt.getSubject());
    }
}