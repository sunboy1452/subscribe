package com.yueguanji.backend.auth;

import com.yueguanji.backend.common.ApiException;
import com.yueguanji.backend.audit.OperationLogContext;
import com.yueguanji.backend.users.EmployeeUser;
import com.yueguanji.backend.users.EmployeeUserRepository;
import com.yueguanji.backend.users.MiniProgramUserInfo;
import com.yueguanji.backend.users.UserStatus;
import com.yueguanji.backend.users.UserType;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Base64;
import java.util.Map;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

@Service
public class MiniProgramAuthService {
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final Logger LOGGER = LoggerFactory.getLogger(MiniProgramAuthService.class);
    private final EmployeeUserRepository userRepository;
    private final MiniProgramSessionRepository sessionRepository;
    private final RestClient restClient;
    private final ObjectMapper objectMapper;
    private final String appId;
    private final String appSecret;
    private final Duration sessionDuration;
    private volatile CachedWechatAccessToken cachedWechatAccessToken;

    public MiniProgramAuthService(
            EmployeeUserRepository userRepository,
            MiniProgramSessionRepository sessionRepository,
            ObjectMapper objectMapper,
            @Value("${app.wechat.app-id:}") String appId,
            @Value("${app.wechat.app-secret:}") String appSecret,
            @Value("${app.mini-program.session-days:30}") long sessionDays) {
        this.userRepository = userRepository;
        this.sessionRepository = sessionRepository;
        this.objectMapper = objectMapper;
        this.appId = appId == null ? "" : appId.trim();
        this.appSecret = appSecret == null ? "" : appSecret.trim();
        this.sessionDuration = Duration.ofDays(Math.max(1, Math.min(365, sessionDays)));
        this.restClient = RestClient.create();
    }

    @Transactional
    public MiniProgramLoginResponse loginWithWechatCode(String code) {
        if (!StringUtils.hasText(code)) {
            throw ApiException.badRequest("WECHAT_CODE_REQUIRED", "微信登录凭证不能为空。");
        }

        String openId = exchangeCodeForOpenId(code.trim());
        EmployeeUser user = findOrCreateWechatUser(openId);
        if (user.getStatus() != UserStatus.ENABLED) {
            throw new ApiException(HttpStatus.FORBIDDEN, "USER_DISABLED", "该账号已停用，请联系食堂服务台。");
        }
        OperationLogContext.markActor(user.getId(), user.getName(), user.getUserType().label());

        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(randomBytes(32));
        Instant now = Instant.now();
        Instant expiresAt = now.plus(sessionDuration);
        sessionRepository.save(new MiniProgramSession(hashToken(token), user.getId(), now, expiresAt));
        return new MiniProgramLoginResponse(token, expiresAt);
    }

    @Transactional
    public MiniProgramUserInfo updateCurrentPhone(String authorizationHeader, String phoneCode) {
        if (!StringUtils.hasText(phoneCode)) {
            throw ApiException.badRequest("WECHAT_PHONE_CODE_REQUIRED", "手机号授权凭证不能为空。");
        }

        EmployeeUser user = authenticatedUser(authorizationHeader);
        String openId = user.getMiniProgramOpenId();
        if (!StringUtils.hasText(openId)) {
            throw ApiException.unauthorized();
        }

        WechatAuthorizedPhone phone = exchangePhoneCodeForNumber(phoneCode.trim(), openId);
        user.setPhone(phone.value());
        return MiniProgramUserInfo.from(user);
    }

    @Transactional(readOnly = true)
    public MiniProgramUserInfo currentUser(String authorizationHeader) {
        EmployeeUser user = authenticatedUser(authorizationHeader);
        return MiniProgramUserInfo.from(user);
    }

    @Transactional
    public MiniProgramUserInfo updateCurrentNickname(String authorizationHeader, String nickname) {
        EmployeeUser user = authenticatedUser(authorizationHeader);
        user.setMiniProgramNickname(nickname.trim());
        return MiniProgramUserInfo.from(user);
    }

    @Transactional
    public MiniProgramUserInfo updateCurrentAvatar(String authorizationHeader, String avatarUrl) {
        EmployeeUser user = authenticatedUser(authorizationHeader);
        user.setAvatar(avatarUrl);
        return MiniProgramUserInfo.from(user);
    }

