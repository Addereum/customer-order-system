package dev.lross.order_service.dto;

import jakarta.validation.constraints.NotBlank;

public record CustomerDto(
    @NotBlank(message = "Customer ID is required")
    String id
){}
