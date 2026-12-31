package com.yueguanji.backend.menus;

import com.yueguanji.backend.common.ApiException;
import com.yueguanji.backend.products.DishProduct;
import com.yueguanji.backend.products.ProductRepository;
import com.yueguanji.backend.products.ProductResponse;
import com.yueguanji.backend.systemconfig.MealPeriod;
import com.yueguanji.backend.systemconfig.MealTimeRange;
import com.yueguanji.backend.systemconfig.MenuSaleMode;
import com.yueguanji.backend.systemconfig.SystemConfiguration;
import com.yueguanji.backend.systemconfig.SystemConfigurationRepository;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.IntStream;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class MenuScheduleService {
    private final MenuScheduleRepository scheduleRepository;
    private final MenuScheduleItemRepository itemRepository;
    private final ProductRepository productRepository;
    private final SystemConfigurationRepository configurationRepository;

    public MenuScheduleService(MenuScheduleRepository scheduleRepository, MenuScheduleItemRepository itemRepository,
            ProductRepository productRepository, SystemConfigurationRepository configurationRepository) {
        this.scheduleRepository = scheduleRepository;
        this.itemRepository = itemRepository;
        this.productRepository = productRepository;
        this.configurationRepository = configurationRepository;
    }

    @Transactional(readOnly = true)
    public MenuScheduleListResponse list(MenuSaleMode mode) {
        List<String> dayKeys = configuredDayKeys(mode);
        List<MealPeriod> mealPeriods = configuredMealPeriods();
        List<String> ids = dayKeys.stream()
                .flatMap(dayKey -> mealPeriods.stream().map(mealPeriod -> scheduleId(mode, dayKey, mealPeriod)))
                .toList();
        Map<String, MenuSchedule> schedules = new HashMap<>();
        scheduleRepository.findAllById(ids).forEach(schedule -> schedules.put(schedule.getId(), schedule));
        List<MenuScheduleItem> allItems = ids.isEmpty() ? List.of() : itemRepository.findByScheduleIdInOrderByScheduleIdAscSortOrderAscIdAsc(ids);
        Map<String, List<MenuScheduleItem>> itemsBySchedule = allItems.stream()
                .collect(java.util.stream.Collectors.groupingBy(MenuScheduleItem::getScheduleId));
        Map<Long, DishProduct> products = productRepository.findAllById(allItems.stream().map(MenuScheduleItem::getProductId).distinct().toList())
                .stream().collect(java.util.stream.Collectors.toMap(DishProduct::getId, product -> product));

        List<MenuScheduleDayResponse> days = new ArrayList<>();
        for (String dayKey : dayKeys) {
            for (MealPeriod mealPeriod : mealPeriods) {
                String id = scheduleId(mode, dayKey, mealPeriod);
                MenuSchedule schedule = schedules.get(id);
                List<MenuScheduleProductResponse> items = itemsBySchedule.getOrDefault(id, List.of()).stream()
                        .map(item -> {
                            DishProduct product = products.get(item.getProductId());
                            return product == null ? null : new MenuScheduleProductResponse(item.getSortOrder(), ProductResponse.from(product));
                        })
                        .filter(java.util.Objects::nonNull)
                        .toList();
                days.add(new MenuScheduleDayResponse(dayKey, mealPeriod,
                        schedule == null ? MenuScheduleStatus.DRAFT : schedule.getStatus(),
                        schedule == null ? null : schedule.getUpdatedAt(),
                        schedule == null ? null : schedule.getPublishedAt(),
                        items));
            }
        }
        return new MenuScheduleListResponse(mode, days);
    }

    @Transactional
    public MenuScheduleDayResponse saveDraft(MenuSaleMode mode, String saleDayKey, MealPeriod mealPeriod, MenuScheduleWriteRequest request) {
        validateConfiguredDay(mode, saleDayKey);
        validateConfiguredMealPeriod(mealPeriod);
        List<Long> productIds = request.productIds();
        if (productIds.stream().anyMatch(id -> id == null || id <= 0)) throw ApiException.badRequest("INVALID_PRODUCT_ID", "菜单中包含无效菜品。");
        if (new HashSet<>(productIds).size() != productIds.size()) throw ApiException.badRequest("DUPLICATE_MENU_ITEM", "菜单中不能重复添加同一道菜。");
        List<DishProduct> products = productRepository.findAllById(productIds);
        if (products.size() != productIds.size()) throw ApiException.badRequest("PRODUCT_NOT_FOUND", "菜单中有菜品已不存在，请刷新后重试。");

        String id = scheduleId(mode, saleDayKey, mealPeriod);
        MenuSchedule schedule = scheduleRepository.findById(id).orElseGet(() -> new MenuSchedule(id, mode, saleDayKey, mealPeriod));
        schedule.saveDraft();
        scheduleRepository.save(schedule);
        itemRepository.deleteByScheduleId(id);
        itemRepository.flush();
        List<MenuScheduleItem> items = IntStream.range(0, productIds.size())
                .mapToObj(index -> new MenuScheduleItem(id, productIds.get(index), index))
                .toList();
        itemRepository.saveAll(items);
        return toDayResponse(schedule, mealPeriod, items, products);
    }

    @Transactional
    public MenuScheduleDayResponse publish(MenuSaleMode mode, String saleDayKey, MealPeriod mealPeriod) {
        validateConfiguredDay(mode, saleDayKey);
        validateConfiguredMealPeriod(mealPeriod);
        String id = scheduleId(mode, saleDayKey, mealPeriod);
        MenuSchedule schedule = scheduleRepository.findById(id)
                .orElseThrow(() -> ApiException.badRequest("MENU_EMPTY", "请先安排菜品并保存菜单。"));
        List<MenuScheduleItem> items = itemRepository.findByScheduleIdOrderBySortOrderAscIdAsc(id);
        if (items.isEmpty()) throw ApiException.badRequest("MENU_EMPTY", "菜单至少需要安排一道菜才能发布。");
        Map<Long, DishProduct> products = productRepository.findAllById(items.stream().map(MenuScheduleItem::getProductId).toList())
                .stream().collect(java.util.stream.Collectors.toMap(DishProduct::getId, product -> product));
        for (MenuScheduleItem item : items) {
            DishProduct product = products.get(item.getProductId());
            if (product == null) throw ApiException.conflict("MENU_PRODUCT_REMOVED", "菜单中有菜品已删除，请移除后重新保存。");
        }
        schedule.publish();
        scheduleRepository.save(schedule);
        return toDayResponse(schedule, mealPeriod, items, new ArrayList<>(products.values()));
    }

    @Transactional
    public MenuScheduleListResponse publishAll(MenuSaleMode mode) {
        List<MealPeriod> mealPeriods = configuredMealPeriods();
        List<String> ids = configuredDayKeys(mode).stream()
                .flatMap(dayKey -> mealPeriods.stream().map(mealPeriod -> scheduleId(mode, dayKey, mealPeriod)))
                .toList();
        List<MenuSchedule> schedules = scheduleRepository.findAllById(ids);
        List<MenuScheduleItem> items = ids.isEmpty() ? List.of() : itemRepository.findByScheduleIdInOrderByScheduleIdAscSortOrderAscIdAsc(ids);
        Set<String> schedulesWithItems = items.stream().map(MenuScheduleItem::getScheduleId).collect(java.util.stream.Collectors.toSet());
        List<MenuSchedule> schedulesWithDishes = schedules.stream()
                .filter(schedule -> schedulesWithItems.contains(schedule.getId()))
                .toList();
        if (schedulesWithDishes.isEmpty()) throw ApiException.badRequest("MENU_EMPTY", "当前没有已安排菜品的餐次菜单可发布。");

        Map<Long, DishProduct> products = productRepository.findAllById(items.stream().map(MenuScheduleItem::getProductId).distinct().toList())
                .stream().collect(java.util.stream.Collectors.toMap(DishProduct::getId, product -> product));
        for (MenuScheduleItem item : items) {
            DishProduct product = products.get(item.getProductId());
            if (product == null) throw ApiException.conflict("MENU_PRODUCT_REMOVED", "有菜单引用的菜品已删除，请刷新后重新保存菜单。");
        }
        schedulesWithDishes.forEach(MenuSchedule::publish);
        scheduleRepository.saveAll(schedulesWithDishes);
        return list(mode);
    }

    @Transactional
    public void removeProductFromSchedules(long productId) {
        List<MenuScheduleItem> items = itemRepository.findByProductId(productId);
        if (items.isEmpty()) return;
        List<String> scheduleIds = items.stream().map(MenuScheduleItem::getScheduleId).distinct().toList();
        itemRepository.deleteAll(items);
        scheduleRepository.findAllById(scheduleIds).forEach(MenuSchedule::saveDraft);
    }

    @Transactional(readOnly = true)
    public PublicMenuResponse publicMenu(LocalDate requestedDate, MealPeriod requestedMealPeriod) {
        LocalDate date = requestedDate == null ? LocalDate.now() : requestedDate;
        SystemConfiguration configuration = currentConfiguration();
        MenuSaleMode mode = configuration == null ? MenuSaleMode.WEEKLY : configuration.getMenuSaleMode();
        MealPeriod mealPeriod = requestedMealPeriod == null ? MealPeriod.LUNCH : requestedMealPeriod;
        String saleDayKey = mode == MenuSaleMode.WEEKLY
                ? "week-" + date.getDayOfWeek().getValue()
                : "month-" + date.getDayOfMonth();
        if (!configuredDayKeys(mode).contains(saleDayKey) || !configuredMealPeriods().contains(mealPeriod)) {
            return new PublicMenuResponse(mode, date, saleDayKey, mealPeriod, false, List.of());
        }
        MenuSchedule schedule = scheduleRepository.findById(scheduleId(mode, saleDayKey, mealPeriod)).orElse(null);
        if (schedule == null || schedule.getStatus() != MenuScheduleStatus.PUBLISHED) {
            return new PublicMenuResponse(mode, date, saleDayKey, mealPeriod, false, List.of());
        }
        List<MenuScheduleItem> menuItems = itemRepository.findByScheduleIdOrderBySortOrderAscIdAsc(schedule.getId());
        Map<Long, DishProduct> productsById = productRepository.findAllById(menuItems.stream().map(MenuScheduleItem::getProductId).toList())
                .stream().collect(java.util.stream.Collectors.toMap(DishProduct::getId, product -> product));
        List<ProductResponse> products = menuItems.stream()
                .map(item -> productsById.get(item.getProductId()))
                .filter(java.util.Objects::nonNull)
                .map(ProductResponse::from)
                .toList();
        return new PublicMenuResponse(mode, date, saleDayKey, mealPeriod, true, products);
    }

    private MenuScheduleDayResponse toDayResponse(MenuSchedule schedule, MealPeriod mealPeriod, List<MenuScheduleItem> items, List<DishProduct> products) {
        Map<Long, DishProduct> byId = products.stream().collect(java.util.stream.Collectors.toMap(DishProduct::getId, product -> product));
        return new MenuScheduleDayResponse(schedule.getSaleDayKey(), mealPeriod, schedule.getStatus(), schedule.getUpdatedAt(), schedule.getPublishedAt(),
                items.stream().sorted(java.util.Comparator.comparingInt(MenuScheduleItem::getSortOrder))
                        .map(item -> byId.get(item.getProductId()))
                        .filter(java.util.Objects::nonNull)
                        .map(product -> new MenuScheduleProductResponse(items.stream().filter(item -> item.getProductId().equals(product.getId())).findFirst().orElseThrow().getSortOrder(), ProductResponse.from(product)))
                        .toList());
    }

    private void validateConfiguredDay(MenuSaleMode mode, String saleDayKey) {
        if (!configuredDayKeys(mode).contains(saleDayKey)) throw ApiException.badRequest("INVALID_SALE_DAY", "该菜单日期不在当前系统配置中。");
    }

    private void validateConfiguredMealPeriod(MealPeriod mealPeriod) {
        if (!configuredMealPeriods().contains(mealPeriod)) throw ApiException.badRequest("MEAL_PERIOD_DISABLED", "该餐次尚未设置售卖时间段或已停用。");
    }

    private List<MealPeriod> configuredMealPeriods() {
        SystemConfiguration configuration = currentConfiguration();
        Map<MealPeriod, MealTimeRange> periods = configuration == null || configuration.needsDefaultMealPeriods()
                ? SystemConfiguration.defaultMealPeriods()
                : configuration.getMealPeriods();
        return new ArrayList<>(periods.entrySet().stream().filter(entry -> entry.getValue() != null).map(Map.Entry::getKey).toList());
    }

    private List<String> configuredDayKeys(MenuSaleMode mode) {
        SystemConfiguration configuration = currentConfiguration();
        List<Integer> days = configuration == null
                ? IntStream.rangeClosed(1, mode == MenuSaleMode.WEEKLY ? 7 : 31).boxed().toList()
                : mode == MenuSaleMode.WEEKLY ? configuration.getWeeklySaleDays() : configuration.getMonthlySaleDays();
        String prefix = mode == MenuSaleMode.WEEKLY ? "week-" : "month-";
        return days.stream().map(day -> prefix + day).toList();
    }

    private SystemConfiguration currentConfiguration() {
        return configurationRepository.findById(SystemConfiguration.SINGLETON_ID).orElse(null);
    }

    private String scheduleId(MenuSaleMode mode, String saleDayKey, MealPeriod mealPeriod) {
        String base = mode.name() + ":" + saleDayKey;
        return mealPeriod == MealPeriod.LUNCH ? base : base + ":" + mealPeriod.name();
    }
}
