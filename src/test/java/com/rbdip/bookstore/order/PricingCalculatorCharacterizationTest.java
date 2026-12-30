package com.rbdip.bookstore.order;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;

class PricingCalculatorCharacterizationTest {

    private final PricingCalculator calculator = new PricingCalculator();

    @Test
    void bulkDiscountStartsOnlyAboveTenItems() {
        assertTotal("100.00", "10.00", 10, "regular", null);
        assertTotal("104.50", "10.00", 11, "regular", null);
    }

    @Test
    void appliesVipDiscount() {
        assertTotal("90.00", "100.00", 1, "vip", null);
    }

    @Test
    void appliesWholesaleDiscount() {
        assertTotal("85.00", "100.00", 1, "wholesale", null);
    }

    @Test
    void doesNotDiscountRegularOrUnknownCustomerType() {
        assertTotal("100.00", "100.00", 1, "regular", null);
        assertTotal("100.00", "100.00", 1, "unknown", null);
        assertTotal("100.00", "100.00", 1, null, null);
    }

    @Test
    void appliesFixedCoupon() {
        assertTotal("90.00", "100.00", 1, "regular", "SAVE10");
    }

    @Test
    void appliesPercentageCoupon() {
        assertTotal("80.00", "100.00", 1, "regular", "SAVE20PERCENT");
    }

    @Test
    void ignoresUnknownCoupon() {
        assertTotal("100.00", "100.00", 1, "regular", "INVALID");
    }

    @Test
    void fixedCouponCannotMakeTotalNegative() {
        assertTotal("0.00", "5.00", 1, "regular", "SAVE10");
    }

    @Test
    void highValueDiscountStartsOnlyAboveOneThousand() {
        assertTotal("1000.00", "1000.00", 1, "regular", null);
        assertTotal("980.98", "1001.00", 1, "regular", null);
    }

    @Test
    void roundsHalfUpToTwoDecimalPlaces() {
        assertTotal("1.01", "1.005", 1, "regular", null);
        assertTotal("1.00", "1.004", 1, "regular", null);
    }

    @Test
    void appliesDiscountsInExpectedOrder() {
        // 12 * 100 = 1200
        // bulk: 1200 * 0.95 = 1140
        // VIP: 1140 * 0.90 = 1026
        // coupon: 1026 - 10 = 1016
        // high-value: 1016 * 0.98 = 995.68
        assertTotal("995.68", "100.00", 12, "vip", "SAVE10");
    }

    @Test
    void emptyOrderHasZeroTotal() {
        BigDecimal total = calculator.calculateOrderTotal(
                List.of(), "regular", null);

        assertThat(total).isEqualByComparingTo("0.00");
    }

    private void assertTotal(
            String expected,
            String price,
            int quantity,
            String customerType,
            String couponCode) {

        BigDecimal total = calculator.calculateOrderTotal(
                List.of(new PricingCalculator.LineItem(
                        new BigDecimal(price), quantity)),
                customerType,
                couponCode);

        assertThat(total).isEqualByComparingTo(expected);
    }
}
