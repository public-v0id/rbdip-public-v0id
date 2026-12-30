package com.rbdip.bookstore.order;

import com.rbdip.bookstore.customer.Customer;
import com.rbdip.bookstore.customer.CustomerRepository;
import com.rbdip.bookstore.order.OrderItemsResolver.ResolvedItem;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class OrderService {

    private static final String DEFAULT_CUSTOMER_TYPE = "regular";
    private static final String INITIAL_ORDER_STATUS = "new";

    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final CustomerRepository customerRepository;
    private final OrderValidator orderValidator;
    private final OrderItemsResolver orderItemsResolver;
    private final PricingCalculator pricingCalculator;
    private final OrderNotificationService notificationService;

    public OrderService(
            OrderRepository orderRepository,
            OrderItemRepository orderItemRepository,
            CustomerRepository customerRepository,
            OrderValidator orderValidator,
            OrderItemsResolver orderItemsResolver,
            PricingCalculator pricingCalculator,
            OrderNotificationService notificationService) {
        this.orderRepository = orderRepository;
        this.orderItemRepository = orderItemRepository;
        this.customerRepository = customerRepository;
        this.orderValidator = orderValidator;
        this.orderItemsResolver = orderItemsResolver;
        this.pricingCalculator = pricingCalculator;
        this.notificationService = notificationService;
    }

    private List<PricingCalculator.LineItem> toLineItems(
            List<ResolvedItem> items) {
        return items.stream()
                .map(item -> new PricingCalculator.LineItem(
                        item.product().getPrice(),
                        item.quantity()))
                .toList();
    }

    @Transactional
    public Order createOrder(CreateOrderRequest request) {
        orderValidator.validate(request);

        List<ResolvedItem> items = orderItemsResolver.resolve(request.items());

        List<PricingCalculator.LineItem> lineItems = toLineItems(items);

        String customerType = request.customerType() == null
                ? DEFAULT_CUSTOMER_TYPE
                : request.customerType();

        BigDecimal total = pricingCalculator.calculateOrderTotal(
                lineItems,
                customerType,
                request.couponCode());

        Customer customer = customerRepository.save(new Customer(
                request.customerFullName(),
                request.customerAddress(),
                request.customerPhone()));

        Order order = orderRepository.save(new Order(
                customer,
                INITIAL_ORDER_STATUS));

        for (ResolvedItem item : items) {
            orderItemRepository.save(new OrderItem(
                    order.getId(),
                    item.product(),
                    item.quantity()));
        }

        notificationService.sendConfirmation(
                request.customerFullName(),
                order.getId(),
                total);

        return order;
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> listOrders() {
        List<Order> orders = orderRepository.findAll();

        if (orders.isEmpty()) {
            return List.of();
        }

        List<Long> orderIds = orders.stream()
                .map(Order::getId)
                .toList();

        Map<Long, List<OrderItem>> itemsByOrderId =
                orderItemRepository.findByOrderIdIn(orderIds).stream()
                        .collect(java.util.stream.Collectors.groupingBy(
                                OrderItem::getOrderId));

        return orders.stream()
                .map(order -> {
                    List<OrderItem> items = itemsByOrderId.getOrDefault(
                            order.getId(), List.of());

                    return Map.<String, Object>of(
                            "id", order.getId(),
                            "customerFullName", order.getCustomer().getFullName(),
                            "status", order.getStatus(),
                            "items", items.stream()
                                    .map(item -> Map.of(
                                            "productName", item.getProduct().getName(),
                                            "quantity", item.getQuantity()))
                                    .toList());
                })
                .toList();
    }
}
