package com.yueguanji.backend.systemconfig;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalTime;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;

@Entity
@Table(name = "system_configurations")
public class SystemConfiguration {
    public static final String SINGLETON_ID = "default";

    @Id
    @Column(length = 36)
    private String id;

    @Enumerated(EnumType.STRING)
    @Column(name = "menu_sale_mode", nullable = false, length = 24)
    private MenuSaleMode menuSaleMode;

    @Column(name = "weekly_sale_days", length = 20)
    private String weeklySaleDays;

    @Column(name = "monthly_sale_days", length = 100)
    private String monthlySaleDays;

    @Enumerated(EnumType.STRING)
    @Column(name = "reservation_date_mode", nullable = false, length = 24)
    private ReservationDateMode reservationDateMode;

    @Enumerated(EnumType.STRING)
    @Column(name = "reservation_time_mode", nullable = false, length = 24)
    private ReservationTimeMode reservationTimeMode;

    @Column(name = "reservation_time_ranges", length = 2000)
    private String reservationTimeRanges;

    @Column(name = "reservation_time_ranges_by_service", length = 4000)
    private String reservationTimeRangesByService;

    @Column(name = "reservation_rules_by_service", length = 1000)
    private String reservationRulesByService;

    @Column(name = "reservation_open")
    private Boolean reservationOpen;

    @Column(name = "reservation_advance_days")
    private Integer reservationDayCount;

    @Enumerated(EnumType.STRING)
    @Column(name = "reservation_availability_boundary", length = 24)
    private ReservationAvailabilityBoundary reservationAvailabilityBoundary;

    @Column(name = "reservation_availability_minutes")
    private Integer reservationAvailabilityMinutes;

    @Column(name = "reservation_auto_complete")
    private Boolean reservationAutoComplete;

    @Column(name = "breakfast_start_time")
    private LocalTime breakfastStartTime;

    @Column(name = "breakfast_end_time")
    private LocalTime breakfastEndTime;

    @Column(name = "lunch_start_time")
    private LocalTime lunchStartTime;

    @Column(name = "lunch_end_time")
    private LocalTime lunchEndTime;

    @Column(name = "dinner_start_time")
    private LocalTime dinnerStartTime;

    @Column(name = "dinner_end_time")
    private LocalTime dinnerEndTime;

    @Column(name = "late_night_start_time")
    private LocalTime lateNightStartTime;

    @Column(name = "late_night_end_time")
    private LocalTime lateNightEndTime;

    @Column(name = "meal_periods_configured")
    private Boolean mealPeriodsConfigured;

    @Column(name = "online_ordering_enabled")
    private Boolean onlineOrderingEnabled;

    @Enumerated(EnumType.STRING)
    @Column(name = "order_cancellation_mode", length = 24)
    private OrderCancellationMode orderCancellationMode;

    @Column(name = "order_cancellation_window_minutes")
    private Integer orderCancellationWindowMinutes;

    @Column(name = "per_user_product_limit")
    private Integer perUserProductLimit;

    @Column(name = "per_order_product_limit")
    private Integer perOrderProductLimit;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected SystemConfiguration() {}

    public SystemConfiguration(MenuSaleMode menuSaleMode, List<Integer> weeklySaleDays, List<Integer> monthlySaleDays, ReservationDateMode reservationDateMode, List<ReservationTimeRange> reservationTimeRanges, Map<MealPeriod, MealTimeRange> mealPeriods) {
        this.id = SINGLETON_ID;
        this.menuSaleMode = menuSaleMode;
        this.weeklySaleDays = serialize(weeklySaleDays);
        this.monthlySaleDays = serialize(monthlySaleDays);
        this.reservationDateMode = reservationDateMode;
        this.reservationTimeMode = ReservationTimeMode.TIME_RANGE;
        Map<String, List<ReservationTimeRange>> rangesByService = defaultReservationTimeRangesByService(reservationTimeRanges);
        this.reservationTimeRanges = serializeReservationTimeRangeList(rangesByService.get("haircut"));
        this.reservationTimeRangesByService = serializeReservationTimeRangesByService(rangesByService);
        this.reservationOpen = true;
        this.reservationDayCount = 7;
        this.reservationAvailabilityBoundary = ReservationAvailabilityBoundary.END_BEFORE;
        this.reservationAvailabilityMinutes = 0;
        this.reservationAutoComplete = false;
        setMealPeriods(mealPeriods);
        this.mealPeriodsConfigured = true;
        this.onlineOrderingEnabled = true;
        this.orderCancellationMode = OrderCancellationMode.ANYTIME;
        this.orderCancellationWindowMinutes = 15;
        this.perUserProductLimit = 1;
        this.perOrderProductLimit = 1;
        this.updatedAt = Instant.now();
    }

