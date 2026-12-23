package com.example.oms.order;

import com.example.oms.payment.PaymentGateway;
import com.example.oms.product.ProductRepository;
import java.math.BigDecimal;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service @RequiredArgsConstructor
public class OrderService {
    private final OrderRepository orders;
    private final ProductRepository products;
    private final PaymentGateway gateway;

    /** All-or-nothing: if any line lacks stock, earlier reservations roll back. */
    @Transactional
    public Order place(String customer, Map<Long, Integer> lines) {
        var order = new Order();
        order.setCustomer(customer);
        var total = BigDecimal.ZERO;
        // sorted ids give a consistent row-lock order, which avoids deadlocks
        for (var line : new TreeMap<>(lines).entrySet()) {
            var p = products.findById(line.getKey()).filter(x -> x.isActive())
                .orElseThrow(() -> error(HttpStatus.NOT_FOUND, "Product not found"));
            int qty = line.getValue();
            if (qty < 1) throw error(HttpStatus.BAD_REQUEST, "Quantity must be at least 1");
            if (products.adjustStock(p.getId(), -qty) == 0)
                throw error(HttpStatus.CONFLICT, "Not enough stock for " + p.getName());
            order.getItems().add(new Order.Item(p.getId(), p.getName(), p.getPrice(), qty));
            total = total.add(p.getPrice().multiply(BigDecimal.valueOf(qty)));
        }
        order.setTotal(total);
        return orders.save(order);
    }

    @Transactional
    public Order pay(Long id, String customer, String paymentMethod) {
        var order = owned(id, customer);
        require(order, Order.Status.CREATED);
        order.setPaymentRef(gateway.charge(order.getId(), order.getTotal(), paymentMethod));
        order.setStatus(Order.Status.PAID);
        return order;
    }

    @Transactional
    public Order cancel(Long id, String customer) {
        var order = owned(id, customer);
        require(order, Order.Status.CREATED);
        order.getItems().forEach(i -> products.adjustStock(i.productId(), i.quantity()));
        order.setStatus(Order.Status.CANCELLED);
        return order;
    }

    @Transactional
    public Order ship(Long id) {
        var order = orders.lockById(id).orElseThrow(() -> error(HttpStatus.NOT_FOUND, "Order not found"));
        require(order, Order.Status.PAID);
        order.setStatus(Order.Status.SHIPPED);
        return order;
    }

    private Order owned(Long id, String customer) {
        return orders.lockById(id).filter(o -> o.getCustomer().equals(customer))
            .orElseThrow(() -> error(HttpStatus.NOT_FOUND, "Order not found"));
    }
    private void require(Order o, Order.Status status) {
        if (o.getStatus() != status) throw error(HttpStatus.CONFLICT, "Order is " + o.getStatus());
    }
    private static ResponseStatusException error(HttpStatus s, String message) { return new ResponseStatusException(s, message); }
}
