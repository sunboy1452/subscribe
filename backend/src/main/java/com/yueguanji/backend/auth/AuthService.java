package com.yueguanji.backend.auth;

import com.yueguanji.backend.common.ApiException;
import com.yueguanji.backend.audit.OperationLogContext;
import com.yueguanji.backend.users.EmployeeUser;
import com.yueguanji.backend.users.EmployeeUserRepository;
import com.yueguanji.backend.users.UserStatus;
import com.yueguanji.backend.users.UserType;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {
    private static final SecureRandom RANDOM = new SecureRandom();

    private final EmployeeUserRepository userRepository;
    private final AdminSessionRepository sessionRepository;
    private final PasswordEncoder passwordEncoder;
    private final Duration sessionDuration;
    private final String dummyPasswordHash;

    public AuthService(
            EmployeeUserRepository userRepository,
            AdminSessionRepository sessionRepository,
            PasswordEncoder passwordEncoder,
            @Value("${app.auth.session-hours}") long sessionHours) {
        this.userRepository = userRepository;
        this.sessionRepository = sessionRepository;
        this.passwordEncoder = passwordEncoder;
        this.sessionDuration = Duration.ofHours(Math.max(1, sessionHours));
        this.dummyPasswordHash = passwordEncoder.encode(Base64.getEncoder().encodeToString(randomBytes(32)));
    }

    @Transactional
    public LoginResponse login(String username, String password) {
        String normalizedUsername = username == null ? "" : username.trim();
        EmployeeUser user = userRepository.findByUsernameIgnoreCase(normalizedUsername).orElse(null);
        String storedHash = user == null || user.getPasswordHash() == null ? dummyPasswordHash : user.getPasswordHash();
        boolean passwordMatches = passwordEncoder.matches(password == null ? "" : password, storedHash);
        if (!isAllowedToLogin(user) || !passwordMatches) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS", "账号或密码错误。");
        }
        OperationLogContext.markActor(user.getId(), user.getName(), user.getUserType().label());

        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(randomBytes(32));
        Instant now = Instant.now();
        Instant expiresAt = now.plus(sessionDuration);
        sessionRepository.save(new AdminSession(hashToken(token), user.getId(), now, expiresAt));
        return new LoginResponse(token, expiresAt, AdminIdentity.from(user));
    }

    @Transactional(readOnly = true)
    public AdminIdentity authenticate(String authorizationHeader) {
        String token = readBearerToken(authorizationHeader);
        AdminSession session = sessionRepository
                .findByTokenHashAndRevokedFalseAndExpiresAtAfter(hashToken(token), Instant.now())
                .orElseThrow(ApiException::unauthorized);
        EmployeeUser user = userRepository.findById(session.getUserId()).orElseThrow(ApiException::unauthorized);
        if (!isAllowedToLogin(user)) throw ApiException.unauthorized();
        OperationLogContext.markActor(user.getId(), user.getName(), user.getUserType().label());
        return AdminIdentity.from(user);
    }

    @Transactional
    public void logout(String authorizationHeader) {
        String token = readBearerToken(authorizationHeader);
        sessionRepository.findById(hashToken(token)).ifPresent(session -> {
            userRepository.findById(session.getUserId()).ifPresent(user -> OperationLogContext.markActor(user.getId(), user.getName(), user.getUserType().label()));
            session.revoke();
        });
    }

    public String encodePassword(String password) {
        return passwordEncoder.encode(password);
    }

    private boolean isAllowedToLogin(EmployeeUser user) {
        return user != null
                && user.getStatus() == UserStatus.ENABLED
                && user.getUserType() != UserType.ORDINARY_USER
                && user.getUsername() != null
                && !user.getUsername().isBlank()
                && user.getPasswordHash() != null
                && !user.getPasswordHash().isBlank();
    }

    private String readBearerToken(String value) {
        if (value == null || !value.regionMatches(true, 0, "Bearer ", 0, 7)) {
            throw ApiException.unauthorized();
        }
        String token = value.substring(7).trim();
        if (token.isEmpty() || token.length() > 200) throw ApiException.unauthorized();
        return token;
    }

    private static String hashToken(String token) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8));
            return java.util.HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is not available", exception);
        }
    }

    private static byte[] randomBytes(int size) {
        byte[] bytes = new byte[size];
        RANDOM.nextBytes(bytes);
        return bytes;
    }
}
