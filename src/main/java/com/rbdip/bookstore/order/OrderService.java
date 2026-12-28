package com.rbdip.bookstore.order;

import com.rbdip.bookstore.order.OrderItemsResolver.ResolvedItem;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OrderService {

    private static final String DEFAULT_CUSTOMER_TYPE = "regular";
    private static final String INITIAL_ORDER_STATUS = "new";

    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final OrderValidator orderValidator;
    private final OrderItemsResolver orderItemsResolver;
    private final PricingCalculator pricingCalculator;
    private final OrderNotificationService notificationService;

    public OrderService(
            OrderRepository orderRepository,
            OrderItemRepository orderItemRepository,
            OrderValidator orderValidator,
            OrderItemsResolver orderItemsResolver,
            PricingCalculator pricingCalculator,
            OrderNotificationService notificationService) {
        this.orderRepository = orderRepository;
        this.orderItemRepository = orderItemRepository;
        this.orderValidator = orderValidator;
        this.orderItemsResolver = orderItemsResolver;
        this.pricingCalculator = pricingCalculator;
        this.notificationService = notificationService;
    }

    @Transactional
    public Order createOrder(CreateOrderRequest request) {
        orderValidator.validate(request);

        List<ResolvedItem> items = orderItemsResolver.resolve(request.items());

        List<PricingCalculator.LineItem> lineItems = items.stream()
                .map(item -> new PricingCalculator.LineItem(
                        item.product().getPrice(),
                        item.quantity()))
                .toList();

        String customerType = request.customerType() == null
                ? DEFAULT_CUSTOMER_TYPE
                : request.customerType();

        BigDecimal total = pricingCalculator.calculateOrderTotal(
                lineItems,
                customerType,
                request.couponCode());

        Order order = new Order(
                request.customerFullName(),
                request.customerAddress(),
                request.customerPhone(),
                INITIAL_ORDER_STATUS);

        order = orderRepository.save(order);

        for (ResolvedItem item : items) {
            orderItemRepository.save(new OrderItem(
                    order.getId(),
                    item.product().getName(),
                    item.product().getPrice(),
                    item.quantity()));
        }

        notificationService.sendConfirmation(
                request.customerFullName(),
                order.getId(),
                total);

        return order;
    }
}