    @Transactional
    public void logout(String authorizationHeader) {
        String token = readBearerToken(authorizationHeader);
        sessionRepository.findById(hashToken(token)).ifPresent(session -> {
            userRepository.findById(session.getUserId()).ifPresent(user -> OperationLogContext.markActor(user.getId(), user.getName(), user.getUserType().label()));
            session.revoke();
        });
    }

    private String exchangeCodeForOpenId(String code) {
        if (!StringUtils.hasText(appId) || !StringUtils.hasText(appSecret)) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "WECHAT_LOGIN_NOT_CONFIGURED", "微信快捷登录尚未配置，请联系管理员。");
        }

        String body;
        try {
            body = restClient.get()
                    .uri(uriBuilder -> uriBuilder
                            .scheme("https")
                            .host("api.weixin.qq.com")
                            .path("/sns/jscode2session")
                            .queryParam("appid", appId)
                            .queryParam("secret", appSecret)
                            .queryParam("js_code", code)
                            .queryParam("grant_type", "authorization_code")
                            .build())
                    .retrieve()
                    .body(String.class);
        } catch (RestClientException exception) {
            // Avoid logging the exception itself: its request URI contains the AppSecret.
            LOGGER.warn("WeChat code2Session transport failed ({})", exception.getClass().getSimpleName());
            throw new ApiException(HttpStatus.BAD_GATEWAY, "WECHAT_AUTH_UNAVAILABLE", "微信登录服务暂时不可用，请稍后重试。");
        }

        if (!StringUtils.hasText(body)) {
            throw new ApiException(HttpStatus.BAD_GATEWAY, "WECHAT_EMPTY_RESPONSE", "微信登录服务返回了空响应，请稍后重试。");
        }

        WechatSessionResponse response;
        try {
            response = objectMapper.readValue(body, WechatSessionResponse.class);
        } catch (JacksonException exception) {
            LOGGER.warn("WeChat code2Session returned an unreadable JSON body ({})", exception.getClass().getSimpleName());
            throw new ApiException(HttpStatus.BAD_GATEWAY, "WECHAT_INVALID_RESPONSE", "微信登录服务响应格式异常，请稍后重试。");
        }

        if (response == null) {
            throw new ApiException(HttpStatus.BAD_GATEWAY, "WECHAT_EMPTY_RESPONSE", "微信登录服务返回了空响应，请稍后重试。");
        }
        if (response.errcode() != null && response.errcode() != 0) {
            LOGGER.warn("WeChat code2Session returned errcode {}", response.errcode());
            throw mapWechatError(response.errcode());
        }
        if (!StringUtils.hasText(response.openid())) {
            throw new ApiException(HttpStatus.BAD_GATEWAY, "WECHAT_OPENID_MISSING", "微信登录服务未返回用户标识，请稍后重试。");
        }
        return response.openid();
    }

    private WechatAuthorizedPhone exchangePhoneCodeForNumber(String code, String openId) {
        String accessToken = getWechatAccessToken();
        String body;
        try {
            body = restClient.post()
                    .uri(uriBuilder -> uriBuilder
                            .scheme("https")
                            .host("api.weixin.qq.com")
                            .path("/wxa/business/getuserphonenumber")
                            .queryParam("access_token", accessToken)
                            .build())
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of("code", code, "openid", openId))
                    .retrieve()
                    .body(String.class);
        } catch (RestClientException exception) {
            // Do not log the exception itself because its request URI includes the access token.
            LOGGER.warn("WeChat phone number request failed ({})", exception.getClass().getSimpleName());
            throw new ApiException(HttpStatus.BAD_GATEWAY, "WECHAT_PHONE_AUTH_UNAVAILABLE", "微信手机号授权服务暂时不可用，请重试。");
        }

        if (!StringUtils.hasText(body)) {
            throw new ApiException(HttpStatus.BAD_GATEWAY, "WECHAT_PHONE_EMPTY_RESPONSE", "微信手机号授权服务返回了空响应，请重试。");
        }

        WechatPhoneNumberResponse response;
        try {
            response = objectMapper.readValue(body, WechatPhoneNumberResponse.class);
        } catch (JacksonException exception) {
            LOGGER.warn("WeChat phone number API returned unreadable JSON ({})", exception.getClass().getSimpleName());
            throw new ApiException(HttpStatus.BAD_GATEWAY, "WECHAT_PHONE_INVALID_RESPONSE", "微信手机号授权服务响应格式异常，请重试。");
        }

        if (response == null) {
            throw new ApiException(HttpStatus.BAD_GATEWAY, "WECHAT_PHONE_EMPTY_RESPONSE", "微信手机号授权服务返回了空响应，请重试。");
        }
        if (response.errcode() != null && response.errcode() != 0) {
            LOGGER.warn("WeChat phone number API returned errcode {}", response.errcode());
            throw mapWechatPhoneError(response.errcode());
        }
        if (response.phone_info() == null || !StringUtils.hasText(response.phone_info().phoneNumber())) {
            throw new ApiException(HttpStatus.BAD_GATEWAY, "WECHAT_PHONE_MISSING", "微信没有返回手机号，请重新授权。");
        }
        if (response.phone_info().watermark() != null
                && StringUtils.hasText(response.phone_info().watermark().appid())
                && !appId.equals(response.phone_info().watermark().appid())) {
            throw new ApiException(HttpStatus.BAD_GATEWAY, "WECHAT_PHONE_APP_MISMATCH", "手机号授权信息与当前小程序不匹配。");
        }

        String phoneNumber = response.phone_info().phoneNumber().trim();
        String purePhoneNumber = response.phone_info().purePhoneNumber();
        String countryCode = response.phone_info().countryCode();
        // Existing user records normally store mainland numbers without +86.
        String storedPhone = "86".equals(countryCode) && StringUtils.hasText(purePhoneNumber)
                ? purePhoneNumber.trim()
                : phoneNumber;
        if (storedPhone.length() > 32) {
            throw new ApiException(HttpStatus.BAD_GATEWAY, "WECHAT_PHONE_INVALID", "微信返回的手机号格式无效，请重试。");
        }
        return new WechatAuthorizedPhone(storedPhone);
    }

    private String getWechatAccessToken() {
        CachedWechatAccessToken cached = cachedWechatAccessToken;
        if (cached != null && cached.expiresAt().isAfter(Instant.now())) {
            return cached.value();
        }

        synchronized (this) {
            cached = cachedWechatAccessToken;
            if (cached != null && cached.expiresAt().isAfter(Instant.now())) {
                return cached.value();
            }

            String body;
            try {
                body = restClient.post()
                        .uri("https://api.weixin.qq.com/cgi-bin/stable_token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(Map.of(
                                "grant_type", "client_credential",
                                "appid", appId,
                                "secret", appSecret,
                                "force_refresh", false))
                        .retrieve()
                        .body(String.class);
            } catch (RestClientException exception) {
                // Never log a request body that contains the AppSecret.
                LOGGER.warn("WeChat stable access token request failed ({})", exception.getClass().getSimpleName());
                throw new ApiException(HttpStatus.BAD_GATEWAY, "WECHAT_TOKEN_UNAVAILABLE", "微信服务凭证暂时不可用，请稍后重试。");
            }

            if (!StringUtils.hasText(body)) {
                throw new ApiException(HttpStatus.BAD_GATEWAY, "WECHAT_TOKEN_EMPTY_RESPONSE", "微信服务凭证接口返回了空响应。");
            }

            WechatStableTokenResponse response;
            try {
                response = objectMapper.readValue(body, WechatStableTokenResponse.class);
            } catch (JacksonException exception) {
                LOGGER.warn("WeChat stable token API returned unreadable JSON ({})", exception.getClass().getSimpleName());
                throw new ApiException(HttpStatus.BAD_GATEWAY, "WECHAT_TOKEN_INVALID_RESPONSE", "微信服务凭证响应格式异常。");
            }

            if (response == null || !StringUtils.hasText(response.access_token())
                    || response.expires_in() == null || response.expires_in() <= 0) {
                if (response != null && response.errcode() != null && response.errcode() != 0) {
                    LOGGER.warn("WeChat stable token API returned errcode {}", response.errcode());
                }
                throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "WECHAT_TOKEN_INVALID", "微信服务凭证无效，请联系管理员检查小程序配置。");
            }

            long cacheSeconds = Math.max(60, response.expires_in() - 300L);
            cachedWechatAccessToken = new CachedWechatAccessToken(
                    response.access_token(), Instant.now().plusSeconds(cacheSeconds));
            return response.access_token();
        }
    }

    private ApiException mapWechatPhoneError(int errcode) {
        return switch (errcode) {
            case 40029 -> new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_WECHAT_PHONE_CODE", "手机号授权凭证已失效，请重新授权手机号。");
            case 40013, 40125 -> new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "WECHAT_LOGIN_CONFIG_INVALID", "微信登录配置无效，请联系管理员。");
            case 40001, 42001 -> new ApiException(HttpStatus.BAD_GATEWAY, "WECHAT_ACCESS_TOKEN_INVALID", "微信服务凭证已失效，请稍后重试。");
            case 45011 -> new ApiException(HttpStatus.TOO_MANY_REQUESTS, "WECHAT_RATE_LIMITED", "微信登录请求过于频繁，请稍后重试。");
            case -1 -> new ApiException(HttpStatus.BAD_GATEWAY, "WECHAT_TEMPORARY_ERROR", "微信登录服务暂时繁忙，请稍后重试。");
            default -> new ApiException(HttpStatus.BAD_GATEWAY, "WECHAT_PHONE_AUTH_FAILED", "微信手机号授权失败，请重新授权手机号。");
        };
    }

    private ApiException mapWechatError(int errcode) {
        return switch (errcode) {
            case 40029 -> new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_WECHAT_CODE", "微信登录凭证已失效，请重新点击登录。");
            case 40013, 40125 -> new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "WECHAT_LOGIN_CONFIG_INVALID", "微信登录配置无效，请联系管理员。");
            case 40226 -> new ApiException(HttpStatus.FORBIDDEN, "WECHAT_LOGIN_BLOCKED", "微信暂时无法完成登录，请稍后重试。");
            case 45011 -> new ApiException(HttpStatus.TOO_MANY_REQUESTS, "WECHAT_RATE_LIMITED", "微信登录请求过于频繁，请稍后重试。");
            case -1 -> new ApiException(HttpStatus.BAD_GATEWAY, "WECHAT_TEMPORARY_ERROR", "微信登录服务暂时繁忙，请稍后重试。");
            default -> new ApiException(HttpStatus.BAD_GATEWAY, "WECHAT_AUTH_FAILED", "微信登录失败，请稍后重试。");
        };
    }

    private EmployeeUser findOrCreateWechatUser(String openId) {
        return userRepository.findByMiniProgramOpenId(openId)
                .orElseGet(() -> registerWechatUser(openId));
    }

    private EmployeeUser registerWechatUser(String openId) {
        String id;
        do {
            id = "U" + UUID.randomUUID().toString().replace("-", "").substring(0, 10).toUpperCase(java.util.Locale.ROOT);
        } while (userRepository.existsById(id));

        EmployeeUser user = new EmployeeUser(
                id, "微信用户", "", "", UserStatus.ENABLED, UserType.ORDINARY_USER, LocalDate.now(), null, null);
        user.linkMiniProgram(openId);
        return userRepository.save(user);
    }

    private EmployeeUser authenticatedUser(String authorizationHeader) {
        String token = readBearerToken(authorizationHeader);
        MiniProgramSession session = sessionRepository
                .findByTokenHashAndRevokedFalseAndExpiresAtAfter(hashToken(token), Instant.now())
                .orElseThrow(ApiException::unauthorized);
        EmployeeUser user = userRepository.findById(session.getUserId()).orElseThrow(ApiException::unauthorized);
        if (user.getStatus() != UserStatus.ENABLED) throw ApiException.unauthorized();
        OperationLogContext.markActor(user.getId(), user.getName(), user.getUserType().label());
        return user;
    }

    private static String readBearerToken(String value) {
        if (value == null || !value.regionMatches(true, 0, "Bearer ", 0, 7)) throw ApiException.unauthorized();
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

    private record WechatSessionResponse(String openid, Integer errcode, String errmsg) {}
    private record WechatStableTokenResponse(String access_token, Integer expires_in, Integer errcode, String errmsg) {}
    private record WechatPhoneNumberResponse(WechatPhoneInfo phone_info, Integer errcode, String errmsg) {}
    private record WechatPhoneInfo(
            String phoneNumber,
            String purePhoneNumber,
            String countryCode,
            WechatPhoneWatermark watermark) {}
    private record WechatPhoneWatermark(String appid, Long timestamp) {}
    private record WechatAuthorizedPhone(String value) {}
    private record CachedWechatAccessToken(String value, Instant expiresAt) {}
}
