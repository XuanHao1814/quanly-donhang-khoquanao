package com.quanly.api.service;

import java.util.Optional;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.quanly.api.dto.TokenResponse;
import com.quanly.api.dto.UserInfoResponse;
import com.quanly.api.entity.User;
import com.quanly.api.exception.ApiException;
import com.quanly.api.repository.UserRepository;
import com.quanly.api.security.JwtService;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final SessionService sessionService;
    private final JwtService jwtService;
    private final String dummyHash;

    public AuthService(UserRepository userRepository,
                       PasswordEncoder passwordEncoder,
                       SessionService sessionService,
                       JwtService jwtService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.sessionService = sessionService;
        this.jwtService = jwtService;
        // Ma bam gia, chi de so sanh khi ten dang nhap khong ton tai (cho thoi gian tra loi dong deu)
        this.dummyHash = passwordEncoder.encode("khong-dung-de-dang-nhap-0");
    }

    @Transactional
    public TokenResponse login(String username, String password, String deviceName) {
        String name = username == null ? "" : username.trim();
        Optional<User> found = userRepository.findByUsername(name);

        boolean passwordOk = false;
        if (found.isPresent() && PasswordPolicy.utf8Length(password) <= PasswordPolicy.MAX_BYTES) {
            passwordOk = passwordEncoder.matches(password, found.get().getPasswordHash());
        } else {
            passwordEncoder.matches("x", dummyHash);
        }
        if (!passwordOk) {
            throw new ApiException(401, "INVALID_CREDENTIALS", "Sai tên đăng nhập hoặc mật khẩu");
        }

        User user = found.get();
        if (!Boolean.TRUE.equals(user.getActive())) {
            throw new ApiException(403, "ACCOUNT_LOCKED",
                    "Tài khoản đã bị khóa. Vui lòng liên hệ chủ cửa hàng");
        }
        return issueTokens(user, sessionService.createSession(user.getId(), deviceName));
    }

    @Transactional
    public TokenResponse refresh(String refreshToken) {
        SessionService.NewSession newSession = sessionService.rotate(refreshToken)
                .orElseThrow(AuthService::invalidRefreshToken);
        User user = userRepository.findById(newSession.session().getUserId())
                .orElseThrow(AuthService::invalidRefreshToken);
        if (!Boolean.TRUE.equals(user.getActive())) {
            throw invalidRefreshToken();
        }
        return issueTokens(user, newSession);
    }

    @Transactional
    public void logout(String refreshToken) {
        sessionService.revokeByRefreshToken(refreshToken, SessionService.REASON_LOGOUT);
    }

    @Transactional(readOnly = true)
    public UserInfoResponse me(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ApiException(401, "UNAUTHORIZED",
                        "Bạn cần đăng nhập để thực hiện thao tác này"));
        return UserInfoResponse.from(user);
    }

    @Transactional
    public void changePassword(Long userId, String currentPassword, String newPassword) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ApiException(401, "UNAUTHORIZED",
                        "Bạn cần đăng nhập để thực hiện thao tác này"));

        boolean currentOk = PasswordPolicy.utf8Length(currentPassword) <= PasswordPolicy.MAX_BYTES
                && passwordEncoder.matches(currentPassword, user.getPasswordHash());
        if (!currentOk) {
            throw new ApiException(400, "INVALID_CURRENT_PASSWORD", "Mật khẩu hiện tại không đúng");
        }
        PasswordPolicy.check(newPassword, user.getUsername());
        if (newPassword.equals(currentPassword)) {
            throw new ApiException(400, "WEAK_PASSWORD", "Mật khẩu mới phải khác mật khẩu hiện tại");
        }

        user.setPasswordHash(passwordEncoder.encode(newPassword));
        user.setMustChangePassword(false);
        userRepository.save(user);
        sessionService.revokeAllForUser(userId, SessionService.REASON_PASSWORD_CHANGED);
    }

    private TokenResponse issueTokens(User user, SessionService.NewSession newSession) {
        JwtService.AccessToken accessToken =
                jwtService.createAccessToken(user.getId(), newSession.session().getId());
        return new TokenResponse(
                accessToken.value(),
                "Bearer",
                accessToken.expiresInSeconds(),
                newSession.refreshToken(),
                UserInfoResponse.from(user));
    }

    private static ApiException invalidRefreshToken() {
        return new ApiException(401, "INVALID_REFRESH_TOKEN",
                "Phiên đăng nhập đã hết hạn hoặc không hợp lệ. Vui lòng đăng nhập lại");
    }
}