package com.yueguanji.backend.reservations;

import com.yueguanji.backend.common.ApiException;
import com.yueguanji.backend.systemconfig.ReservationAvailabilityBoundary;
import com.yueguanji.backend.systemconfig.ReservationDateMode;
import com.yueguanji.backend.systemconfig.ReservationTimeRange;
import com.yueguanji.backend.systemconfig.ReservationServiceSettings;
import com.yueguanji.backend.systemconfig.SystemConfigurationResponse;
import com.yueguanji.backend.systemconfig.SystemConfigurationService;
import com.yueguanji.backend.users.MiniProgramUserInfo;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ReservationService {
    private record ServiceDefinition(String id, String name, String description, int durationMinutes) {}
    private static final List<ServiceDefinition> SERVICES = List.of(
            new ServiceDefinition("haircut", "理发预约", "园区理发室 · 约 30 分钟", 30),
            new ServiceDefinition("wash", "洗车预约", "员工停车场 · 约 45 分钟", 45));
    private final ReservationRepository repository;
    private final SystemConfigurationService configurationService;

    public ReservationService(ReservationRepository repository, SystemConfigurationService configurationService) {
        this.repository = repository;
        this.configurationService = configurationService;
    }

    @Transactional(readOnly = true)
    public ReservationPageResponse list(String keyword, ReservationStatus status, String serviceName, LocalDate date, int requestedPage, int requestedPageSize) {
        int page = Math.max(1, requestedPage);
        int pageSize = Math.min(100, Math.max(1, requestedPageSize));
        String normalizedKeyword = normalizeOptional(keyword);
        String normalizedService = normalizeOptional(serviceName);
        Page<Reservation> result = repository.search(
                normalizedKeyword,
                status,
                normalizedService,
                date,
                PageRequest.of(page - 1, pageSize, Sort.by(Sort.Direction.ASC, "date").and(Sort.by(Sort.Direction.ASC, "time")).and(Sort.by(Sort.Direction.DESC, "createdAt"))));

        return new ReservationPageResponse(
                result.getContent().stream().map(ReservationResponse::from).toList(),
                new ReservationPageResponse.Meta(
                        page,
                        pageSize,
                        result.getTotalElements(),
                        result.getTotalPages(),
                        repository.countByDate(LocalDate.now()),
                        repository.countByStatus(ReservationStatus.PENDING),
                        repository.countByStatus(ReservationStatus.COMPLETED),
                        repository.countByStatus(ReservationStatus.CANCELLED),
                        repository.countByServiceNameContainingIgnoreCase("理发"),
                        repository.countByServiceNameContainingIgnoreCase("洗车"),
                        repository.findServiceNames()));
    }

    @Transactional(readOnly = true)
    public ReservationPageResponse listMine(String userId, int requestedPage, int requestedPageSize) {
        int page = Math.max(1, requestedPage);
        int pageSize = Math.min(100, Math.max(1, requestedPageSize));
        Page<Reservation> result = repository.findByUserId(
                userId,
                PageRequest.of(page - 1, pageSize, Sort.by(Sort.Direction.ASC, "date").and(Sort.by(Sort.Direction.ASC, "time"))));
        return new ReservationPageResponse(
                result.getContent().stream().map(ReservationResponse::from).toList(),
                new ReservationPageResponse.Meta(page, pageSize, result.getTotalElements(), result.getTotalPages(), 0, 0, 0, 0, 0, 0, List.of()));
    }

    @Transactional
    public ReservationOptionsResponse options(String service, List<LocalDate> requestedDates) {
        SystemConfigurationResponse configuration = configurationService.get();
        List<LocalDate> dates = requestedDates == null || requestedDates.isEmpty()
                ? List.of(LocalDate.now())
                : List.copyOf(new LinkedHashSet<>(requestedDates));
        ServiceDefinition selectedService = service == null || service.isBlank()
                ? SERVICES.get(0)
                : findService(service.trim());
        ReservationServiceSettings serviceSettings = settingsFor(configuration, selectedService.id());
        validateDates(dates, serviceSettings);
        Map<LocalDate, List<Reservation>> reservationsByDate = new HashMap<>();
        for (LocalDate date : dates) {
            reservationsByDate.put(date, repository.findByServiceNameAndDateAndStatusNot(selectedService.name(), date, ReservationStatus.CANCELLED));
        }
        List<ReservationTimeRange> serviceTimeRanges = configuration.reservationTimeRangesByService()
                .getOrDefault(selectedService.id(), configuration.reservationTimeRanges());
        List<ReservationOptionsResponse.SlotOption> slots = serviceTimeRanges.stream().map(range -> {
            String time = formatTimeRange(range);
            long highestReserved = dates.stream()
                    .mapToLong(date -> occupiedCount(reservationsByDate.get(date), time))
                    .max().orElse(0);
            boolean timePassed = dates.stream().anyMatch(date -> isTimeRangePast(date, range, serviceSettings));
            boolean restDay = dates.stream().anyMatch(date -> isRestDay(date, serviceSettings));
            int remaining = configuration.reservationOpen() && !timePassed && !restDay
                    ? Math.max(0, range.capacity() - (int) highestReserved)
                    : 0;
            return new ReservationOptionsResponse.SlotOption(time, range.capacity(), remaining, remaining > 0);
        }).toList();
        return new ReservationOptionsResponse(
                SERVICES.stream().map(item -> new ReservationOptionsResponse.ServiceOption(item.id(), item.name(), item.description())).toList(),
                slots,
                configuration.reservationOpen(),
                serviceSettings.dayCount(),
                serviceSettings.dateMode());
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public List<ReservationResponse> create(MiniProgramUserInfo user, ReservationCreateRequest request) {
        SystemConfigurationResponse configuration = configurationService.lockForReservation();
        List<LocalDate> dates = List.copyOf(new LinkedHashSet<>(request.dates()));
        String serviceName = request.service().trim();
        String time = request.time().trim();
        String clientRequestId = normalizeOptional(request.clientRequestId());
        if (clientRequestId != null) {
            List<Reservation> existing = repository.findByUserIdAndClientRequestIdOrderByDateAsc(user.id(), clientRequestId);
            if (!existing.isEmpty()) {
                List<LocalDate> existingDates = existing.stream().map(Reservation::getDate).toList();
                List<LocalDate> requestedSorted = dates.stream().sorted().toList();
                boolean sameRequest = existingDates.equals(requestedSorted)
                        && existing.stream().allMatch(item -> item.getServiceName().equals(serviceName) && item.getTime().equals(time));
                if (!sameRequest) {
                    throw ApiException.conflict("RESERVATION_REQUEST_KEY_REUSED", "预约请求编号已用于其他内容，请重新提交。");
                }
                return existing.stream().map(ReservationResponse::from).toList();
            }
        }
        if (!configuration.reservationOpen()) {
            throw ApiException.conflict("RESERVATION_CLOSED", "预约服务暂未开放，请稍后再试。");
        }
        ServiceDefinition selectedService = findService(serviceName);
        ReservationServiceSettings serviceSettings = settingsFor(configuration, selectedService.id());
        validateDates(dates, serviceSettings);
        if (dates.stream().anyMatch(date -> isRestDay(date, serviceSettings))) {
            throw ApiException.conflict("RESERVATION_REST_DAY", "所选日期为该服务的休息日，请选择其他日期。");
        }
        if (serviceSettings.dateMode() == ReservationDateMode.SINGLE_DATE && dates.size() > 1) {
            throw ApiException.badRequest("RESERVATION_SINGLE_DATE_ONLY", "当前设置为单日期预约，请一次只选择一个日期。");
        }
        List<ReservationTimeRange> serviceTimeRanges = configuration.reservationTimeRangesByService()
                .getOrDefault(selectedService.id(), configuration.reservationTimeRanges());
        ReservationTimeRange selectedRange = serviceTimeRanges.stream()
                .filter(range -> formatTimeRange(range).equals(time))
                .findFirst()
                .orElse(null);
        if (selectedRange == null) {
            throw ApiException.badRequest("INVALID_RESERVATION_TIME", "所选预约时间已失效，请刷新后重试。");
        }
        if (dates.stream().anyMatch(date -> isTimeRangePast(date, selectedRange, serviceSettings))) {
            throw ApiException.conflict("RESERVATION_TIME_IN_PAST", "所选时段已过预约截止时间，请选择其他时段。");
        }
        if (dates.stream().anyMatch(date -> overlapsExisting(
                repository.findByUserIdAndServiceNameAndDateAndStatusNot(user.id(), serviceName, date, ReservationStatus.CANCELLED), time))) {
            throw ApiException.conflict("RESERVATION_ALREADY_EXISTS", "你已预约相同服务和时间，请勿重复提交。");
        }
        for (LocalDate date : dates) {
            long reserved = occupiedCount(repository.findByServiceNameAndDateAndStatusNot(serviceName, date, ReservationStatus.CANCELLED), time);
            if (reserved >= selectedRange.capacity()) {
                throw ApiException.conflict("RESERVATION_SLOT_FULL", date + " " + time + " 已约满，请刷新后选择其他时段。");
            }
        }
        List<Reservation> created = dates.stream()
                .map(date -> new Reservation(generateId(date), user.id(), user.name(), user.department() == null ? "" : user.department(), serviceName, date, time, clientRequestId))
                .toList();
        return repository.saveAll(created).stream().map(ReservationResponse::from).toList();
    }

    @Transactional
    @Scheduled(fixedDelayString = "${app.reservations.auto-complete-check-ms:60000}")
    public void autoCompleteExpired() {
        SystemConfigurationResponse configuration = configurationService.get();
        LocalDateTime now = LocalDateTime.now();
        List<Reservation> candidates = repository.findByStatusAndDateLessThanEqual(ReservationStatus.PENDING, now.toLocalDate());
        for (Reservation reservation : candidates) {
            ServiceDefinition service = SERVICES.stream()
                    .filter(item -> item.name().equals(reservation.getServiceName()))
                    .findFirst()
                    .orElse(null);
            if (service == null || !settingsFor(configuration, service.id()).autoComplete()) continue;
            LocalTime endTime = reservationEndTime(reservation);
            if (endTime != null && !LocalDateTime.of(reservation.getDate(), endTime).isAfter(now)) {
                reservation.updateStatus(ReservationStatus.COMPLETED);
            }
        }
    }

    @Transactional
    public ReservationResponse updateStatus(String id, ReservationStatus status) {
        if (status == ReservationStatus.PENDING) {
            throw ApiException.badRequest("INVALID_RESERVATION_TRANSITION", "预约状态只能更新为已完成或已取消。");
        }
        Reservation reservation = findReservation(id);
        if (reservation.getStatus() != ReservationStatus.PENDING) {
            throw ApiException.conflict("RESERVATION_ALREADY_CLOSED", "该预约已完成或已取消，不能重复更新。");
        }
        reservation.updateStatus(status);
        return ReservationResponse.from(reservation);
    }

    private Reservation findReservation(String id) {
        return repository.findById(id)
                .orElseThrow(() -> ApiException.notFound("RESERVATION_NOT_FOUND", "未找到该预约记录。"));
    }

    private String generateId(LocalDate date) {
        String prefix = "R" + date.format(DateTimeFormatter.BASIC_ISO_DATE) + "-";
        String id;
        do {
            id = prefix + UUID.randomUUID().toString().replace("-", "").substring(0, 6).toUpperCase(java.util.Locale.ROOT);
        } while (repository.existsById(id));
        return id;
    }

    private void validateDates(List<LocalDate> dates, ReservationServiceSettings settings) {
        LocalDate today = LocalDate.now();
        if (dates.stream().anyMatch(date -> date.isBefore(today))) {
            throw ApiException.badRequest("RESERVATION_DATE_IN_PAST", "不能预约已经过去的日期。");
        }
        LocalDate lastDate = today.plusDays(settings.dayCount() - 1L);
        if (dates.stream().anyMatch(date -> date.isAfter(lastDate))) {
            throw ApiException.badRequest("RESERVATION_DATE_TOO_FAR", "所选日期超出可预约范围，请刷新日期后重试。");
        }
    }

    private ServiceDefinition findService(String serviceName) {
        return SERVICES.stream().filter(item -> item.name().equals(serviceName)).findFirst()
                .orElseThrow(() -> ApiException.badRequest("INVALID_RESERVATION_SERVICE", "所选服务不存在或已停止提供。"));
    }

    private LocalTime reservationEndTime(Reservation reservation) {
        try {
            String value = reservation.getTime();
            int separator = value.indexOf('–');
            if (separator >= 0) return LocalTime.parse(value.substring(separator + 1).trim());
            LocalTime start = LocalTime.parse(value.trim());
            int duration = SERVICES.stream().filter(item -> item.name().equals(reservation.getServiceName()))
                    .map(ServiceDefinition::durationMinutes).findFirst().orElse(60);
            return start.plusMinutes(duration);
        } catch (RuntimeException ignored) {
            return null;
        }
    }

    private LocalTime slotStartTime(String time) {
        int separator = time.indexOf('–');
        return LocalTime.parse(separator >= 0 ? time.substring(0, separator).trim() : time.trim());
    }

    private boolean isTimeRangePast(LocalDate date, ReservationTimeRange range, ReservationServiceSettings settings) {
        if (!date.equals(LocalDate.now())) return false;
        long rangeMinutes = java.time.Duration.between(range.startTime(), range.endTime()).toMinutes();
        long offsetMinutes = Math.min(settings.availabilityMinutes(), rangeMinutes);
        LocalTime cutoff = settings.availabilityBoundary() == ReservationAvailabilityBoundary.START_AFTER
                ? range.startTime().plusMinutes(offsetMinutes)
                : range.endTime().minusMinutes(offsetMinutes);
        return !LocalTime.now().isBefore(cutoff);
    }

    private ReservationServiceSettings settingsFor(SystemConfigurationResponse configuration, String serviceId) {
        return configuration.reservationSettingsByService().getOrDefault(serviceId,
                new ReservationServiceSettings(configuration.reservationDateMode(), configuration.reservationDayCount(),
                        configuration.reservationAvailabilityBoundary(), configuration.reservationAvailabilityMinutes(),
                        configuration.reservationAutoComplete(), com.yueguanji.backend.systemconfig.ReservationRestDayMode.WEEKLY,
                        List.of(), List.of()));
    }

    private boolean isRestDay(LocalDate date, ReservationServiceSettings settings) {
        return settings.restDayMode() == com.yueguanji.backend.systemconfig.ReservationRestDayMode.WEEKLY
                ? settings.weeklyRestDays().contains(date.getDayOfWeek().getValue())
                : settings.monthlyRestDays().contains(date.getDayOfMonth());
    }

    private long occupiedCount(List<Reservation> reservations, String requestedTime) {
        return reservations.stream().filter(reservation -> timesOverlap(reservation.getTime(), requestedTime)).count();
    }

    private boolean overlapsExisting(List<Reservation> reservations, String requestedTime) {
        return reservations.stream().anyMatch(reservation -> timesOverlap(reservation.getTime(), requestedTime));
    }

    private boolean timesOverlap(String existingTime, String requestedTime) {
        try {
            LocalTime requestedStart = slotStartTime(requestedTime);
            LocalTime requestedEnd = slotEndTime(requestedTime);
            int existingSeparator = existingTime.indexOf('–');
            if (existingSeparator < 0) {
                LocalTime existingPoint = LocalTime.parse(existingTime.trim());
                return !existingPoint.isBefore(requestedStart) && existingPoint.isBefore(requestedEnd);
            }
            LocalTime existingStart = LocalTime.parse(existingTime.substring(0, existingSeparator).trim());
            LocalTime existingEnd = LocalTime.parse(existingTime.substring(existingSeparator + 1).trim());
            return existingStart.isBefore(requestedEnd) && existingEnd.isAfter(requestedStart);
        } catch (RuntimeException ignored) {
            return false;
        }
    }

    private LocalTime slotEndTime(String time) {
        int separator = time.indexOf('–');
        if (separator < 0) return LocalTime.parse(time.trim());
        return LocalTime.parse(time.substring(separator + 1).trim());
    }

    private String formatTimeRange(ReservationTimeRange range) {
        return range.startTime().format(java.time.format.DateTimeFormatter.ofPattern("HH:mm"))
                + "–"
                + range.endTime().format(java.time.format.DateTimeFormatter.ofPattern("HH:mm"));
    }

    private String normalizeOptional(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
