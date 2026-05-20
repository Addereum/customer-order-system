package dev.lross.order_service.service;

import dev.lross.order_service.domain.*;
import dev.lross.order_service.dto.OrderCreateDto;
import dev.lross.order_service.dto.OrderResponseDto;
import dev.lross.order_service.repository.OrderRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.UUID;

@Service
public class OrderService {

    private final OrderRepository orderRepository;

    public OrderService(OrderRepository orderRepository) {
        this.orderRepository = orderRepository;
    }

    @Transactional
    public OrderResponseDto createOrder(OrderCreateDto dto, String idempotencyKey) {
        if (dto.paymentMethod().type() == PaymentType.DIRECT_DEBIT && 
            (dto.paymentMethod().iban() == null || dto.paymentMethod().iban().isBlank())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "IBAN ist erforderlich für Lastschrift (DIRECT_DEBIT)");
        }

        OrderEntity entity = new OrderEntity();
        entity.setId(UUID.randomUUID()); // Server-assigned UUID
        entity.setState(OrderState.DRAFT);
        entity.setCategory(dto.category());
        entity.setCustomerId(dto.customer().id());
        entity.setSiteId(dto.site().id());

        PaymentMethod payment = new PaymentMethod(
                dto.paymentMethod().type(),
                dto.paymentMethod().type() == PaymentType.DIRECT_DEBIT ? dto.paymentMethod().iban() : null
        );
        entity.setPaymentMethod(payment);

        var items = dto.orderItems().stream()
                .map(i -> new OrderItem(i.productOfferingId(), i.quantity()))
                .toList();
        entity.setOrderItems(items);

        OrderEntity savedEntity = orderRepository.saveAndFlush(entity);

        return OrderResponseDto.fromEntity(savedEntity);
    }

    @Transactional(readOnly = true)
    public OrderResponseDto getOrderById(UUID id) {
        OrderEntity entity = orderRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Bestellung nicht gefunden"));
        return OrderResponseDto.fromEntity(entity);
    }
}