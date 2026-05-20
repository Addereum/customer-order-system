package dev.lross.order_service.dto;

import dev.lross.order_service.domain.PaymentType;
import jakarta.validation.constraints.NotNull;

public record PaymentMethodDto(
    @NotNull(message = "Payment type is required")
    PaymentType type,

    String iban
) {}
