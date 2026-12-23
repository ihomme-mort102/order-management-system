package com.example.oms.order;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;
import lombok.*;

@Entity @Table(name = "orders") @Getter @Setter @NoArgsConstructor
public class Order {
    public enum Status { CREATED, PAID, SHIPPED, CANCELLED }

    @Embeddable
    public record Item(Long productId, String name, BigDecimal price, int quantity) {}

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    private String customer;
    @Enumerated(EnumType.STRING) @Column(length = 20) private Status status = Status.CREATED;
    private BigDecimal total;
    private String paymentRef;
    private Instant createdAt = Instant.now();
    @ElementCollection(fetch = FetchType.EAGER) private List<Item> items = new ArrayList<>();
}
