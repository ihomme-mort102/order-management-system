package com.example.oms.order;

import com.example.oms.product.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.security.Principal;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController @RequestMapping("/api") @RequiredArgsConstructor
public class OrderController {
    public record NewOrder(@NotEmpty Map<Long, @NotNull @Min(1) Integer> items) {}
    public record Payment(@NotBlank String paymentMethod) {}
    public record Dashboard(long orderCount, BigDecimal revenue, List<Product> lowStock, List<Order> orders) {}

    private final OrderService service;
    private final OrderRepository orders;
    private final ProductRepository products;

    @PostMapping("/orders") @ResponseStatus(HttpStatus.CREATED)
    public Order place(Principal me, @Valid @RequestBody NewOrder in) { return service.place(me.getName(), in.items()); }

    @GetMapping("/orders")
    public List<Order> mine(Principal me) { return orders.findByCustomerOrderByIdDesc(me.getName()); }

    @PostMapping("/orders/{id}/pay")
    public Order pay(Principal me, @PathVariable Long id, @Valid @RequestBody Payment p) {
        return service.pay(id, me.getName(), p.paymentMethod());
    }

    @PostMapping("/orders/{id}/cancel")
    public Order cancel(Principal me, @PathVariable Long id) { return service.cancel(id, me.getName()); }

    @PostMapping("/admin/orders/{id}/ship")
    public Order ship(@PathVariable Long id) { return service.ship(id); }

    @GetMapping("/admin/dashboard")
    public Dashboard dashboard() {
        return new Dashboard(orders.count(), orders.revenue(List.of(Order.Status.PAID, Order.Status.SHIPPED)),
            products.findByActiveTrueAndStockLessThan(10), orders.findAll(Sort.by(Sort.Direction.DESC, "id")));
    }
}
