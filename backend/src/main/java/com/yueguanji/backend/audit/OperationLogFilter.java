package com.yueguanji.backend.audit;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.net.URLDecoder;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.util.ContentCachingRequestWrapper;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
public class OperationLogFilter extends OncePerRequestFilter {
    private static final Logger LOGGER = LoggerFactory.getLogger(OperationLogFilter.class);
    private static final Pattern JSON_FIELD = Pattern.compile("(\"([^\"\\\\]+)\"\\s*:\\s*)(\"(?:\\\\.|[^\"\\\\])*\"|[^,}\\]]+)");
    private final OperationLogService logService;

    public OperationLogFilter(OperationLogService logService) {
        this.logService = logService;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !request.getRequestURI().startsWith(request.getContextPath() + "/api/");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain) throws ServletException, IOException {
        long startedAt = System.nanoTime();
        ContentCachingRequestWrapper wrappedRequest = new ContentCachingRequestWrapper(request, 16_384);
        try {
            filterChain.doFilter(wrappedRequest, response);
        } finally {
            String path = truncate(wrappedRequest.getRequestURI().substring(wrappedRequest.getContextPath().length()), 512);
            String method = truncate(wrappedRequest.getMethod(), 10);
            String actorId = attribute(wrappedRequest, OperationLogContext.ACTOR_ID, 36);
            String actorName = attribute(wrappedRequest, OperationLogContext.ACTOR_NAME, 100);
            String userType = attribute(wrappedRequest, OperationLogContext.USER_TYPE, 32);
            String requestInfo = requestInfo(wrappedRequest);
            String userAgent = truncate(wrappedRequest.getHeader("User-Agent"), 512);
            long durationMs = Math.max(0, (System.nanoTime() - startedAt) / 1_000_000);
            try {
                logService.record(method, path, response.getStatus(), durationMs, actorId, actorName, userType, requestInfo, truncate(wrappedRequest.getRemoteAddr(), 64), userAgent);
            } catch (RuntimeException exception) {
                LOGGER.error("Could not save operation log for {} {} ({})", method, path, exception.getClass().getSimpleName());
            }
        }
    }

    private static String attribute(HttpServletRequest request, String key, int maximumLength) {
        Object value = request.getAttribute(key);
        return value instanceof String text ? truncate(text, maximumLength) : null;
    }

    private static String requestInfo(ContentCachingRequestWrapper request) {
        List<String> parts = new ArrayList<>();
        String query = request.getQueryString();
        if (query != null && !query.isBlank()) parts.add("查询参数: " + sanitizeQuery(query));

        byte[] content = request.getContentAsByteArray();
        String contentType = request.getContentType();
        if (content.length > 0 && contentType != null && contentType.toLowerCase(Locale.ROOT).contains("json")) {
            Charset charset = request.getCharacterEncoding() == null ? StandardCharsets.UTF_8 : Charset.forName(request.getCharacterEncoding());
            String body = new String(content, charset);
            parts.add("请求体: " + sanitizeJsonBody(body));
        }
        return parts.isEmpty() ? "无参数" : truncate(String.join("\n", parts), 4_000);
    }

    private static String sanitizeQuery(String query) {
        List<String> parameters = new ArrayList<>();
        for (String pair : query.split("&")) {
            String[] keyAndValue = pair.split("=", 2);
            String key = decode(keyAndValue[0]);
            String value = keyAndValue.length > 1 && !sensitive(key) ? decode(keyAndValue[1]) : "[已脱敏]";
            parameters.add(key + "=" + value);
        }
        return String.join("&", parameters);
    }

    private static String sanitizeJsonBody(String body) {
        Matcher matcher = JSON_FIELD.matcher(body);
        StringBuffer sanitized = new StringBuffer();
        while (matcher.find()) {
            String replacement = sensitive(matcher.group(2))
                    ? matcher.group(1) + "\"[已脱敏]\""
                    : matcher.group(0);
            matcher.appendReplacement(sanitized, Matcher.quoteReplacement(replacement));
        }
        matcher.appendTail(sanitized);
        return truncate(sanitized.toString(), 4_000);
    }

    private static boolean sensitive(String key) {
        String normalized = key.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]", "");
        return normalized.contains("password") || normalized.contains("token") || normalized.contains("secret")
                || normalized.contains("authorization") || normalized.contains("code") || normalized.contains("phone")
                || normalized.contains("mobile") || normalized.contains("email") || normalized.contains("wechat")
                || normalized.contains("openid") || normalized.equals("name") || normalized.contains("realname")
                || normalized.contains("avatar") || normalized.contains("keyword") || normalized.contains("search")
                || normalized.equals("q");
    }

    private static String decode(String value) {
        try {
            return URLDecoder.decode(value, StandardCharsets.UTF_8);
        } catch (IllegalArgumentException exception) {
            return value;
        }
    }

    private static String truncate(String value, int maximumLength) {
        if (value == null) return "";
        return value.length() <= maximumLength ? value : value.substring(0, maximumLength);
    }
}
