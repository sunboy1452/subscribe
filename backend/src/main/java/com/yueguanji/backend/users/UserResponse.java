package com.yueguanji.backend.users;

import java.time.LocalDate;

public record UserResponse(String id, String name, String realName, String avatar, String gender, String email, String openId, String phone, LocalDate added, UserStatus status, UserType userType, String username, boolean protectedAccount) {
    public static UserResponse from(EmployeeUser user) {
        return new UserResponse(user.getId(), user.getName(), user.getRealName(), user.getAvatar(), user.getGender(), user.getEmail(), user.getMiniProgramOpenId(), user.getPhone(), user.getAdded(), user.getStatus(), user.getUserType(), user.getUsername(), user.isProtectedAccount());
    }
}
