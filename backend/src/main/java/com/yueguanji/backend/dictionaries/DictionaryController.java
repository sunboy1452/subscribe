package com.yueguanji.backend.dictionaries;

import com.yueguanji.backend.auth.AuthService;
import com.yueguanji.backend.common.ApiEnvelope;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/dictionaries")
public class DictionaryController {
    private final AuthService authService;
    private final DictionaryService dictionaryService;

    public DictionaryController(AuthService authService, DictionaryService dictionaryService) {
        this.authService = authService;
        this.dictionaryService = dictionaryService;
    }

    @GetMapping
    public ApiEnvelope<List<DictionaryResponse>> list(@RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization) {
        authService.authenticate(authorization);
        return ApiEnvelope.of(dictionaryService.list());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiEnvelope<DictionaryResponse> create(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @Valid @RequestBody DictionaryCreateRequest request) {
        authService.authenticate(authorization);
        return ApiEnvelope.of(dictionaryService.create(request));
    }

    @PutMapping("/{id}")
    public ApiEnvelope<DictionaryResponse> update(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @PathVariable String id,
            @Valid @RequestBody DictionaryUpdateRequest request) {
        authService.authenticate(authorization);
        return ApiEnvelope.of(dictionaryService.update(id, request));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @PathVariable String id) {
        authService.authenticate(authorization);
        dictionaryService.delete(id);
    }

    @PostMapping("/{id}/items")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiEnvelope<DictionaryItemResponse> createItem(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @PathVariable String id,
            @Valid @RequestBody DictionaryItemWriteRequest request) {
        authService.authenticate(authorization);
        return ApiEnvelope.of(dictionaryService.createItem(id, request));
    }

    @PutMapping("/{id}/items/{itemId}")
    public ApiEnvelope<DictionaryItemResponse> updateItem(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @PathVariable String id,
            @PathVariable String itemId,
            @Valid @RequestBody DictionaryItemWriteRequest request) {
        authService.authenticate(authorization);
        return ApiEnvelope.of(dictionaryService.updateItem(id, itemId, request));
    }

    @DeleteMapping("/{id}/items/{itemId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteItem(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @PathVariable String id,
            @PathVariable String itemId) {
        authService.authenticate(authorization);
        dictionaryService.deleteItem(id, itemId);
    }
}
