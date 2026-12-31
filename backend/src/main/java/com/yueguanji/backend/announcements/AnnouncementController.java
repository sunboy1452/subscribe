package com.yueguanji.backend.announcements;

import com.yueguanji.backend.auth.AuthService;
import com.yueguanji.backend.common.ApiEnvelope;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/announcements")
public class AnnouncementController {
    private final AuthService authService;
    private final AnnouncementService announcementService;

    public AnnouncementController(AuthService authService, AnnouncementService announcementService) {
        this.authService = authService;
        this.announcementService = announcementService;
    }

    @GetMapping
    public ApiEnvelope<AnnouncementPageResponse> list(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String type,
            @RequestParam(required = false) AnnouncementStatus status,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int pageSize) {
        authService.authenticate(authorization);
        return ApiEnvelope.of(announcementService.list(keyword, type, status, page, pageSize));
    }

    @GetMapping("/{id}")
    public ApiEnvelope<AnnouncementResponse> get(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @PathVariable long id) {
        authService.authenticate(authorization);
        return ApiEnvelope.of(announcementService.get(id));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiEnvelope<AnnouncementResponse> create(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @Valid @RequestBody AnnouncementWriteRequest request) {
        authService.authenticate(authorization);
        return ApiEnvelope.of(announcementService.create(request));
    }

    @PutMapping("/{id}")
    public ApiEnvelope<AnnouncementResponse> update(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @PathVariable long id,
            @Valid @RequestBody AnnouncementWriteRequest request) {
        authService.authenticate(authorization);
        return ApiEnvelope.of(announcementService.update(id, request));
    }

    @PatchMapping("/{id}/status")
    public ApiEnvelope<AnnouncementResponse> updateStatus(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @PathVariable long id,
            @Valid @RequestBody AnnouncementStatusRequest request) {
        authService.authenticate(authorization);
        return ApiEnvelope.of(announcementService.updateStatus(id, request.status()));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @PathVariable long id) {
        authService.authenticate(authorization);
        announcementService.delete(id);
    }
}