    public void update(MenuSaleMode menuSaleMode, List<Integer> weeklySaleDays, List<Integer> monthlySaleDays, Map<String, List<ReservationTimeRange>> reservationTimeRangesByService, Map<String, ReservationServiceSettings> reservationSettingsByService, boolean reservationOpen, Map<MealPeriod, MealTimeRange> mealPeriods, boolean onlineOrderingEnabled, OrderCancellationMode orderCancellationMode, int orderCancellationWindowMinutes, int perUserProductLimit, int perOrderProductLimit) {
        this.menuSaleMode = menuSaleMode;
        this.weeklySaleDays = serialize(weeklySaleDays);
        this.monthlySaleDays = serialize(monthlySaleDays);
        this.reservationTimeMode = ReservationTimeMode.TIME_RANGE;
        this.reservationTimeRanges = serializeReservationTimeRangeList(reservationTimeRangesByService.get("haircut"));
        this.reservationTimeRangesByService = serializeReservationTimeRangesByService(reservationTimeRangesByService);
        this.reservationRulesByService = serializeReservationSettingsByService(reservationSettingsByService);
        this.reservationOpen = reservationOpen;
        ReservationServiceSettings haircutSettings = reservationSettingsByService.get("haircut");
        this.reservationDateMode = haircutSettings.dateMode();
        this.reservationDayCount = haircutSettings.dayCount();
        this.reservationAvailabilityBoundary = haircutSettings.availabilityBoundary();
        this.reservationAvailabilityMinutes = haircutSettings.availabilityMinutes();
        this.reservationAutoComplete = haircutSettings.autoComplete();
        setMealPeriods(mealPeriods);
        this.mealPeriodsConfigured = true;
        this.onlineOrderingEnabled = onlineOrderingEnabled;
        this.orderCancellationMode = orderCancellationMode;
        this.orderCancellationWindowMinutes = orderCancellationWindowMinutes;
        this.perUserProductLimit = perUserProductLimit;
        this.perOrderProductLimit = perOrderProductLimit;
        this.updatedAt = Instant.now();
    }

    public boolean needsDefaultMealPeriods() {
        return !Boolean.TRUE.equals(mealPeriodsConfigured);
    }

    public void initializeDefaultMealPeriods() {
        setMealPeriods(defaultMealPeriods());
        this.mealPeriodsConfigured = true;
        this.updatedAt = Instant.now();
    }

