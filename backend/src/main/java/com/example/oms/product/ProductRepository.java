package com.example.oms.product;

import java.util.List;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

public interface ProductRepository extends JpaRepository<Product, Long> {
    List<Product> findByActiveTrueOrderByName();
    List<Product> findByActiveTrueAndStockLessThan(int threshold);

    /** Atomic stock change. Returns 0 if it would make stock negative. */
    @Modifying
    @Query("update Product p set p.stock = p.stock + :delta where p.id = :id and p.stock + :delta >= 0")
    int adjustStock(@Param("id") Long id, @Param("delta") int delta);
}
