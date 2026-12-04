package com.quanly.api.security;

import java.util.List;

import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;

import com.quanly.api.entity.User;
import com.quanly.api.repository.UserRepository;
import com.quanly.api.service.SessionService;

/**
 * Sau khi chu ky va han cua token da hop le, kiem tra tiep o MOI yeu cau:
 * 1) phien dang nhap (sid) con hieu luc, chua bi thu hoi;
 * 2) tai khoan con ton tai va dang hoat dong;
 * 3) vai tro lay tu database, khong tin noi dung token.
 */
@Component
public class DatabaseJwtAuthenticationConverter implements Converter<Jwt, AbstractAuthenticationToken> {

    public static final String PASSWORD_CHANGE_REQUIRED = "PASSWORD_CHANGE_REQUIRED";

    private final UserRepository userRepository;
    private final SessionService sessionService;

    public DatabaseJwtAuthenticationConverter(UserRepository userRepository,
                                              SessionService sessionService) {
        this.userRepository = userRepository;
        this.sessionService = sessionService;
    }

    @Override
    public AbstractAuthenticationToken convert(Jwt jwt) {
        Long userId = parseId(jwt.getSubject());
        Long sessionId = parseId(jwt.getClaimAsString("sid"));

        if (!sessionService.isSessionValid(sessionId, userId)) {
            throw new InvalidBearerTokenException("Phiên đăng nhập không còn hiệu lực");
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new InvalidBearerTokenException("Tài khoản không tồn tại"));

        if (!Boolean.TRUE.equals(user.getActive())) {
            throw new InvalidBearerTokenException("Tài khoản đã bị khóa");
        }

        String role = user.getRole();
        if (!"OWNER".equals(role) && !"STAFF".equals(role)) {
            throw new InvalidBearerTokenException("Vai trò không hợp lệ");
        }

        List<GrantedAuthority> authorities;
        if (Boolean.TRUE.equals(user.getMustChangePassword())) {
            // Bi buoc doi mat khau: khong co ROLE_*, chi di qua duoc /me va /change-password.
            authorities = List.of(new SimpleGrantedAuthority(PASSWORD_CHANGE_REQUIRED));
        } else {
            authorities = List.of(new SimpleGrantedAuthority("ROLE_" + role));
        }
        return new JwtAuthenticationToken(jwt, authorities, user.getUsername());
    }

    private static Long parseId(String value) {
        if (value == null) {
            throw new InvalidBearerTokenException("Token không hợp lệ");
        }
        try {
            return Long.valueOf(value);
        } catch (NumberFormatException e) {
            throw new InvalidBearerTokenException("Token không hợp lệ");
        }
    }
}