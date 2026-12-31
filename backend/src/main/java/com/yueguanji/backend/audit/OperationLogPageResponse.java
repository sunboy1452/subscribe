package com.yueguanji.backend.audit;

import java.util.List;

public record OperationLogPageResponse(List<OperationLogResponse> data, Meta meta) {
    public record Meta(int page, int pageSize, long total, int totalPages, long totalCalls, long success, long failed) {}
}
