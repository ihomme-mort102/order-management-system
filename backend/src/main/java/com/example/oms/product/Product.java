package com.example.oms.product;

import jakarta.persistence.*;
import java.math.BigDecimal;
import lombok.*;
import org.hibernate.annotations.DynamicUpdate;

@Entity @Getter @Setter @NoArgsConstructor
@DynamicUpdate // editing name or price must not overwrite stock changed by a concurrent order
public class Product {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    private String name;
    private BigDecimal price;
    private int stock;
    private boolean active = true;
}
