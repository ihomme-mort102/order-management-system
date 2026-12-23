package com.example.oms.product;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController @RequestMapping("/api") @RequiredArgsConstructor
public class ProductController {
    public record NewProduct(@NotBlank String name, @NotNull @DecimalMin("0.50") @Digits(integer = 8, fraction = 2) BigDecimal price,
                             @Min(0) int stock) {}
    public record StockChange(int delta) {}

    private final ProductRepository repo;

    @GetMapping("/products")
    public List<Product> list() { return repo.findByActiveTrueOrderByName(); }

    @GetMapping("/products/{id}")
    public Product get(@PathVariable Long id) {
        return repo.findById(id).filter(Product::isActive)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found"));
    }

    @PostMapping("/admin/products") @ResponseStatus(HttpStatus.CREATED)
    public Product create(@Valid @RequestBody NewProduct in) {
        var p = new Product();
        p.setName(in.name()); p.setPrice(in.price()); p.setStock(in.stock());
        return repo.save(p);
    }

    /** Updates name and price. Stock changes go through the inventory endpoint. */
    @PutMapping("/admin/products/{id}") @Transactional
    public Product update(@PathVariable Long id, @Valid @RequestBody NewProduct in) {
        var p = get(id);
        p.setName(in.name()); p.setPrice(in.price());
        return p;
    }

    @PatchMapping("/admin/products/{id}/inventory") @Transactional
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void inventory(@PathVariable Long id, @RequestBody StockChange change) {
        if (repo.adjustStock(id, change.delta()) == 0)
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Unknown product or stock would go negative");
    }

    @DeleteMapping("/admin/products/{id}") @Transactional
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) { get(id).setActive(false); }
}
