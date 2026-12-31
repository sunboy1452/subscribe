package com.yueguanji.backend.users;

import java.time.LocalDate;

public record MiniProgramUserInfo(
        String id,
        String name,
        String realName,
        String avatar,
        String gender,
        String email,
        String phone,
        String department,
        LocalDate added,
        UserStatus status,
        UserType userType) {
    public static MiniProgramUserInfo from(EmployeeUser user) {
        return new MiniProgramUserInfo(
                user.getId(), user.getName(), user.getRealName(), user.getAvatar(), user.getGender(),
                user.getEmail(), user.getPhone(), user.getDepartment(), user.getAdded(), user.getStatus(), user.getUserType());
    }
}
