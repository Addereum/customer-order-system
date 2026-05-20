package dev.lross.order_service.service;

import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.server.ResponseStatusException;

import com.fasterxml.jackson.databind.ObjectMapper;

import dev.lross.order_service.domain.IdempotentRequest;
import dev.lross.order_service.domain.OrderCategory;
import dev.lross.order_service.domain.OrderEntity;
import dev.lross.order_service.domain.OrderItem;
import dev.lross.order_service.domain.OrderState;
import dev.lross.order_service.domain.PaymentMethod;
import dev.lross.order_service.domain.PaymentType;
import dev.lross.order_service.dto.OrderCreateDto;
import dev.lross.order_service.dto.OrderListResponseDto;
import dev.lross.order_service.dto.OrderPatchDto;
import dev.lross.order_service.dto.OrderResponseDto;
import dev.lross.order_service.repository.IdempotentRepository;
import dev.lross.order_service.repository.OrderRepository;
import reactor.core.publisher.Mono;

@Service
public class OrderService {

    private final OrderRepository orderRepository;
    private final WebClient catalogWebClient;
    private final IdempotentRepository idempotentRepository;
    private final ObjectMapper objectMapper;

    public OrderService(OrderRepository orderRepository, WebClient catalogWebClient, 
                        IdempotentRepository idempotentRepository, ObjectMapper objectMapper) {
        this.orderRepository = orderRepository;
        this.catalogWebClient = catalogWebClient;
        this.idempotentRepository = idempotentRepository;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public OrderResponseDto createOrder(OrderCreateDto dto, String idempotencyKey) {
        int currentPayloadHash = dto.hashCode();

        if (idempotencyKey != null && !idempotencyKey.isBlank()) {
            var existingRequest = idempotentRepository.findById(idempotencyKey);
            if (existingRequest.isPresent()) {
                IdempotentRequest cache = existingRequest.get();
                
                // Requirement check: same key + different payload = 409 Conflict
                if (cache.getRequestHash() != currentPayloadHash) {
                    throw new ResponseStatusException(HttpStatus.CONFLICT, 
                            "Idempotency conflict: A request with this key already exists with a different payload.");
                }
                
                try {
                    return objectMapper.readValue(cache.getResponseBody(), OrderResponseDto.class);
                } catch (Exception e) {
                    throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Failed to read idempotency cache", e);
                }
            }
        }

        if (dto.paymentMethod().type() == PaymentType.DIRECT_DEBIT && 
            (dto.paymentMethod().iban() == null || dto.paymentMethod().iban().isBlank())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "IBAN is required for DIRECT_DEBIT payment method");
        }

        dto.orderItems().forEach(item -> validateProductWithCatalog(item.productOfferingId()));

        OrderEntity entity = new OrderEntity();
        entity.setId(UUID.randomUUID());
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
        OrderResponseDto responseDto = OrderResponseDto.fromEntity(savedEntity);

        if (idempotencyKey != null && !idempotencyKey.isBlank()) {
            try {
                String jsonResponse = objectMapper.writeValueAsString(responseDto);
                idempotentRepository.save(new IdempotentRequest(idempotencyKey, currentPayloadHash, jsonResponse));
            } catch (Exception e) {
                throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Failed to write idempotency cache", e);
            }
        }

        return responseDto;
    }

    @Transactional(readOnly = true)
    public OrderListResponseDto getAllOrders(OrderCategory category, Integer limit, Integer offset) {
        int resolvedLimit = (limit != null) ? limit : 20;
        int resolvedOffset = (offset != null) ? offset : 0;
        
        String categoryStr = (category != null) ? category.name() : null;

        long total = orderRepository.countWithFilter(categoryStr);
        List<OrderEntity> entities = orderRepository.findWithFilterAndPaging(categoryStr, resolvedLimit, resolvedOffset);

        List<OrderResponseDto> dtos = entities.stream()
                .map(OrderResponseDto::fromEntity)
                .toList();

        return new OrderListResponseDto(dtos, total, resolvedLimit, resolvedOffset);
    }

    @Transactional
    public OrderResponseDto patchOrder(UUID id, OrderPatchDto patchDto) {
        OrderEntity entity = orderRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found"));

        if (entity.getState() == OrderState.CONFIRMED) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Order is already CONFIRMED and frozen");
        }

        if (entity.getState() == OrderState.SUBMITTED) {
            if (patchDto.orderItems() != null || patchDto.paymentMethod() != null) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Content frozen: Only state transitions are allowed when SUBMITTED");
            }
        }

        if (patchDto.state() != null && patchDto.state() != entity.getState()) {
            validateStateTransition(entity.getState(), patchDto.state());
            entity.setState(patchDto.state());
        }

        if (patchDto.orderItems() != null) {
            patchDto.orderItems().forEach(item -> validateProductWithCatalog(item.productOfferingId()));
            
            var newItems = patchDto.orderItems().stream()
                    .map(i -> new OrderItem(i.productOfferingId(), i.quantity()))
                    .toList();
            entity.getOrderItems().clear();
            entity.getOrderItems().addAll(newItems);
        }

        if (patchDto.paymentMethod() != null) {
            if (patchDto.paymentMethod().type() == PaymentType.DIRECT_DEBIT && 
                (patchDto.paymentMethod().iban() == null || patchDto.paymentMethod().iban().isBlank())) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "IBAN is required for DIRECT_DEBIT payment method");
            }
            
            entity.getPaymentMethod().setType(patchDto.paymentMethod().type());
            entity.getPaymentMethod().setIban(
                patchDto.paymentMethod().type() == PaymentType.DIRECT_DEBIT ? patchDto.paymentMethod().iban() : null
            );
        }

        OrderEntity savedEntity = orderRepository.saveAndFlush(entity);
        return OrderResponseDto.fromEntity(savedEntity);
    }

    private void validateStateTransition(OrderState oldState, OrderState newState) {
        boolean isValid = switch (oldState) {
            case DRAFT -> newState == OrderState.PREVIEW;
            case PREVIEW -> newState == OrderState.DRAFT || newState == OrderState.SUBMITTED;
            case SUBMITTED -> newState == OrderState.CONFIRMED;
            case CONFIRMED -> false;
        };

        if (!isValid) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, 
                    "Invalid state transition from " + oldState + " to " + newState);
        }
    }

    private void validateProductWithCatalog(String productOfferingId) {
        try {
            catalogWebClient.get()
                    .uri("/product-offerings/{id}", productOfferingId)
                    .retrieve()
                    .onStatus(status -> status.equals(HttpStatus.NOT_FOUND), response -> 
                        Mono.error(new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid product offering ID: " + productOfferingId)))
                    .onStatus(status -> status.is5xxServerError(), response ->
                        Mono.error(new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Catalog service returned an internal error")))
                    .toBodilessEntity()
                    .block();
        } catch (ResponseStatusException e) {
            throw e;
        } catch (Exception e) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Catalog service is currently unavailable", e);
        }
    }

    @Transactional(readOnly = true)
    public OrderResponseDto getOrderById(UUID id) {
        OrderEntity entity = orderRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found"));
        return OrderResponseDto.fromEntity(entity);
    }
}