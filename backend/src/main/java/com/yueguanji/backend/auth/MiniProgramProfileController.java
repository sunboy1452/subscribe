package com.yueguanji.backend.auth;

import com.yueguanji.backend.common.ApiEnvelope;
import com.yueguanji.backend.users.MiniProgramUserInfo;
import jakarta.validation.Valid;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.core.io.Resource;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@RestController
@RequestMapping("/api/mini")
public class MiniProgramProfileController {
    private final MiniProgramAuthService authService;
    private final MiniProgramAvatarStorageService avatarStorageService;

    public MiniProgramProfileController(
            MiniProgramAuthService authService,
            MiniProgramAvatarStorageService avatarStorageService) {
        this.authService = authService;
        this.avatarStorageService = avatarStorageService;
    }

    @PutMapping("/users/me/profile")
    public ApiEnvelope<MiniProgramUserInfo> updateProfile(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @Valid @RequestBody MiniProgramProfileRequest request) {
        return ApiEnvelope.of(authService.updateCurrentNickname(authorization, request.nickname()));
    }

    @PostMapping(value = "/users/me/avatar", consumes = "multipart/form-data")
    public ApiEnvelope<MiniProgramUserInfo> uploadAvatar(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @RequestParam("file") MultipartFile file) {
        authService.currentUser(authorization);
        String fileName = avatarStorageService.store(file);
        String avatarUrl = ServletUriComponentsBuilder.fromCurrentContextPath()
                .path("/api/mini/avatars/")
                .path(fileName)
                .toUriString();
        return ApiEnvelope.of(authService.updateCurrentAvatar(authorization, avatarUrl));
    }

    @GetMapping("/avatars/{fileName}")
    public ResponseEntity<Resource> getAvatar(@PathVariable String fileName) {
        Resource avatar = avatarStorageService.load(fileName);
        return ResponseEntity.ok()
                .contentType(avatarStorageService.mediaType(fileName))
                .cacheControl(CacheControl.noCache())
                .body(avatar);
    }
}