    public MenuSaleMode getMenuSaleMode() { return menuSaleMode; }
    public List<Integer> getWeeklySaleDays() { return parse(weeklySaleDays, 7); }
    public List<Integer> getMonthlySaleDays() { return parse(monthlySaleDays, 31); }
    public ReservationDateMode getReservationDateMode() { return getReservationSettingsByService().get("haircut").dateMode(); }
    public ReservationTimeMode getReservationTimeMode() { return reservationTimeMode; }
    public List<ReservationTimeRange> getReservationTimeRanges() { return getReservationTimeRangesByService().get("haircut"); }
    public Map<String, List<ReservationTimeRange>> getReservationTimeRangesByService() {
        return reservationTimeRangesByService == null || reservationTimeRangesByService.isBlank()
                ? parseReservationTimeRangesByService(reservationTimeRanges)
                : parseReservationTimeRangesByService(reservationTimeRangesByService);
    }
    public Map<String, ReservationServiceSettings> getReservationSettingsByService() {
        Map<String, ReservationServiceSettings> legacy = legacyReservationSettingsByService();
        return reservationRulesByService == null || reservationRulesByService.isBlank()
                ? legacy
                : parseReservationSettingsByService(reservationRulesByService, legacy);
    }
    public boolean isReservationOpen() { return reservationOpen == null || reservationOpen; }
    public int getReservationDayCount() { return getReservationSettingsByService().get("haircut").dayCount(); }
    public ReservationAvailabilityBoundary getReservationAvailabilityBoundary() { return getReservationSettingsByService().get("haircut").availabilityBoundary(); }
    public int getReservationAvailabilityMinutes() { return getReservationSettingsByService().get("haircut").availabilityMinutes(); }
    public boolean isReservationAutoComplete() { return getReservationSettingsByService().get("haircut").autoComplete(); }
    public boolean isOnlineOrderingEnabled() { return onlineOrderingEnabled == null || onlineOrderingEnabled; }
    public OrderCancellationMode getOrderCancellationMode() { return orderCancellationMode == null ? OrderCancellationMode.ANYTIME : orderCancellationMode; }
    public int getOrderCancellationWindowMinutes() { return orderCancellationWindowMinutes == null ? 15 : orderCancellationWindowMinutes; }
    public int getPerUserProductLimit() { return perUserProductLimit == null || perUserProductLimit < 1 || perUserProductLimit > 100 ? 1 : perUserProductLimit; }
    public int getPerOrderProductLimit() { return perOrderProductLimit == null || perOrderProductLimit < 1 || perOrderProductLimit > 100 ? 1 : perOrderProductLimit; }
    public Map<MealPeriod, MealTimeRange> getMealPeriods() {
        Map<MealPeriod, MealTimeRange> result = new EnumMap<>(MealPeriod.class);
        result.put(MealPeriod.BREAKFAST, range(breakfastStartTime, breakfastEndTime));
        result.put(MealPeriod.LUNCH, range(lunchStartTime, lunchEndTime));
        result.put(MealPeriod.DINNER, range(dinnerStartTime, dinnerEndTime));
        result.put(MealPeriod.LATE_NIGHT, range(lateNightStartTime, lateNightEndTime));
        return result;
    }

    public static Map<MealPeriod, MealTimeRange> defaultMealPeriods() {
        Map<MealPeriod, MealTimeRange> result = new EnumMap<>(MealPeriod.class);
        result.put(MealPeriod.BREAKFAST, null);
        result.put(MealPeriod.LUNCH, new MealTimeRange(LocalTime.of(11, 0), LocalTime.of(14, 0)));
        result.put(MealPeriod.DINNER, new MealTimeRange(LocalTime.of(17, 0), LocalTime.of(20, 0)));
        result.put(MealPeriod.LATE_NIGHT, null);
        return result;
    }

    private void setMealPeriods(Map<MealPeriod, MealTimeRange> mealPeriods) {
        Map<MealPeriod, MealTimeRange> ranges = mealPeriods == null ? defaultMealPeriods() : mealPeriods;
        MealTimeRange breakfast = ranges.get(MealPeriod.BREAKFAST);
        breakfastStartTime = breakfast == null ? null : breakfast.startTime();
        breakfastEndTime = breakfast == null ? null : breakfast.endTime();
        MealTimeRange lunch = ranges.get(MealPeriod.LUNCH);
        lunchStartTime = lunch == null ? null : lunch.startTime();
        lunchEndTime = lunch == null ? null : lunch.endTime();
        MealTimeRange dinner = ranges.get(MealPeriod.DINNER);
        dinnerStartTime = dinner == null ? null : dinner.startTime();
        dinnerEndTime = dinner == null ? null : dinner.endTime();
        MealTimeRange lateNight = ranges.get(MealPeriod.LATE_NIGHT);
        lateNightStartTime = lateNight == null ? null : lateNight.startTime();
        lateNightEndTime = lateNight == null ? null : lateNight.endTime();
    }

    private static MealTimeRange range(LocalTime start, LocalTime end) {
        return start == null && end == null ? null : new MealTimeRange(start, end);
    }

    private static String serialize(List<Integer> days) {
        return days == null ? null : String.join(",", days.stream().map(String::valueOf).toList());
    }

