package dev.lross.order_service.dto;

import java.util.List;

public record OrderListResponseDto(
    List<OrderResponseDto> items,
    long total,
    int limit,
    int offset
) {}