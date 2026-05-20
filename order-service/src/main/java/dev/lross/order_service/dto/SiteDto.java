package dev.lross.order_service.dto;

import jakarta.validation.constraints.NotBlank;

public record SiteDto(
    @NotBlank(message = "Site ID is required")
    String id
) {}
