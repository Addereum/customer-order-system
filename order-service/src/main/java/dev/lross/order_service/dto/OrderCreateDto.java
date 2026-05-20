package dev.lross.order_service.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.util.List;

import dev.lross.order_service.domain.OrderCategory;


public record OrderCreateDto(
    @NotNull(message = "Category (B2B/B2C) is required")
    OrderCategory category,

    @NotNull(message = "Customer-Informations are required")
    @Valid
    CustomerDto customer,

    @NotNull(message = "Site-Informations are required")
    @Valid
    SiteDto site,

    @NotEmpty(message = "The order must contain at least one item")
    @Valid
    List<OrderItemDto> orderItems,

    @NotNull(message = "Payment-Method is required")
    @Valid
    PaymentMethodDto paymentMethod
){}
