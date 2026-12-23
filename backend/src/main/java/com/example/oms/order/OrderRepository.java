package com.example.oms.order;

import jakarta.persistence.LockModeType;
import java.math.BigDecimal;
import java.util.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

public interface OrderRepository extends JpaRepository<Order, Long> {
    List<Order> findByCustomerOrderByIdDesc(String customer);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select o from Order o where o.id = :id")
    Optional<Order> lockById(@Param("id") Long id);

    @Query("select coalesce(sum(o.total), 0) from Order o where o.status in :statuses")
    BigDecimal revenue(@Param("statuses") Collection<Order.Status> statuses);
}
