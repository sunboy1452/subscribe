package com.yueguanji.backend.announcements;

import com.yueguanji.backend.common.ApiException;
import java.util.Set;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AnnouncementService {
    private static final Set<String> ALLOWED_TYPES = Set.of("食堂公告", "菜单通知", "意见征集");

    private final AnnouncementRepository repository;

    public AnnouncementService(AnnouncementRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public AnnouncementPageResponse list(String keyword, String type, AnnouncementStatus status, int requestedPage, int requestedPageSize) {
        int page = Math.max(1, requestedPage);
        int pageSize = Math.min(100, Math.max(1, requestedPageSize));
        String normalizedKeyword = keyword == null || keyword.isBlank() ? null : keyword.trim();
        String normalizedType = type == null || type.isBlank() ? null : type.trim();
        if (normalizedType != null) validateType(normalizedType);
        Page<Announcement> result = repository.search(
                normalizedKeyword,
                normalizedType,
                status,
                PageRequest.of(page - 1, pageSize, Sort.by(Sort.Direction.DESC, "createdAt").and(Sort.by(Sort.Direction.DESC, "id"))));
        return new AnnouncementPageResponse(
                result.getContent().stream().map(AnnouncementResponse::from).toList(),
                new AnnouncementPageResponse.Meta(
                        page,
                        pageSize,
                        result.getTotalElements(),
                        result.getTotalPages(),
                        repository.countByStatus(AnnouncementStatus.PUBLISHED),
                        repository.countByStatus(AnnouncementStatus.OFFLINE),
                        repository.countByStatus(AnnouncementStatus.DRAFT)));
    }

    @Transactional(readOnly = true)
    public AnnouncementResponse get(long id) {
        return AnnouncementResponse.from(findAnnouncement(id));
    }

    @Transactional
    public AnnouncementResponse create(AnnouncementWriteRequest request) {
        String type = normalizeType(request.type());
        Announcement announcement = new Announcement(request.title().trim(), type, request.content().trim(), request.status());
        return AnnouncementResponse.from(repository.save(announcement));
    }

    @Transactional
    public AnnouncementResponse update(long id, AnnouncementWriteRequest request) {
        Announcement announcement = findAnnouncement(id);
        String type = normalizeType(request.type());
        announcement.update(request.title().trim(), type, request.content().trim());
        announcement.updateStatus(request.status());
        return AnnouncementResponse.from(announcement);
    }

    @Transactional
    public AnnouncementResponse updateStatus(long id, AnnouncementStatus status) {
        Announcement announcement = findAnnouncement(id);
        announcement.updateStatus(status);
        return AnnouncementResponse.from(announcement);
    }

    @Transactional
    public void delete(long id) {
        repository.delete(findAnnouncement(id));
    }

    private Announcement findAnnouncement(long id) {
        return repository.findById(id).orElseThrow(() -> ApiException.notFound("ANNOUNCEMENT_NOT_FOUND", "未找到该公告。"));
    }

    private String normalizeType(String value) {
        String type = value.trim();
        validateType(type);
        return type;
    }

    private void validateType(String type) {
        if (!ALLOWED_TYPES.contains(type)) {
            throw ApiException.badRequest("INVALID_ANNOUNCEMENT_TYPE", "请选择有效的公告类型。");
        }
    }
}
