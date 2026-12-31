package com.yueguanji.backend.users;

import com.yueguanji.backend.common.ApiException;
import com.yueguanji.backend.products.DishLikeService;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class EmployeeUserService {
    private final EmployeeUserRepository repository;
    private final PasswordEncoder passwordEncoder;
    private final DishLikeService dishLikeService;

    public EmployeeUserService(EmployeeUserRepository repository, PasswordEncoder passwordEncoder, DishLikeService dishLikeService) {
        this.repository = repository;
        this.passwordEncoder = passwordEncoder;
        this.dishLikeService = dishLikeService;
    }

    @Transactional(readOnly = true)
    public UserPageResponse list(String keyword, UserStatus status, UserType userType, int requestedPage, int requestedPageSize) {
        int page = Math.max(1, requestedPage);
        int pageSize = Math.min(100, Math.max(1, requestedPageSize));
        String normalizedKeyword = keyword == null || keyword.isBlank() ? null : keyword.trim();
        Page<EmployeeUser> result = repository.search(
                normalizedKeyword,
                status,
                userType,
                PageRequest.of(page - 1, pageSize, Sort.by(Sort.Direction.DESC, "added").and(Sort.by("id"))));

        List<UserResponse> users = result.getContent().stream().map(UserResponse::from).toList();
        UserPageResponse.Meta meta = new UserPageResponse.Meta(
                page,
                pageSize,
                result.getTotalElements(),
                result.getTotalPages(),
                repository.countByStatus(UserStatus.ENABLED),
                repository.countByStatus(UserStatus.DISABLED),
                repository.countByUserType(UserType.ORDINARY_USER),
                repository.countByUserType(UserType.SYSTEM_USER),
                repository.countByUserType(UserType.ORDERING_MERCHANT),
                repository.countByUserType(UserType.RESERVATION_MERCHANT));
        return new UserPageResponse(users, meta);
    }

    @Transactional(readOnly = true)
    public UserResponse get(String id) {
        return UserResponse.from(findUser(id));
    }

    @Transactional
    public UserResponse create(UserWriteRequest request) {
        String id = generateId();
        EmployeeUser user = new EmployeeUser(
                id,
                request.name().trim(),
                "",
                normalized(request.phone()),
                UserStatus.ENABLED,
                request.userType(),
                LocalDate.now(),
                null,
                null);
        user.updateProfile(normalizedOptional(request.realName()), normalizedOptional(request.avatar()), normalizedOptional(request.gender()), normalizedOptional(request.email()), normalizedOptional(request.wechatId()));
        updateCredentials(user, request.username(), request.password(), true);
        return UserResponse.from(repository.save(user));
    }

    @Transactional
    public UserResponse update(String id, UserUpdateRequest request) {
        EmployeeUser user = findUser(id);
        if (user.isProtectedAccount() && request.userType() != user.getUserType()) {
            throw ApiException.conflict("PROTECTED_USER", "系统管理员账号不能修改用户类型。");
        }
        user.update(request.name().trim(), normalized(request.phone()), request.userType());
        String wechatId = request.wechatId() == null ? user.getWechatId() : normalizedOptional(request.wechatId());
        user.updateProfile(normalizedOptional(request.realName()), normalizedOptional(request.avatar()), normalizedOptional(request.gender()), normalizedOptional(request.email()), wechatId);
        updateCredentials(user, request.username(), request.password(), false);
        return UserResponse.from(user);
    }

    @Transactional
    public UserResponse updateStatus(String id, UserStatus status) {
        EmployeeUser user = findUser(id);
        if (user.isProtectedAccount() && status == UserStatus.DISABLED) {
            throw ApiException.conflict("PROTECTED_USER", "系统管理员账号不能停用。");
        }
        user.setStatus(status);
        return UserResponse.from(user);
    }

    @Transactional
    public void delete(String id) {
        EmployeeUser user = findUser(id);
        if (user.isProtectedAccount()) {
            throw ApiException.conflict("PROTECTED_USER", "系统管理员账号不能删除。");
        }
        dishLikeService.deleteLikesForUser(id);
        repository.delete(user);
    }

    private EmployeeUser findUser(String id) {
        return repository.findById(id)
                .orElseThrow(() -> ApiException.notFound("USER_NOT_FOUND", "未找到该员工记录。"));
    }

    private String normalized(String value) {
        return value == null ? "" : value.trim();
    }

    private String normalizedOptional(String value) {
        String normalizedValue = normalized(value);
        return normalizedValue.isEmpty() ? null : normalizedValue;
    }

    private String generateId() {
        String id;
        do {
            id = "U" + UUID.randomUUID().toString().replace("-", "").substring(0, 10).toUpperCase(java.util.Locale.ROOT);
        } while (repository.existsById(id));
        return id;
    }

    private void updateCredentials(EmployeeUser user, String username, String password, boolean creating) {
        if (user.getUserType() == UserType.ORDINARY_USER) {
            user.setLoginCredentials(null, null);
            return;
        }

        String normalizedUsername = normalized(username);
        if (normalizedUsername.isEmpty()) {
            throw ApiException.badRequest("LOGIN_USERNAME_REQUIRED", "后台用户类型必须设置登录账号。");
        }
        Optional<EmployeeUser> usernameOwner = repository.findByUsernameIgnoreCase(normalizedUsername);
        if (usernameOwner.isPresent() && !usernameOwner.get().getId().equals(user.getId())) {
            throw ApiException.conflict("DUPLICATE_USERNAME", "该登录账号已被使用。");
        }

        String normalizedPassword = normalized(password);
        String passwordHash = user.getPasswordHash();
        if (!normalizedPassword.isEmpty()) {
            if (normalizedPassword.length() < 6) {
                throw ApiException.badRequest("WEAK_PASSWORD", "登录密码至少需要 6 位。");
            }
            passwordHash = passwordEncoder.encode(normalizedPassword);
        } else if (creating || passwordHash == null || passwordHash.isBlank()) {
            throw ApiException.badRequest("LOGIN_PASSWORD_REQUIRED", "请设置至少 6 位的后台登录密码。");
        }
        user.setLoginCredentials(normalizedUsername, passwordHash);
    }
}
