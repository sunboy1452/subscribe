package com.yueguanji.backend.users;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "employee_users")
public class EmployeeUser {
    @Id
    @Column(length = 36)
    private String id;

    @Column(nullable = false, length = 80)
    private String name;

    @Column(name = "real_name", length = 80)
    private String realName;

    @Column(length = 1000)
    private String avatar;

    @Column(length = 16)
    private String gender;

    @Column(length = 120)
    private String email;

    @Column(name = "wechat_id", length = 100)
    private String wechatId;

    @Column(name = "mini_program_open_id", unique = true, length = 128)
    private String miniProgramOpenId;

    // Legacy storage is retained so existing department values are not deleted.
    @Column(nullable = false, length = 100)
    private String department;

    @Column(nullable = false, length = 32)
    private String phone;

    @Column(unique = true, length = 100)
    private String username;

    @Column(name = "password_hash", length = 100)
    private String passwordHash;

    @Column(name = "protected_account", nullable = false, columnDefinition = "boolean not null default false")
    private boolean protectedAccount;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private UserStatus status;

    @Enumerated(EnumType.STRING)
    @Column(name = "user_type", nullable = false, length = 32, columnDefinition = "varchar(32) not null default 'ORDINARY_USER'")
    private UserType userType;

    @Column(nullable = false)
    private LocalDate added;

    @Column(nullable = false)
    private Instant updatedAt;

    protected EmployeeUser() {}

    public EmployeeUser(
            String id,
            String name,
            String department,
            String phone,
            UserStatus status,
            UserType userType,
            LocalDate added,
            String username,
            String passwordHash) {
        this.id = id;
        this.name = name;
        this.department = department;
        this.phone = phone;
        this.status = status;
        this.userType = userType;
        this.added = added;
        this.updatedAt = Instant.now();
        this.username = username;
        this.passwordHash = passwordHash;
    }

    public void update(String name, String phone, UserType userType) {
        this.name = name;
        this.phone = phone;
        this.userType = userType;
        this.updatedAt = Instant.now();
    }

    public void updateProfile(String realName, String avatar, String gender, String email, String wechatId) {
        this.realName = realName;
        this.avatar = avatar;
        this.gender = gender;
        this.email = email;
        this.wechatId = wechatId;
        this.updatedAt = Instant.now();
    }

    public void setUserType(UserType userType) {
        this.userType = userType;
        this.updatedAt = Instant.now();
    }

    public void setLoginCredentials(String username, String passwordHash) {
        this.username = username;
        this.passwordHash = passwordHash;
        this.updatedAt = Instant.now();
    }

    public void linkMiniProgram(String openId) {
        this.miniProgramOpenId = openId;
        this.updatedAt = Instant.now();
    }

    public void setPhone(String phone) {
        this.phone = phone;
        this.updatedAt = Instant.now();
    }

    public void setMiniProgramNickname(String nickname) {
        this.name = nickname;
        this.updatedAt = Instant.now();
    }

    public void setAvatar(String avatar) {
        this.avatar = avatar;
        this.updatedAt = Instant.now();
    }

    public void markProtectedAccount() {
        this.protectedAccount = true;
        this.updatedAt = Instant.now();
    }

    public void setStatus(UserStatus status) {
        this.status = status;
        this.updatedAt = Instant.now();
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public String getRealName() { return realName; }
    public String getAvatar() { return avatar; }
    public String getGender() { return gender; }
    public String getEmail() { return email; }
    public String getWechatId() { return wechatId; }
    public String getMiniProgramOpenId() { return miniProgramOpenId; }
    public String getDepartment() { return department; }
    public String getPhone() { return phone; }
    public String getUsername() { return username; }
    public String getPasswordHash() { return passwordHash; }
    public UserStatus getStatus() { return status; }
    public UserType getUserType() { return userType; }
    public boolean isProtectedAccount() { return protectedAccount; }
    public LocalDate getAdded() { return added; }
}
