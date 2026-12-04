package com.quanly.api.service;

import java.util.List;
import java.util.regex.Pattern;

import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.quanly.api.dto.UserInfoResponse;
import com.quanly.api.entity.User;
import com.quanly.api.exception.ApiException;
import com.quanly.api.repository.UserRepository;

@Service
public class UserManagementService {

    private static final Pattern USERNAME_PATTERN = Pattern.compile("^[A-Za-z0-9._-]{3,50}$");
    private static final Pattern PHONE_PATTERN = Pattern.compile("^\\+?[0-9]{8,15}$");

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final SessionService sessionService;

    public UserManagementService(UserRepository userRepository,
                                 PasswordEncoder passwordEncoder,
                                 SessionService sessionService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.sessionService = sessionService;
    }

    @Transactional(readOnly = true)
    public List<UserInfoResponse> list() {
        return userRepository.findAll(Sort.by("id")).stream()
                .map(UserInfoResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public UserInfoResponse get(Long id) {
        return UserInfoResponse.from(findOrThrow(id));
    }

    /** Luon tao tai khoan STAFF. Vai tro khong bao gio lay tu nguoi gui. */
    @Transactional
    public UserInfoResponse create(String username, String password, String fullName, String phone) {
        String name = username == null ? "" : username.trim();
        if (!USERNAME_PATTERN.matcher(name).matches()) {
            throw new ApiException(400, "INVALID_USERNAME",
                    "Tên đăng nhập gồm 3-50 ký tự: chữ không dấu, số, dấu chấm, gạch dưới, gạch ngang");
        }
        if (userRepository.existsByUsername(name)) {
            throw new ApiException(409, "USERNAME_EXISTS", "Tên đăng nhập đã tồn tại");
        }
        PasswordPolicy.check(password, name);

        User user = new User();
        user.setUsername(name);
        user.setPasswordHash(passwordEncoder.encode(password));
        user.setFullName(fullName.trim());
        user.setPhone(cleanPhone(phone));
        user.setRole("STAFF");
        user.setActive(Boolean.TRUE);
        user.setMustChangePassword(Boolean.FALSE);
        userRepository.save(user);
        return UserInfoResponse.from(user);
    }

    @Transactional
    public UserInfoResponse update(Long id, String fullName, String phone) {
        User user = findOrThrow(id);
        user.setFullName(fullName.trim());
        user.setPhone(cleanPhone(phone));
        userRepository.save(user);
        return UserInfoResponse.from(user);
    }

    @Transactional
    public UserInfoResponse setStatus(Long currentUserId, Long id, boolean active) {
        User target = findOrThrow(id);
        boolean currentlyActive = Boolean.TRUE.equals(target.getActive());

        if (!active) {
            if (target.getId().equals(currentUserId)) {
                throw new ApiException(400, "CANNOT_LOCK_SELF", "Bạn không thể tự khóa tài khoản của mình");
            }
            if ("OWNER".equals(target.getRole()) && currentlyActive
                    && userRepository.countByRoleAndActive("OWNER", Boolean.TRUE) <= 1) {
                throw new ApiException(409, "LAST_OWNER",
                        "Không thể khóa tài khoản OWNER cuối cùng đang hoạt động");
            }
        }

        if (active != currentlyActive) {
            target.setActive(active);
            userRepository.save(target);
            if (!active) {
                sessionService.revokeAllForUser(target.getId(), SessionService.REASON_ACCOUNT_LOCKED);
            }
        }
        return UserInfoResponse.from(target);
    }

    @Transactional
    public void resetPassword(Long id, String newPassword) {
        User target = findOrThrow(id);
        if ("OWNER".equals(target.getRole())) {
            throw new ApiException(400, "OWNER_RESET_NOT_ALLOWED",
                    "Tài khoản OWNER hãy dùng chức năng đổi mật khẩu của chính mình");
        }
        PasswordPolicy.check(newPassword, target.getUsername());

        target.setPasswordHash(passwordEncoder.encode(newPassword));
        target.setMustChangePassword(Boolean.FALSE);
        userRepository.save(target);
        sessionService.revokeAllForUser(target.getId(), SessionService.REASON_PASSWORD_RESET);
    }

    private User findOrThrow(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ApiException(404, "USER_NOT_FOUND", "Không tìm thấy tài khoản"));
    }

    private static String cleanPhone(String phone) {
        if (phone == null || phone.isBlank()) {
            return null;
        }
        String value = phone.trim();
        if (!PHONE_PATTERN.matcher(value).matches()) {
            throw new ApiException(400, "INVALID_PHONE",
                    "Số điện thoại gồm 8-15 chữ số, có thể bắt đầu bằng dấu +");
        }
        return value;
    }
}