package com.rbdip.bookstore.order;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class PricingCalculator {

    private static final int BULK_QUANTITY_THRESHOLD = 10;
    private static final int HIGH_VALUE_ORDER_THRESHOLD = 1000;
    private static final int SCALE = 2;

    private static final BigDecimal BULK_DISCOUNT = new BigDecimal("0.95");
    private static final BigDecimal VIP_DISCOUNT = new BigDecimal("0.90");
    private static final BigDecimal WHOLESALE_DISCOUNT = new BigDecimal("0.85");
    private static final BigDecimal PERCENTAGE_COUPON_DISCOUNT = new BigDecimal("0.80");
    private static final BigDecimal HIGH_VALUE_ORDER_DISCOUNT = new BigDecimal("0.98");

    private static final BigDecimal FIXED_COUPON_DISCOUNT = BigDecimal.TEN;
    private static final BigDecimal ZERO = BigDecimal.ZERO;
    private static final BigDecimal HIGH_VALUE_THRESHOLD =
            BigDecimal.valueOf(HIGH_VALUE_ORDER_THRESHOLD);

    private static final String VIP_CUSTOMER = "vip";
    private static final String WHOLESALE_CUSTOMER = "wholesale";
    private static final String FIXED_COUPON = "SAVE10";
    private static final String PERCENTAGE_COUPON = "SAVE20PERCENT";

    public record LineItem(BigDecimal price, int quantity) {
    }

    public BigDecimal calculateOrderTotal(
            List<LineItem> items,
            String customerType,
            String couponCode) {

        BigDecimal total = calculateBaseTotal(items);
        total = applyCustomerDiscount(total, customerType);
        total = applyCoupon(total, couponCode);
        total = applyMinimumPrice(total);
        total = applyHighValueDiscount(total);

        return total.setScale(SCALE, RoundingMode.HALF_UP);
    }

    private BigDecimal calculateBaseTotal(List<LineItem> items) {
        BigDecimal total = ZERO;

        for (LineItem item : items) {
            BigDecimal lineTotal = item.price()
                    .multiply(BigDecimal.valueOf(item.quantity()));

            if (item.quantity() > BULK_QUANTITY_THRESHOLD) {
                lineTotal = lineTotal.multiply(BULK_DISCOUNT);
            }

            total = total.add(lineTotal);
        }

        return total;
    }

    private BigDecimal applyCustomerDiscount(
            BigDecimal total,
            String customerType) {

        if (VIP_CUSTOMER.equals(customerType)) {
            return total.multiply(VIP_DISCOUNT);
        }

        if (WHOLESALE_CUSTOMER.equals(customerType)) {
            return total.multiply(WHOLESALE_DISCOUNT);
        }

        return total;
    }

    private BigDecimal applyCoupon(BigDecimal total, String couponCode) {
        if (FIXED_COUPON.equals(couponCode)) {
            return total.subtract(FIXED_COUPON_DISCOUNT);
        }

        if (PERCENTAGE_COUPON.equals(couponCode)) {
            return total.multiply(PERCENTAGE_COUPON_DISCOUNT);
        }

        return total;
    }

    private BigDecimal applyMinimumPrice(BigDecimal total) {
        return total.compareTo(ZERO) < 0 ? ZERO : total;
    }

    private BigDecimal applyHighValueDiscount(BigDecimal total) {
        if (total.compareTo(HIGH_VALUE_THRESHOLD) > 0) {
            return total.multiply(HIGH_VALUE_ORDER_DISCOUNT);
        }

        return total;
    }
}
