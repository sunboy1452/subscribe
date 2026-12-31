package com.yueguanji.backend.systemconfig;

import com.yueguanji.backend.common.ApiException;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import java.util.stream.IntStream;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SystemConfigurationService {
    private final SystemConfigurationRepository repository;

    public SystemConfigurationService(SystemConfigurationRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public SystemConfigurationResponse get() {
        return repository.findById(SystemConfiguration.SINGLETON_ID)
                .map(configuration -> {
                    if (configuration.needsDefaultMealPeriods()) {
                        configuration.initializeDefaultMealPeriods();
                        repository.save(configuration);
                    }
                    return SystemConfigurationResponse.from(configuration);
                })
                .orElseGet(SystemConfigurationService::defaultConfiguration);
    }

    @Transactional
    public SystemConfigurationResponse update(SystemConfigurationRequest request) {
        List<Integer> weeklySaleDays = normalizeDays(request.weeklySaleDays(), 7, "请选择至少一个每周售卖日。", "每周售卖日只能选择周一至周日。");
        List<Integer> monthlySaleDays = normalizeDays(request.monthlySaleDays(), 31, "请选择至少一个每月售卖日。", "每月售卖日只能选择 1 日至 31 日。");
        SystemConfiguration configuration = repository.findById(SystemConfiguration.SINGLETON_ID)
                .orElseGet(() -> new SystemConfiguration(MenuSaleMode.WEEKLY, allDays(7), allDays(31), ReservationDateMode.SINGLE_DATE, SystemConfiguration.defaultReservationTimeRanges(), SystemConfiguration.defaultMealPeriods()));
        Map<String, List<ReservationTimeRange>> reservationTimeRangesByService = normalizeReservationTimeRangesByService(
                request.reservationTimeRangesByService(), request.reservationTimeRanges(), configuration.getReservationTimeRangesByService());
        Map<String, ReservationServiceSettings> reservationSettingsByService = normalizeReservationSettingsByService(
                request.reservationSettingsByService(), request.reservationDateMode(), request.reservationDayCount(),
                request.reservationAvailabilityBoundary(), request.reservationAvailabilityMinutes(), request.reservationAutoComplete(),
                configuration.getReservationSettingsByService());
        Map<MealPeriod, MealTimeRange> mealPeriods = request.mealPeriods() == null
                ? configuration.needsDefaultMealPeriods() ? SystemConfiguration.defaultMealPeriods() : configuration.getMealPeriods()
                : normalizeMealPeriods(request.mealPeriods());
        int perUserProductLimit = request.perUserProductLimit() == null ? configuration.getPerUserProductLimit() : request.perUserProductLimit();
        int perOrderProductLimit = request.perOrderProductLimit() == null ? configuration.getPerOrderProductLimit() : request.perOrderProductLimit();
        configuration.update(request.menuSaleMode(), weeklySaleDays, monthlySaleDays, reservationTimeRangesByService, reservationSettingsByService,
                request.reservationOpen() == null ? configuration.isReservationOpen() : request.reservationOpen(),
                mealPeriods, request.onlineOrderingEnabled(), request.orderCancellationMode(), request.orderCancellationWindowMinutes(), perUserProductLimit, perOrderProductLimit);
        return SystemConfigurationResponse.from(repository.save(configuration));
    }

    @Transactional
    public SystemConfigurationResponse lockForReservation() {
        SystemConfiguration configuration = repository.findByIdForUpdate(SystemConfiguration.SINGLETON_ID)
                .orElseThrow(() -> new IllegalStateException("系统配置尚未初始化。"));
        return SystemConfigurationResponse.from(configuration);
    }

    private static SystemConfigurationResponse defaultConfiguration() {
        Map<String, List<ReservationTimeRange>> reservationTimeRangesByService = SystemConfiguration.defaultReservationTimeRangesByService();
        ReservationServiceSettings defaults = ReservationServiceSettings.defaults();
        Map<String, ReservationServiceSettings> settingsByService = Map.of("haircut", defaults, "wash", defaults);
        return new SystemConfigurationResponse(MenuSaleMode.WEEKLY, allDays(7), allDays(31), defaults.dateMode(), reservationTimeRangesByService.get("haircut"), reservationTimeRangesByService, settingsByService, true, defaults.dayCount(), defaults.availabilityBoundary(), defaults.availabilityMinutes(), defaults.autoComplete(), SystemConfiguration.defaultMealPeriods(), true, OrderCancellationMode.ANYTIME, 15, 1, 1);
    }

    private static Map<String, ReservationServiceSettings> normalizeReservationSettingsByService(
            Map<String, ReservationServiceSettings> requestedByService,
            ReservationDateMode legacyDateMode,
            Integer legacyDayCount,
            ReservationAvailabilityBoundary legacyBoundary,
            Integer legacyMinutes,
            Boolean legacyAutoComplete,
            Map<String, ReservationServiceSettings> existingByService) {
        List<String> serviceIds = List.of("haircut", "wash");
        if (requestedByService != null && requestedByService.keySet().stream().anyMatch(serviceId -> !serviceIds.contains(serviceId))) {
            throw ApiException.badRequest("INVALID_RESERVATION_SERVICE", "预约设置包含未知服务类型。");
        }
        Map<String, ReservationServiceSettings> normalized = new java.util.LinkedHashMap<>();
        for (String serviceId : serviceIds) {
            ReservationServiceSettings existing = existingByService.getOrDefault(serviceId, ReservationServiceSettings.defaults());
            ReservationServiceSettings requested;
            if (requestedByService == null) {
                requested = new ReservationServiceSettings(
                            legacyDateMode == null ? existing.dateMode() : legacyDateMode,
                            legacyDayCount == null ? existing.dayCount() : legacyDayCount,
                            legacyBoundary == null ? existing.availabilityBoundary() : legacyBoundary,
                            legacyMinutes == null ? existing.availabilityMinutes() : legacyMinutes,
                            legacyAutoComplete == null ? existing.autoComplete() : legacyAutoComplete,
                            existing.restDayMode(), existing.weeklyRestDays(), existing.monthlyRestDays());
            } else {
                requested = requestedByService.get(serviceId);
                if (requested == null) requested = existing;
            }
            if (requested.dateMode() == null || requested.availabilityBoundary() == null
                    || requested.restDayMode() == null
                    || requested.dayCount() < 1 || requested.dayCount() > 31
                    || requested.availabilityMinutes() < 0 || requested.availabilityMinutes() > 999) {
                throw ApiException.badRequest("INVALID_RESERVATION_SETTINGS", "请检查每项预约服务的日期方式、可预约天数和截止分钟数。");
            }
            normalized.put(serviceId, new ReservationServiceSettings(
                    requested.dateMode(), requested.dayCount(), requested.availabilityBoundary(), requested.availabilityMinutes(),
                    requested.autoComplete(), requested.restDayMode(),
                    normalizeRestDays(requested.weeklyRestDays(), 7),
                    normalizeRestDays(requested.monthlyRestDays(), 31)));
        }
        return Map.copyOf(normalized);
    }

    private static List<Integer> normalizeRestDays(List<Integer> values, int maximum) {
        if (values == null || values.isEmpty()) return List.of();
        TreeSet<Integer> normalized = new TreeSet<>();
        for (Integer value : values) {
            if (value == null || value < 1 || value > maximum) {
                throw ApiException.badRequest("INVALID_RESERVATION_REST_DAY", "每周休息日只能选择周一至周日，每月休息日只能选择 1 日至 31 日。");
            }
            normalized.add(value);
        }
        return List.copyOf(normalized);
    }

    private static Map<String, List<ReservationTimeRange>> normalizeReservationTimeRangesByService(
            Map<String, List<ReservationTimeRange>> requestedByService,
            List<ReservationTimeRange> legacyRequested,
            Map<String, List<ReservationTimeRange>> existingByService) {
        List<String> serviceIds = List.of("haircut", "wash");
        if (requestedByService != null && requestedByService.keySet().stream().anyMatch(serviceId -> !serviceIds.contains(serviceId))) {
            throw ApiException.badRequest("INVALID_RESERVATION_SERVICE", "预约时间区间配置包含未知服务类型。");
        }
        Map<String, List<ReservationTimeRange>> normalized = new java.util.LinkedHashMap<>();
        for (String serviceId : serviceIds) {
            List<ReservationTimeRange> requested = requestedByService != null
                    ? requestedByService.get(serviceId)
                    : legacyRequested;
            List<ReservationTimeRange> existing = existingByService.getOrDefault(serviceId, SystemConfiguration.defaultReservationTimeRanges());
            normalized.put(serviceId, normalizeReservationTimeRanges(requested, existing));
        }
        return Map.copyOf(normalized);
    }

    private static List<ReservationTimeRange> normalizeReservationTimeRanges(List<ReservationTimeRange> requested, List<ReservationTimeRange> existing) {
        List<ReservationTimeRange> ranges = requested == null ? existing : requested;
        if (ranges == null || ranges.isEmpty()) {
            throw ApiException.badRequest("RESERVATION_TIME_RANGES_REQUIRED", "请至少配置一个预约时间区间。");
        }
        if (ranges.size() > 100) {
            throw ApiException.badRequest("TOO_MANY_RESERVATION_TIME_RANGES", "每项预约服务最多配置 100 个时间区间。");
        }
        List<ReservationTimeRange> normalized = ranges.stream()
                .map(range -> {
                    if (range == null || range.startTime() == null || range.endTime() == null) {
                        throw ApiException.badRequest("INVALID_RESERVATION_TIME_RANGE", "预约时间区间必须同时设置开始和结束时间。");
                    }
                    if (!range.startTime().isBefore(range.endTime())) {
                        throw ApiException.badRequest("INVALID_RESERVATION_TIME_RANGE", "预约时间区间的开始时间必须早于结束时间。");
                    }
                    int capacity = range.capacity() == null ? 12 : range.capacity();
                    if (capacity < 1 || capacity > 999) {
                        throw ApiException.badRequest("INVALID_RESERVATION_TIME_CAPACITY", "每个预约时间区间的可预约数量必须在 1 至 999 之间。");
                    }
                    return new ReservationTimeRange(range.startTime(), range.endTime(), capacity);
                })
                .sorted(java.util.Comparator.comparing(ReservationTimeRange::startTime))
                .toList();
        for (int index = 1; index < normalized.size(); index++) {
            if (normalized.get(index).startTime().isBefore(normalized.get(index - 1).endTime())) {
                throw ApiException.badRequest("OVERLAPPING_RESERVATION_TIME_RANGES", "预约时间区间不能互相重叠。");
            }
        }
        return normalized;
    }

    private static List<Integer> normalizeDays(List<Integer> values, int maximum, String emptyMessage, String invalidMessage) {
        if (values == null) return allDays(maximum);
        if (values.isEmpty()) throw ApiException.badRequest("SALE_DAYS_REQUIRED", emptyMessage);
        TreeSet<Integer> normalized = new TreeSet<>();
        for (Integer value : values) {
            if (value == null || value < 1 || value > maximum) {
                throw ApiException.badRequest("INVALID_SALE_DAY", invalidMessage);
            }
            normalized.add(value);
        }
        return List.copyOf(normalized);
    }

    private static List<Integer> allDays(int maximum) {
        return IntStream.rangeClosed(1, maximum).boxed().toList();
    }

    private static Map<MealPeriod, MealTimeRange> normalizeMealPeriods(Map<MealPeriod, MealTimeRange> values) {
        Map<MealPeriod, MealTimeRange> normalized = new EnumMap<>(MealPeriod.class);
        for (MealPeriod period : MealPeriod.values()) {
            MealTimeRange range = values.get(period);
            if (range == null || (range.startTime() == null && range.endTime() == null)) {
                normalized.put(period, null);
                continue;
            }
            if (range.startTime() == null || range.endTime() == null) {
                throw ApiException.badRequest("INVALID_MEAL_TIME_RANGE", "已启用的餐次必须同时设置开始和结束时间。");
            }
            if (range.startTime().equals(range.endTime())) {
                throw ApiException.badRequest("INVALID_MEAL_TIME_RANGE", "餐次开始和结束时间不能相同。");
            }
            normalized.put(period, range);
        }
        return normalized;
    }
}
