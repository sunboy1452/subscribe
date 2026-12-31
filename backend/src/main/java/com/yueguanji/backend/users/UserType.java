package com.yueguanji.backend.users;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import com.yueguanji.backend.common.ApiException;

public enum UserType {
    ORDINARY_USER("普通用户"),
    SYSTEM_USER("系统用户"),
    ORDERING_MERCHANT("订餐商户"),
    RESERVATION_MERCHANT("预约商户");

    private final String label;

    UserType(String label) {
        this.label = label;
    }

    @JsonValue
    public String label() {
        return label;
    }

    @JsonCreator
    public static UserType fromLabel(String label) {
        for (UserType type : values()) {
            if (type.label.equals(label)) return type;
        }
        throw ApiException.badRequest("INVALID_USER_TYPE", "请选择有效的用户类型。");
    }
}
