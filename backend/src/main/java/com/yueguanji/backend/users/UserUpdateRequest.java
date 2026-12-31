package com.yueguanji.backend.users;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record UserUpdateRequest(
        @NotBlank(message = "请输入用户姓名。") @Size(max = 80, message = "用户姓名不能超过 80 个字符。") String name,
        @Size(max = 80, message = "真实姓名不能超过 80 个字符。") String realName,
        @Size(max = 1000, message = "头像地址不能超过 1000 个字符。") String avatar,
        @Pattern(regexp = "^(男|女|保密)?$", message = "性别请选择男、女或保密。") String gender,
        @Email(message = "请输入有效的邮箱地址。") @Size(max = 120, message = "邮箱不能超过 120 个字符。") String email,
        @Size(max = 100, message = "微信号不能超过 100 个字符。") String wechatId,
        @Size(max = 32, message = "联系电话不能超过 32 个字符。") String phone,
        @NotNull(message = "请选择用户类型。") UserType userType,
        @Size(max = 100, message = "登录账号不能超过 100 个字符。") String username,
        @Size(max = 100, message = "登录密码不能超过 100 个字符。") String password) {}
