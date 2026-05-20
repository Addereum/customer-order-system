package dev.lross.order_service.dto;

import dev.lross.order_service.domain.OrderCategory;
import dev.lross.order_service.domain.OrderEntity;
import dev.lross.order_service.domain.OrderState;
import dev.lross.order_service.domain.PaymentType;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

public record OrderResponseDto(
    UUID id,
    OrderState state,
    OrderCategory category,
    CustomerResponse customer,
    SiteResponse site,
    List<OrderItemResponse> orderItems,
    PaymentMethodResponse paymentMethod,
    OffsetDateTime createdAt,
    OffsetDateTime updatedAt
) {
    // Helper-Records for nested JSON-Strukturen
    public record CustomerResponse(String id) {}
    public record SiteResponse(String id) {}
    public record OrderItemResponse(String productOfferingId, Integer quantity) {}
    public record PaymentMethodResponse(PaymentType type, String iban) {}

    // Static factory method to convert from OrderEntity to OrderResponseDto
    public static OrderResponseDto fromEntity(OrderEntity entity) {
        var items = entity.getOrderItems().stream()
                .map(i -> new OrderItemResponse(i.getProductOfferingId(), i.getQuantity()))
                .toList();

        return new OrderResponseDto(
                entity.getId(),
                entity.getState(),
                entity.getCategory(),
                new CustomerResponse(entity.getCustomerId()),
                new SiteResponse(entity.getSiteId()),
                items,
                new PaymentMethodResponse(
                        entity.getPaymentMethod().getType(),
                        entity.getPaymentMethod().getIban()
                ),
                entity.getCreatedAt(),
                entity.getUpdatedAt()
        );
    }
}