    private static String serializeReservationTimeRangesByService(Map<String, List<ReservationTimeRange>> rangesByService) {
        Map<String, List<ReservationTimeRange>> values = rangesByService == null ? defaultReservationTimeRangesByService() : rangesByService;
        return String.join("|", List.of("haircut", "wash").stream()
                .map(serviceId -> serviceId + "=" + serializeReservationTimeRangeList(values.getOrDefault(serviceId, defaultReservationTimeRanges())))
                .toList());
    }

    private static String serializeReservationSettingsByService(Map<String, ReservationServiceSettings> settingsByService) {
        Map<String, ReservationServiceSettings> values = settingsByService == null ? defaultReservationSettingsByService() : settingsByService;
        return String.join("|", List.of("haircut", "wash").stream()
                .map(serviceId -> {
                    ReservationServiceSettings settings = values.getOrDefault(serviceId, ReservationServiceSettings.defaults());
                    return serviceId + "=" + settings.dateMode() + "," + settings.dayCount() + "," + settings.availabilityBoundary() + "," + settings.availabilityMinutes() + "," + settings.autoComplete() + "," + settings.restDayMode() + "," + serializeDayList(settings.weeklyRestDays()) + "," + serializeDayList(settings.monthlyRestDays());
                })
                .toList());
    }

    private Map<String, ReservationServiceSettings> legacyReservationSettingsByService() {
        ReservationServiceSettings settings = new ReservationServiceSettings(
                reservationDateMode == null ? ReservationDateMode.SINGLE_DATE : reservationDateMode,
                reservationDayCount == null || reservationDayCount < 1 || reservationDayCount > 31 ? 7 : reservationDayCount,
                reservationAvailabilityBoundary == null ? ReservationAvailabilityBoundary.END_BEFORE : reservationAvailabilityBoundary,
                reservationAvailabilityMinutes == null || reservationAvailabilityMinutes < 0 || reservationAvailabilityMinutes > 999 ? 0 : reservationAvailabilityMinutes,
                reservationAutoComplete != null && reservationAutoComplete,
                ReservationRestDayMode.WEEKLY,
                List.of(),
                List.of());
        return Map.of("haircut", settings, "wash", settings);
    }

    private static Map<String, ReservationServiceSettings> defaultReservationSettingsByService() {
        ReservationServiceSettings settings = ReservationServiceSettings.defaults();
        return Map.of("haircut", settings, "wash", settings);
    }

    private static Map<String, ReservationServiceSettings> parseReservationSettingsByService(
            String value,
            Map<String, ReservationServiceSettings> fallback) {
        Map<String, ReservationServiceSettings> parsed = new LinkedHashMap<>(fallback);
        try {
            for (String serviceValue : value.split("\\|")) {
                String[] parts = serviceValue.split("=", 2);
                if (parts.length != 2 || !List.of("haircut", "wash").contains(parts[0])) continue;
                String[] fields = parts[1].split(",", -1);
                if (fields.length != 5 && fields.length != 8) continue;
                ReservationServiceSettings settings = new ReservationServiceSettings(
                        ReservationDateMode.valueOf(fields[0]),
                        Integer.parseInt(fields[1]),
                        ReservationAvailabilityBoundary.valueOf(fields[2]),
                        Integer.parseInt(fields[3]),
                        Boolean.parseBoolean(fields[4]),
                        fields.length == 8 ? ReservationRestDayMode.valueOf(fields[5]) : ReservationRestDayMode.WEEKLY,
                        fields.length == 8 ? parseDayList(fields[6]) : List.of(),
                        fields.length == 8 ? parseDayList(fields[7]) : List.of());
                if (settings.dayCount() >= 1 && settings.dayCount() <= 31
                        && settings.availabilityMinutes() >= 0 && settings.availabilityMinutes() <= 999) {
                    parsed.put(parts[0], settings);
                }
            }
        } catch (RuntimeException ignored) {
            return fallback;
        }
        return Map.copyOf(parsed);
    }

    private static String serializeDayList(List<Integer> days) {
        return days == null ? "" : String.join(";", days.stream().map(String::valueOf).toList());
    }

