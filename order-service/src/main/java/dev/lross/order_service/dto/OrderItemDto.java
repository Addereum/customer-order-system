package dev.lross.order_service.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record OrderItemDto(
    @NotBlank(message = "Product Offering ID darf nicht leer sein")
    String productOfferingId,

    @NotNull(message = "Menge muss angegeben werden")
    @Min(value = 1, message = "Menge muss mindestens 1 sein")
    Integer quantity // Jetzt typsicher für Zahlen!
) {}