package com.quanly.api.service;

import java.time.LocalDateTime;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.quanly.api.entity.UserSession;
import com.quanly.api.repository.UserSessionRepository;
import com.quanly.api.security.TokenHasher;

@Service
public class SessionService {

    public static final String REASON_LOGOUT = "LOGOUT";
    public static final String REASON_PASSWORD_CHANGED = "PASSWORD_CHANGED";
    public static final String REASON_PASSWORD_RESET = "PASSWORD_RESET";
    public static final String REASON_ACCOUNT_LOCKED = "ACCOUNT_LOCKED";

    /** Ket qua tao hoac doi phien: phien + Refresh Token goc (chi tra ve MOT lan, khong luu). */
    public record NewSession(UserSession session, String refreshToken) {
    }

    private final UserSessionRepository sessionRepository;
    private final long refreshDays;

    public SessionService(UserSessionRepository sessionRepository,
                          @Value("${app.security.refresh-token.expiration-days}") long refreshDays) {
        this.sessionRepository = sessionRepository;
        this.refreshDays = refreshDays;
    }

    @Transactional
    public NewSession createSession(Long userId, String deviceName) {
        String refreshToken = TokenHasher.newRefreshToken();
        LocalDateTime now = LocalDateTime.now();

        UserSession session = new UserSession();
        session.setUserId(userId);
        session.setRefreshTokenHash(TokenHasher.sha256Hex(refreshToken));
        session.setDeviceName(truncate(deviceName, 100));
        session.setLastUsedAt(now);
        session.setExpiresAt(now.plusDays(refreshDays));
        sessionRepository.save(session);

        return new NewSession(session, refreshToken);
    }

    /**
     * Doi Refresh Token (xoay vong): neu token hop le, cap token moi cho cung phien;
     * token cu khong con dung duoc nua. Tra ve rong neu khong hop le, het han hoac da thu hoi.
     */
    @Transactional
    public Optional<NewSession> rotate(String refreshToken) {
        if (refreshToken == null || refreshToken.isBlank()) {
            return Optional.empty();
        }
        Optional<UserSession> found =
                sessionRepository.findByRefreshTokenHash(TokenHasher.sha256Hex(refreshToken));
        if (found.isEmpty()) {
            return Optional.empty();
        }

        UserSession session = found.get();
        LocalDateTime now = LocalDateTime.now();
        if (session.getRevokedAt() != null || !session.getExpiresAt().isAfter(now)) {
            return Optional.empty();
        }

        String newToken = TokenHasher.newRefreshToken();
        session.setRefreshTokenHash(TokenHasher.sha256Hex(newToken));
        session.setLastUsedAt(now);
        session.setExpiresAt(now.plusDays(refreshDays));
        sessionRepository.save(session);

        return Optional.of(new NewSession(session, newToken));
    }

    /** Thu hoi mot phien theo Refresh Token. Khong bao loi neu token khong ton tai. */
    @Transactional
    public void revokeByRefreshToken(String refreshToken, String reason) {
        if (refreshToken == null || refreshToken.isBlank()) {
            return;
        }
        sessionRepository.findByRefreshTokenHash(TokenHasher.sha256Hex(refreshToken))
                .ifPresent(session -> {
                    if (session.getRevokedAt() == null) {
                        session.setRevokedAt(LocalDateTime.now());
                        session.setRevokedReason(reason);
                        sessionRepository.save(session);
                    }
                });
    }

    /** Thu hoi tat ca phien dang hoat dong cua mot tai khoan. */
    @Transactional
    public int revokeAllForUser(Long userId, String reason) {
        return sessionRepository.revokeAllActiveByUserId(userId, LocalDateTime.now(), reason);
    }

    /** Kiem tra phien con hieu luc va thuoc ve dung tai khoan. Duoc goi o MOI yeu cau API. */
    @Transactional(readOnly = true)
    public boolean isSessionValid(Long sessionId, Long userId) {
        return sessionRepository.findById(sessionId)
                .filter(session -> session.getUserId().equals(userId)
                        && session.getRevokedAt() == null
                        && session.getExpiresAt().isAfter(LocalDateTime.now()))
                .isPresent();
    }

    private static String truncate(String value, int max) {
        if (value == null) {
            return null;
        }
        return value.length() <= max ? value : value.substring(0, max);
    }
}