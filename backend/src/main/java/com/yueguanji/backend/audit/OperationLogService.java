package com.yueguanji.backend.audit;

import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OperationLogService {
    private final OperationLogRepository repository;

    public OperationLogService(OperationLogRepository repository) {
        this.repository = repository;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void record(String method, String path, int statusCode, long durationMs, String actorId, String actorName, String userType, String requestInfo, String ipAddress, String userAgent) {
        repository.save(new OperationLog(method, path, statusCode, durationMs, actorId, actorName, userType, requestInfo, ipAddress, userAgent));
    }

    @Transactional(readOnly = true)
    public OperationLogPageResponse list(String keyword, String method, Boolean success, int requestedPage, int requestedPageSize) {
        int page = Math.max(1, requestedPage);
        int pageSize = Math.min(100, Math.max(1, requestedPageSize));
        String normalizedKeyword = keyword == null || keyword.isBlank() ? null : keyword.trim();
        String normalizedMethod = method == null || method.isBlank() ? null : method.trim().toUpperCase(java.util.Locale.ROOT);
        Page<OperationLog> result = repository.search(
                normalizedKeyword,
                normalizedMethod,
                success,
                PageRequest.of(page - 1, pageSize, Sort.by(Sort.Direction.DESC, "createdAt").and(Sort.by(Sort.Direction.DESC, "id"))));
        List<OperationLogResponse> rows = result.getContent().stream().map(OperationLogResponse::from).toList();
        OperationLogPageResponse.Meta meta = new OperationLogPageResponse.Meta(
                page,
                pageSize,
                result.getTotalElements(),
                result.getTotalPages(),
                repository.count(),
                repository.countByStatusCodeBetween(200, 399),
                repository.countByStatusCodeGreaterThanEqual(400));
        return new OperationLogPageResponse(rows, meta);
    }
}
