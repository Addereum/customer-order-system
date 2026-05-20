package dev.lross.order_service.domain;

import jakarta.persistence.Embeddable;

@Embeddable
public class OrderItem {

    private String productOfferingId;
    private Integer quantity;

    public OrderItem() {}

    public OrderItem(String productOfferingId, Integer quantity) {
        this.productOfferingId = productOfferingId;
        this.quantity = quantity;
    }

    public String getProductOfferingId() { return productOfferingId; }
    public void setProductOfferingId(String productOfferingId) { this.productOfferingId = productOfferingId; }

    public Integer getQuantity() { return quantity; }
    public void setQuantity(Integer quantity) { this.quantity = quantity; }
}