package com.yueguanji.backend.auth;

import com.yueguanji.backend.users.EmployeeUser;

public record AdminIdentity(String id, String username, String displayName, String role) {
    public static AdminIdentity from(EmployeeUser user) {
        return new AdminIdentity(user.getId(), user.getUsername(), user.getName(), user.getUserType().name());
    }
}
