package com.example.oms;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.example.oms.order.*;
import com.example.oms.payment.*;
import com.example.oms.product.*;
import java.math.BigDecimal;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

class OrderServiceTest {
    OrderRepository orders = mock(OrderRepository.class);
    ProductRepository products = mock(ProductRepository.class);
    OrderService service = new OrderService(orders, products, mock(PaymentGateway.class));

    @Test void rejectsOrderWhenStockIsShort() {
        var p = new Product();
        p.setId(1L); p.setName("Desk"); p.setPrice(BigDecimal.TEN);
        when(products.findById(1L)).thenReturn(Optional.of(p));
        when(products.adjustStock(1L, -5)).thenReturn(0);

        assertThrows(ResponseStatusException.class, () -> service.place("a@b.com", Map.of(1L, 5)));
        verify(orders, never()).save(any());
    }

    @Test void simulatorDeclinesBadCard() {
        var gateway = new SandboxGateway("");
        assertThrows(ResponseStatusException.class,
            () -> gateway.charge(1L, BigDecimal.TEN, "pm_card_chargeDeclined"));
    }

    @Test void liveKeysAreRefused() {
        assertThrows(IllegalStateException.class, () -> new SandboxGateway("sk_live_x"));
    }
}
