package com.quanly.api.security;

import java.io.IOException;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@Component
public class RestAccessDeniedHandler implements AccessDeniedHandler {

    @Override
    public void handle(HttpServletRequest request,
                       HttpServletResponse response,
                       AccessDeniedException accessDeniedException) throws IOException {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        boolean mustChangePassword = authentication != null
                && authentication.getAuthorities().stream()
                .anyMatch(a -> DatabaseJwtAuthenticationConverter.PASSWORD_CHANGE_REQUIRED
                        .equals(a.getAuthority()));

        if (mustChangePassword) {
            JsonErrorWriter.write(response, 403, "PASSWORD_CHANGE_REQUIRED",
                    "Bạn cần đổi mật khẩu trước khi tiếp tục sử dụng hệ thống");
        } else {
            JsonErrorWriter.write(response, 403, "FORBIDDEN",
                    "Bạn không có quyền thực hiện thao tác này");
        }
    }
}