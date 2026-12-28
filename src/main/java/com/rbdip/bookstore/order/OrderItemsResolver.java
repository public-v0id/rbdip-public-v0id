package com.rbdip.bookstore.order;

import com.rbdip.bookstore.product.Product;
import com.rbdip.bookstore.product.ProductRepository;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class OrderItemsResolver {

    private final ProductRepository productRepository;

    public OrderItemsResolver(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    public List<ResolvedItem> resolve(List<CreateOrderRequest.Item> items) {
        List<ResolvedItem> resolvedItems = new ArrayList<>();

        for (CreateOrderRequest.Item raw : items) {
            Product product = productRepository.findById(raw.productId())
                    .orElseThrow(() -> new IllegalArgumentException(
                            "product " + raw.productId() + " not found"));

            int quantity = raw.quantity() == null ? 1 : raw.quantity();
            if (quantity <= 0) {
                throw new IllegalArgumentException("quantity must be positive");
            }

            resolvedItems.add(new ResolvedItem(product, quantity));
        }

        return resolvedItems;
    }

    public record ResolvedItem(Product product, int quantity) {
    }
}
