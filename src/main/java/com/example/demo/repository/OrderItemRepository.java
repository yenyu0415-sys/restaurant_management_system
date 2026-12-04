
package com.example.demo.repository;

import com.example.demo.entity.OrderItem;
import com.example.demo.entity.OrderStatus;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;

public interface OrderItemRepository
        extends JpaRepository<OrderItem, Long> {

    @Query("""
        SELECT COALESCE(
            SUM(
                oi.unitPrice *
                (oi.quantity - COALESCE(oi.cancelledQuantity, 0))
            ), 0
        )
        FROM OrderItem oi
        WHERE oi.order.diningSession.sessionId = :sessionId
        AND oi.order.status <> :cancelledStatus
    """)
    BigDecimal calculateTotalAmount(
            @Param("sessionId") Long sessionId,
            @Param("cancelledStatus") OrderStatus cancelledStatus
    );

    List<OrderItem> findByOrder_OrderId(Long orderId);

    // 해당 메뉴가 과거 주문에 사용되었는지 확인
    boolean existsByMenu_Id(Long menuId);
}
