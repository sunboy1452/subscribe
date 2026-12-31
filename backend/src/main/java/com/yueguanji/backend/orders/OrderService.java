package com.yueguanji.backend.orders;

import com.yueguanji.backend.common.ApiException;
import com.yueguanji.backend.menus.MenuScheduleService;
import com.yueguanji.backend.products.DishProduct;
import com.yueguanji.backend.products.ProductRepository;
import com.yueguanji.backend.systemconfig.MealPeriod;
import com.yueguanji.backend.systemconfig.MealTimeRange;
import com.yueguanji.backend.systemconfig.OrderCancellationMode;
import com.yueguanji.backend.systemconfig.SystemConfigurationResponse;
import com.yueguanji.backend.systemconfig.SystemConfigurationService;
import com.yueguanji.backend.users.MiniProgramUserInfo;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OrderService {
    private final CanteenOrderRepository orderRepository;
    private final ProductRepository productRepository;
    private final MenuScheduleService menuScheduleService;
    private final SystemConfigurationService configurationService;

    public OrderService(CanteenOrderRepository orderRepository, ProductRepository productRepository, MenuScheduleService menuScheduleService, SystemConfigurationService configurationService) {
        this.orderRepository = orderRepository;
        this.productRepository = productRepository;
        this.menuScheduleService = menuScheduleService;
        this.configurationService = configurationService;
    }

    @Transactional(readOnly = true)
    public OrderPageResponse list(String keyword, CanteenOrderStatus status, LocalDate date, int requestedPage, int requestedPageSize) {
        int page = Math.max(1, requestedPage);
        int pageSize = Math.min(100, Math.max(1, requestedPageSize));
        String normalizedKeyword = keyword == null || keyword.isBlank() ? null : keyword.trim();
        Page<CanteenOrder> result = orderRepository.search(normalizedKeyword, status, date,
                PageRequest.of(page - 1, pageSize, Sort.by(Sort.Direction.DESC, "createdAt")));
        LocalDate today = LocalDate.now();
        return new OrderPageResponse(
                result.getContent().stream().map(OrderResponse::from).toList(),
                new OrderPageResponse.Meta(page, pageSize, result.getTotalElements(), result.getTotalPages(),
                        orderRepository.countByDate(today), orderRepository.countByStatus(CanteenOrderStatus.PENDING),
                        orderRepository.countByStatus(CanteenOrderStatus.PREPARING), orderRepository.countByStatus(CanteenOrderStatus.READY),
                        orderRepository.sumRevenueByDate(today, CanteenOrderStatus.CANCELLED)));
    }

    @Transactional(readOnly = true)
    public List<OrderResponse> listMine(String userId) {
        SystemConfigurationResponse configuration = configurationService.get();
        return orderRepository.findByUserIdOrderByCreatedAtDesc(userId).stream()
                .map(order -> OrderResponse.from(order, canCustomerCancel(order, configuration))).toList();
    }

    @Transactional(readOnly = true)
    public List<OrderResponse> listWorkbench() {
        return orderRepository.findByDateAndStatusInOrderByPickupTimeAscCreatedAtAsc(LocalDate.now(),
                List.of(CanteenOrderStatus.PENDING, CanteenOrderStatus.PREPARING, CanteenOrderStatus.READY))
                .stream().map(OrderResponse::from).toList();
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public OrderResponse create(MiniProgramUserInfo user, OrderCreateRequest request) {
        SystemConfigurationResponse configuration = configurationService.get();
        var existingOrder = orderRepository.findByUserIdAndClientRequestId(user.id(), request.clientRequestId());
        if (existingOrder.isPresent()) {
            CanteenOrder order = existingOrder.get();
            return OrderResponse.from(order, canCustomerCancel(order, configuration));
        }
        if (!configuration.onlineOrderingEnabled()) throw ApiException.conflict("ONLINE_ORDERING_CLOSED", "在线点餐暂未开放，请稍后再试。");
        if (request.date().isBefore(LocalDate.now())) throw ApiException.badRequest("ORDER_DATE_IN_PAST", "不能为已经过去的日期下单。");
        if (request.date().isAfter(LocalDate.now())) throw ApiException.badRequest("ORDER_DATE_UNSUPPORTED", "当前仅支持当天取餐下单。");

        List<OrderItemRequest> requestedItems = request.items();
        List<Long> productIds = requestedItems.stream().map(OrderItemRequest::productId).toList();
        if (productIds.stream().anyMatch(id -> id == null || id <= 0)) throw ApiException.badRequest("INVALID_PRODUCT_ID", "订单中包含无效菜品。");
        if (new HashSet<>(productIds).size() != productIds.size()) throw ApiException.badRequest("DUPLICATE_ORDER_ITEM", "订单中不能重复添加同一道菜。");

        var menu = menuScheduleService.publicMenu(request.date(), request.mealPeriod());
        if (!menu.published()) throw ApiException.conflict("MENU_NOT_PUBLISHED", "该餐次菜单尚未发布，请返回菜单重新选择。");
        validatePickupTime(request.date(), request.mealPeriod(), request.pickupTime(), configuration);
        Set<Long> menuProductIds = menu.items().stream().map(item -> item.id()).collect(java.util.stream.Collectors.toSet());
        if (!menuProductIds.containsAll(productIds)) throw ApiException.conflict("ORDER_ITEM_NOT_IN_MENU", "订单中有菜品已不在当前餐次菜单，请刷新后重试。");

        List<Long> sortedIds = productIds.stream().sorted().toList();
        List<DishProduct> lockedProducts = productRepository.findAllByIdForUpdate(sortedIds);
        if (lockedProducts.size() != sortedIds.size()) throw ApiException.conflict("ORDER_PRODUCT_REMOVED", "订单中有菜品已删除，请刷新后重试。");
        existingOrder = orderRepository.findByUserIdAndClientRequestId(user.id(), request.clientRequestId());
        if (existingOrder.isPresent()) {
            CanteenOrder order = existingOrder.get();
            return OrderResponse.from(order, canCustomerCancel(order, configuration));
        }
        Map<Long, DishProduct> byId = new HashMap<>();
        lockedProducts.forEach(product -> byId.put(product.getId(), product));

        BigDecimal total = BigDecimal.ZERO;
        List<CanteenOrderItem> orderItems = new ArrayList<>();
        for (OrderItemRequest item : requestedItems) {
            if (item.quantity() > configuration.perOrderProductLimit()) {
                throw ApiException.badRequest("ORDER_ITEM_LIMIT_EXCEEDED", "每笔订单中每个菜品最多可购买 " + configuration.perOrderProductLimit() + " 份。");
            }
            DishProduct product = byId.get(item.productId());
            if (!product.isActive()) throw ApiException.conflict("ORDER_PRODUCT_OFF_SHELF", "“" + product.getName() + "”已下架，请移除后再提交。");
            if (product.getStock() < item.quantity()) throw ApiException.conflict("ORDER_PRODUCT_OUT_OF_STOCK", "“" + product.getName() + "”库存不足，请刷新菜单后重试。");
            long alreadyOrdered = orderRepository.sumActiveQuantityForUserAndProduct(user.id(), request.date(), item.productId(), CanteenOrderStatus.CANCELLED);
            if (alreadyOrdered + item.quantity() > configuration.perUserProductLimit()) {
                throw ApiException.conflict("USER_PRODUCT_LIMIT_EXCEEDED", "您在本餐次对“" + product.getName() + "”累计最多可购买 " + configuration.perUserProductLimit() + " 份，已下单 " + alreadyOrdered + " 份。");
            }
            product.recordSale(item.quantity());
            total = total.add(product.getPrice().multiply(BigDecimal.valueOf(item.quantity())));
            orderItems.add(new CanteenOrderItem(product.getId(), product.getName(), product.getPrice(), item.quantity()));
        }

        String normalizedNote = request.note() == null || request.note().isBlank() ? null : request.note().trim();
        CanteenOrder order = new CanteenOrder(generateId(), user.id(), request.clientRequestId(), user.name(), user.department() == null ? "" : user.department(),
                request.date(), request.mealPeriod(), request.pickupTime().trim(), normalizedNote, total);
        orderItems.forEach(order::addItem);
        productRepository.saveAll(lockedProducts);
        CanteenOrder savedOrder = orderRepository.save(order);
        return OrderResponse.from(savedOrder, canCustomerCancel(savedOrder, configuration));
    }

    private void validatePickupTime(LocalDate date, MealPeriod mealPeriod, String pickupTime, SystemConfigurationResponse configuration) {
        MealTimeRange range = configuration.mealPeriods().get(mealPeriod);
        if (range == null) throw ApiException.badRequest("MEAL_PERIOD_DISABLED", "该餐次当前没有开放取餐时间。");

        int startMinutes = range.startTime().getHour() * 60 + range.startTime().getMinute();
        int configuredEndMinutes = range.endTime().getHour() * 60 + range.endTime().getMinute();
        LocalDateTime now = LocalDateTime.now();
        int currentMinutes = now.getHour() * 60 + now.getMinute();
        boolean overnight = configuredEndMinutes <= startMinutes;
        boolean mealOpen = overnight
                ? currentMinutes >= startMinutes || currentMinutes < configuredEndMinutes
                : currentMinutes >= startMinutes && currentMinutes < configuredEndMinutes;
        if (!mealOpen) throw ApiException.conflict("MEAL_PERIOD_NOT_OPEN", "当前不在该餐次点餐时间内，暂不可下单。");

        int endMinutes = configuredEndMinutes;
        if (endMinutes <= startMinutes) endMinutes += 24 * 60;
        int slotCount = (endMinutes - startMinutes) / 30;
        List<PickupSlot> slots = new ArrayList<>();
        if (slotCount == 0) {
            slots.add(new PickupSlot(formatClock(startMinutes) + "—" + formatClock(endMinutes), startMinutes, endMinutes));
        } else {
            for (int index = 0; index < slotCount; index++) {
                int slotStart = startMinutes + index * 30;
                int slotEnd = slotStart + 30;
                slots.add(new PickupSlot(formatClock(slotStart) + "—" + formatClock(slotEnd), slotStart, slotEnd));
            }
        }

        PickupSlot selected = slots.stream().filter(slot -> slot.label().equals(pickupTime.trim())).findFirst()
                .orElseThrow(() -> ApiException.badRequest("INVALID_PICKUP_TIME", "请选择当前餐次提供的取餐时段。"));
        LocalDate periodStartDate = overnight && currentMinutes < configuredEndMinutes ? date.minusDays(1) : date;
        LocalDateTime slotEnd = LocalDateTime.of(periodStartDate.plusDays(selected.endMinutes() / (24 * 60)), LocalTime.of((selected.endMinutes() % (24 * 60)) / 60, selected.endMinutes() % 60));
        if (!slotEnd.isAfter(now)) throw ApiException.badRequest("PICKUP_TIME_EXPIRED", "该取餐时段已结束，请选择仍可取餐的时段。");
    }

    private String formatClock(int minutes) {
        int minuteOfDay = Math.floorMod(minutes, 24 * 60);
        return String.format(java.util.Locale.ROOT, "%02d:%02d", minuteOfDay / 60, minuteOfDay % 60);
    }

    private record PickupSlot(String label, int startMinutes, int endMinutes) {}

    @Transactional
    public OrderResponse updateStatus(String id, CanteenOrderStatus nextStatus) {
        if (nextStatus == CanteenOrderStatus.CANCELLED) {
            throw ApiException.badRequest("ORDER_CANCEL_NOTE_REQUIRED", "后台取消订单需要填写备注，请使用取消订单操作。");
        }
        CanteenOrder order = findOrderForUpdate(id);
        changeStatus(order, nextStatus);
        return OrderResponse.from(order);
    }

    @Transactional
    public OrderResponse cancelByAdmin(String id, String cancellationNote) {
        CanteenOrder order = findOrderForUpdate(id);
        if (cancellationNote == null || cancellationNote.isBlank()) {
            throw ApiException.badRequest("ORDER_CANCEL_NOTE_REQUIRED", "请填写取消备注。");
        }
        return cancelOrder(order, OrderCancellationSource.MERCHANT, cancellationNote);
    }

    @Transactional
    public OrderResponse cancelBySystem(String id, String cancellationNote) {
        CanteenOrder order = findOrderForUpdate(id);
        return cancelOrder(order, OrderCancellationSource.SYSTEM, cancellationNote);
    }

    @Transactional
    public OrderResponse cancelMine(String id, String userId) {
        CanteenOrder order = findOrderForUpdate(id);
        if (!order.getUserId().equals(userId)) throw ApiException.notFound("ORDER_NOT_FOUND", "未找到该订单。");
        if (order.getStatus() != CanteenOrderStatus.PENDING) throw ApiException.conflict("ORDER_CANNOT_CANCEL", "订单已开始备餐，暂时不能取消。");
        SystemConfigurationResponse configuration = configurationService.get();
        if (!canCustomerCancel(order, configuration)) {
            String message = configuration.orderCancellationMode() == OrderCancellationMode.NEVER
                    ? "当前订单取消规则不允许取消订单。"
                    : "已超过下单后的 " + configuration.orderCancellationWindowMinutes() + " 分钟，不能取消订单。";
            throw ApiException.conflict("ORDER_CANCELLATION_CLOSED", message);
        }
        return cancelOrder(order, OrderCancellationSource.USER, null);
    }

    private OrderResponse cancelOrder(CanteenOrder order, OrderCancellationSource source, String cancellationNote) {
        if (order.getStatus() == CanteenOrderStatus.CANCELLED) {
            throw ApiException.conflict("ORDER_ALREADY_CANCELLED", "该订单已经取消。");
        }
        if (order.getStatus() == CanteenOrderStatus.COMPLETED) {
            throw ApiException.conflict("ORDER_ALREADY_COMPLETED", "已完成订单不能取消。");
        }
        restoreStock(order);
        order.setCancellationNote(cancellationNote == null || cancellationNote.isBlank() ? null : cancellationNote.trim());
        order.setCancellationSource(source);
        order.setStatus(CanteenOrderStatus.CANCELLED);
        return OrderResponse.from(order);
    }

    private boolean canCustomerCancel(CanteenOrder order, SystemConfigurationResponse configuration) {
        if (order.getStatus() != CanteenOrderStatus.PENDING) return false;
        return switch (configuration.orderCancellationMode()) {
            case ANYTIME -> true;
            case WITHIN_MINUTES -> !java.time.Instant.now().isAfter(order.getCreatedAt().plusSeconds(configuration.orderCancellationWindowMinutes() * 60L));
            case NEVER -> false;
        };
    }

    private void changeStatus(CanteenOrder order, CanteenOrderStatus nextStatus) {
        CanteenOrderStatus current = order.getStatus();
        if (current == nextStatus) return;
        boolean allowed = switch (current) {
            case PENDING -> nextStatus == CanteenOrderStatus.PREPARING;
            case PREPARING -> nextStatus == CanteenOrderStatus.READY;
            case READY -> nextStatus == CanteenOrderStatus.COMPLETED;
            case COMPLETED, CANCELLED -> false;
        };
        if (!allowed) throw ApiException.conflict("INVALID_ORDER_TRANSITION", "该订单当前状态不能更新为所选状态。");
        order.setStatus(nextStatus);
    }

    private void restoreStock(CanteenOrder order) {
        List<Long> productIds = order.getItems().stream().map(CanteenOrderItem::getProductId).distinct().sorted().toList();
        List<DishProduct> products = productRepository.findAllByIdForUpdate(productIds);
        Map<Long, DishProduct> byId = new HashMap<>();
        products.forEach(product -> byId.put(product.getId(), product));
        for (CanteenOrderItem item : order.getItems()) {
            DishProduct product = byId.get(item.getProductId());
            if (product != null) product.restoreSale(item.getQuantity());
        }
        productRepository.saveAll(products);
    }

    private CanteenOrder findOrderForUpdate(String id) {
        return orderRepository.findByIdForUpdate(id).orElseThrow(() -> ApiException.notFound("ORDER_NOT_FOUND", "未找到该订单。"));
    }

    private String generateId() {
        String id;
        do {
            id = "C" + java.time.LocalDate.now().format(java.time.format.DateTimeFormatter.BASIC_ISO_DATE)
                    + "-" + UUID.randomUUID().toString().replace("-", "").substring(0, 8).toUpperCase(java.util.Locale.ROOT);
        } while (orderRepository.existsById(id));
        return id;
    }
}
