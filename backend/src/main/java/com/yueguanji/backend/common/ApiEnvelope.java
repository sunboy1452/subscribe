package com.yueguanji.backend.common;

public record ApiEnvelope<T>(T data) {
    public static <T> ApiEnvelope<T> of(T data) {
        return new ApiEnvelope<>(data);
    }
}