    private static List<Integer> parseDayList(String value) {
        if (value == null || value.isBlank()) return List.of();
        return Arrays.stream(value.split(";"))
                .map(String::trim)
                .map(Integer::valueOf)
                .distinct()
                .sorted()
                .toList();
    }

    private static String serializeReservationTimeRangeList(List<ReservationTimeRange> ranges) {
        List<ReservationTimeRange> values = ranges == null || ranges.isEmpty() ? defaultReservationTimeRanges() : ranges;
        return String.join(";", values.stream()
                .map(range -> range.startTime() + "-" + range.endTime() + "@" + range.capacity())
                .toList());
    }

    private static Map<String, List<ReservationTimeRange>> parseReservationTimeRangesByService(String value) {
        if (value == null || value.isBlank()) return defaultReservationTimeRangesByService();
        if (!value.contains("=")) {
            List<ReservationTimeRange> legacyRanges = parseReservationTimeRangeList(value);
            Map<String, List<ReservationTimeRange>> migrated = new LinkedHashMap<>();
            migrated.put("haircut", legacyRanges);
            migrated.put("wash", legacyRanges);
            return Map.copyOf(migrated);
        }
        try {
            Map<String, List<ReservationTimeRange>> parsed = new LinkedHashMap<>();
            for (String serviceValue : value.split("\\|")) {
                String[] parts = serviceValue.split("=", 2);
                if (parts.length == 2 && List.of("haircut", "wash").contains(parts[0])) {
                    parsed.put(parts[0], parseReservationTimeRangeList(parts[1]));
                }
            }
            for (String serviceId : List.of("haircut", "wash")) {
                parsed.putIfAbsent(serviceId, defaultReservationTimeRanges());
            }
            return Map.copyOf(parsed);
        } catch (RuntimeException exception) {
            return defaultReservationTimeRangesByService();
        }
    }

    private static List<ReservationTimeRange> parseReservationTimeRangeList(String value) {
        if (value == null || value.isBlank()) return defaultReservationTimeRanges();
        try {
            return Arrays.stream(value.split(";"))
                    .map(String::trim)
                    .map(range -> {
                        int capacitySeparator = range.lastIndexOf('@');
                        String timeRange = capacitySeparator < 0 ? range : range.substring(0, capacitySeparator);
                        int capacity = capacitySeparator < 0 ? 12 : Integer.parseInt(range.substring(capacitySeparator + 1));
                        String[] parts = timeRange.split("-", 2);
                        return new ReservationTimeRange(LocalTime.parse(parts[0]), LocalTime.parse(parts[1]), capacity);
                    })
                    .toList();
        } catch (RuntimeException exception) {
            return defaultReservationTimeRanges();
        }
    }

    public static Map<String, List<ReservationTimeRange>> defaultReservationTimeRangesByService() {
        return defaultReservationTimeRangesByService(defaultReservationTimeRanges());
    }

    private static Map<String, List<ReservationTimeRange>> defaultReservationTimeRangesByService(List<ReservationTimeRange> ranges) {
        Map<String, List<ReservationTimeRange>> result = new LinkedHashMap<>();
        result.put("haircut", List.copyOf(ranges));
        result.put("wash", List.copyOf(ranges));
        return Map.copyOf(result);
    }

    public static List<ReservationTimeRange> defaultReservationTimeRanges() {
        return List.of(
                new ReservationTimeRange(LocalTime.of(8, 0), LocalTime.NOON),
                new ReservationTimeRange(LocalTime.of(13, 0), LocalTime.of(18, 0)));
    }

    private static List<Integer> parse(String value, int maximum) {
        if (value == null || value.isBlank()) return IntStream.rangeClosed(1, maximum).boxed().toList();
        try {
            List<Integer> days = Arrays.stream(value.split(","))
                    .map(String::trim)
                    .map(Integer::valueOf)
                    .distinct()
                    .sorted()
                    .toList();
            if (days.isEmpty() || days.stream().anyMatch(day -> day < 1 || day > maximum)) {
                return IntStream.rangeClosed(1, maximum).boxed().toList();
            }
            return days;
        } catch (NumberFormatException exception) {
            return IntStream.rangeClosed(1, maximum).boxed().toList();
        }
    }
}
