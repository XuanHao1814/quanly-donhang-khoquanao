package com.quanly.api.config;

import java.util.regex.Pattern;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import com.quanly.api.entity.User;
import com.quanly.api.exception.ApiException;
import com.quanly.api.repository.UserRepository;
import com.quanly.api.service.PasswordPolicy;

/**
 * Tao tai khoan OWNER dau tien tu bien moi truong, chi khi chua co OWNER nao.
 * Khong ghi mat khau vao nhat ky.
 */
@Component
public class OwnerBootstrapRunner implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(OwnerBootstrapRunner.class);
    private static final Pattern USERNAME_PATTERN = Pattern.compile("^[A-Za-z0-9._-]{3,50}$");

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final String ownerUsername;
    private final String ownerPassword;

    public OwnerBootstrapRunner(UserRepository userRepository,
                                PasswordEncoder passwordEncoder,
                                @Value("${app.bootstrap.owner.username:}") String ownerUsername,
                                @Value("${app.bootstrap.owner.password:}") String ownerPassword) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.ownerUsername = ownerUsername == null ? "" : ownerUsername.trim();
        this.ownerPassword = ownerPassword == null ? "" : ownerPassword;
    }

    @Override
    public void run(ApplicationArguments args) {
        boolean hasUsername = !ownerUsername.isEmpty();
        boolean hasPassword = !ownerPassword.isEmpty();

        if (userRepository.existsByRole("OWNER")) {
            if (hasUsername || hasPassword) {
                log.warn("Đã có tài khoản OWNER. Hãy xóa các biến môi trường "
                        + "QUANLY_OWNER_USERNAME và QUANLY_OWNER_PASSWORD.");
            }
            return;
        }

        if (!hasUsername || !hasPassword) {
            log.warn("Chưa có tài khoản OWNER nào. Hãy đặt cả hai biến môi trường "
                    + "QUANLY_OWNER_USERNAME và QUANLY_OWNER_PASSWORD rồi khởi động lại máy chủ.");
            return;
        }

        if (!USERNAME_PATTERN.matcher(ownerUsername).matches()) {
            throw new IllegalStateException("QUANLY_OWNER_USERNAME không hợp lệ: "
                    + "chỉ dùng 3-50 ký tự gồm chữ không dấu, số, dấu chấm, gạch dưới, gạch ngang.");
        }

        try {
            PasswordPolicy.check(ownerPassword, ownerUsername);
        } catch (ApiException e) {
            throw new IllegalStateException(
                    "QUANLY_OWNER_PASSWORD không đạt yêu cầu: " + e.getMessage());
        }

        User owner = new User();
        owner.setUsername(ownerUsername);
        owner.setPasswordHash(passwordEncoder.encode(ownerPassword));
        owner.setFullName("Chủ cửa hàng");
        owner.setRole("OWNER");
        owner.setActive(Boolean.TRUE);
        owner.setMustChangePassword(Boolean.FALSE);
        userRepository.save(owner);

        log.info("Đã tạo tài khoản OWNER đầu tiên với tên đăng nhập: {}. "
                        + "Hãy xóa các biến môi trường QUANLY_OWNER_USERNAME và QUANLY_OWNER_PASSWORD.",
                ownerUsername);
    }
}