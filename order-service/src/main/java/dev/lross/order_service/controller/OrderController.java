package dev.lross.order_service.controller;

import dev.lross.order_service.domain.OrderCategory;
import dev.lross.order_service.dto.OrderCreateDto;
import dev.lross.order_service.dto.OrderListResponseDto; // Clean import added
import dev.lross.order_service.dto.OrderPatchDto;
import dev.lross.order_service.dto.OrderResponseDto;
import dev.lross.order_service.service.OrderService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/customer-orders")
public class OrderController {

    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @PostMapping
    public ResponseEntity<OrderResponseDto> createOrder(
            @Valid @RequestBody OrderCreateDto createDto,
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey) {
        
        OrderResponseDto response = orderService.createOrder(createDto, idempotencyKey);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping
    public ResponseEntity<OrderListResponseDto> getAllOrders(
            @RequestParam(value = "category", required = false) OrderCategory category,
            @RequestParam(value = "limit", required = false) Integer limit,
            @RequestParam(value = "offset", required = false) Integer offset) {

        OrderListResponseDto response = orderService.getAllOrders(category, limit, offset);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/{id}")
    public ResponseEntity<OrderResponseDto> getOrderById(@PathVariable UUID id) {
        OrderResponseDto response = orderService.getOrderById(id);
        return ResponseEntity.ok(response);
    }

    @PatchMapping("/{id}")
    public ResponseEntity<OrderResponseDto> patchOrder(
            @PathVariable UUID id,
            @RequestBody OrderPatchDto patchDto) {
        
        OrderResponseDto response = orderService.patchOrder(id, patchDto);
        return ResponseEntity.ok(response);
    }
}