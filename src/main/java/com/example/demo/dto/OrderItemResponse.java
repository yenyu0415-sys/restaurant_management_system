
package com.example.demo.dto;

import java.math.BigDecimal;

public class OrderItemResponse {

    private Long orderItemId;
    private String menuName;
    private Integer quantity;
    private Integer cancelledQuantity;
    private Integer remainingQuantity;
    private BigDecimal unitPrice;
    private BigDecimal subtotal;

    public OrderItemResponse(
            Long orderItemId,
            String menuName,
            Integer quantity,
            Integer cancelledQuantity,
            Integer remainingQuantity,
            BigDecimal unitPrice,
            BigDecimal subtotal) {

        this.orderItemId = orderItemId;
        this.menuName = menuName;
        this.quantity = quantity;
        this.cancelledQuantity = cancelledQuantity;
        this.remainingQuantity = remainingQuantity;
        this.unitPrice = unitPrice;
        this.subtotal = subtotal;
    }

    public Long getOrderItemId() {
        return orderItemId;
    }

    public String getMenuName() {
        return menuName;
    }

    public Integer getQuantity() {
        return quantity;
    }

    public Integer getCancelledQuantity() {
        return cancelledQuantity;
    }

    public Integer getRemainingQuantity() {
        return remainingQuantity;
    }

    public BigDecimal getUnitPrice() {
        return unitPrice;
    }

    public BigDecimal getSubtotal() {
        return subtotal;
    }
}
