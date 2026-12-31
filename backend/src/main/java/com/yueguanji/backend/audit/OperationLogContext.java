package com.yueguanji.backend.audit;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

public final class OperationLogContext {
    public static final String ACTOR_ID = OperationLogContext.class.getName() + ".actorId";
    public static final String ACTOR_NAME = OperationLogContext.class.getName() + ".actorName";
    public static final String USER_TYPE = OperationLogContext.class.getName() + ".userType";

    private OperationLogContext() {}

    public static void markActor(String actorId, String actorName, String userType) {
        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attributes) {
            HttpServletRequest request = attributes.getRequest();
            request.setAttribute(ACTOR_ID, actorId);
            request.setAttribute(ACTOR_NAME, actorName);
            request.setAttribute(USER_TYPE, userType);
        }
    }
}
