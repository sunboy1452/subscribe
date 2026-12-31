package com.yueguanji.backend.users;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import com.yueguanji.backend.common.ApiException;

public enum UserStatus {
    ENABLED("enabled"),
    DISABLED("disabled");

    private final String value;

    UserStatus(String value) {
        this.value = value;
    }

    @JsonValue
    public String value() {
        return value;
    }

    @JsonCreator
    public static UserStatus fromValue(String value) {
        for (UserStatus status : values()) {
            if (status.value.equalsIgnoreCase(value)) return status;
        }
        throw ApiException.badRequest("INVALID_STATUS", "账号状态只能是 enabled 或 disabled。");
    }
}
