package com.yueguanji.backend.menus;

import com.yueguanji.backend.auth.AuthService;
import com.yueguanji.backend.common.ApiEnvelope;
import com.yueguanji.backend.systemconfig.MealPeriod;
import com.yueguanji.backend.systemconfig.MenuSaleMode;
import jakarta.validation.Valid;
import java.time.LocalDate;
import org.springframework.http.HttpHeaders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/menus")
public class MenuScheduleController {
    private final AuthService authService;
    private final MenuScheduleService menuScheduleService;

    public MenuScheduleController(AuthService authService, MenuScheduleService menuScheduleService) {
        this.authService = authService;
        this.menuScheduleService = menuScheduleService;
    }

    @GetMapping
    public ApiEnvelope<MenuScheduleListResponse> list(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @RequestParam MenuSaleMode mode) {
        authService.authenticate(authorization);
        return ApiEnvelope.of(menuScheduleService.list(mode));
    }

    @PutMapping("/{mode}/{saleDayKey}")
    public ApiEnvelope<MenuScheduleDayResponse> saveDraft(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @PathVariable MenuSaleMode mode,
            @PathVariable String saleDayKey,
            @Valid @RequestBody MenuScheduleWriteRequest request) {
        authService.authenticate(authorization);
        return ApiEnvelope.of(menuScheduleService.saveDraft(mode, saleDayKey, MealPeriod.LUNCH, request));
    }

    @PutMapping("/{mode}/{saleDayKey}/{mealPeriod}")
    public ApiEnvelope<MenuScheduleDayResponse> saveMealDraft(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @PathVariable MenuSaleMode mode,
            @PathVariable String saleDayKey,
            @PathVariable MealPeriod mealPeriod,
            @Valid @RequestBody MenuScheduleWriteRequest request) {
        authService.authenticate(authorization);
        return ApiEnvelope.of(menuScheduleService.saveDraft(mode, saleDayKey, mealPeriod, request));
    }

    @PutMapping("/{mode}/{saleDayKey}/publish")
    public ApiEnvelope<MenuScheduleDayResponse> publish(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @PathVariable MenuSaleMode mode,
            @PathVariable String saleDayKey) {
        authService.authenticate(authorization);
        return ApiEnvelope.of(menuScheduleService.publish(mode, saleDayKey, MealPeriod.LUNCH));
    }

    @PutMapping("/{mode}/{saleDayKey}/{mealPeriod}/publish")
    public ApiEnvelope<MenuScheduleDayResponse> publishMeal(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @PathVariable MenuSaleMode mode,
            @PathVariable String saleDayKey,
            @PathVariable MealPeriod mealPeriod) {
        authService.authenticate(authorization);
        return ApiEnvelope.of(menuScheduleService.publish(mode, saleDayKey, mealPeriod));
    }

    @PostMapping("/{mode}/publish-all")
    public ApiEnvelope<MenuScheduleListResponse> publishAll(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @PathVariable MenuSaleMode mode) {
        authService.authenticate(authorization);
        return ApiEnvelope.of(menuScheduleService.publishAll(mode));
    }

    @GetMapping("/public")
    public ApiEnvelope<PublicMenuResponse> publicMenu(
            @RequestParam(required = false) LocalDate date,
            @RequestParam(required = false) MealPeriod mealPeriod) {
        return ApiEnvelope.of(menuScheduleService.publicMenu(date, mealPeriod));
    }
}
