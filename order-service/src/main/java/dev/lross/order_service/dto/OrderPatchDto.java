package dev.lross.order_service.dto;

import dev.lross.order_service.domain.OrderState;
import java.util.List;

public record OrderPatchDto(
    OrderState state,
    List<OrderItemDto> orderItems,
    PaymentMethodDto paymentMethod
) {}