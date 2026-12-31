package com.yueguanji.backend.reservations;

import com.yueguanji.backend.auth.MiniProgramAuthService;
import com.yueguanji.backend.common.ApiEnvelope;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.List;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/mini/reservations")
public class MiniProgramReservationController {
    private final MiniProgramAuthService authService;
    private final ReservationService reservationService;

    public MiniProgramReservationController(MiniProgramAuthService authService, ReservationService reservationService) {
        this.authService = authService;
        this.reservationService = reservationService;
    }

    @GetMapping
    public ApiEnvelope<ReservationPageResponse> listMine(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization) {
        String userId = authService.currentUser(authorization).id();
        return ApiEnvelope.of(reservationService.listMine(userId, 1, 100));
    }

    @GetMapping("/options")
    public ApiEnvelope<ReservationOptionsResponse> options(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @RequestParam(required = false) String service,
            @RequestParam(required = false) List<LocalDate> dates) {
        authService.currentUser(authorization);
        return ApiEnvelope.of(reservationService.options(service, dates));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiEnvelope<List<ReservationResponse>> create(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @Valid @RequestBody ReservationCreateRequest request) {
        return ApiEnvelope.of(reservationService.create(authService.currentUser(authorization), request));
    }

}
