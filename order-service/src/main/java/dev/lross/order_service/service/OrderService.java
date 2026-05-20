package dev.lross.order_service.service;

import dev.lross.order_service.domain.*;
import dev.lross.order_service.dto.OrderCreateDto;
import dev.lross.order_service.dto.OrderPatchDto;
import dev.lross.order_service.dto.OrderResponseDto;
import dev.lross.order_service.repository.OrderRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.UUID;

@Service
public class OrderService {

    private final OrderRepository orderRepository;
    private final WebClient catalogWebClient;

    public OrderService(OrderRepository orderRepository, WebClient catalogWebClient) {
        this.orderRepository = orderRepository;
        this.catalogWebClient = catalogWebClient;
    }

    @Transactional
    public OrderResponseDto createOrder(OrderCreateDto dto, String idempotencyKey) {
        if (dto.paymentMethod().type() == PaymentType.DIRECT_DEBIT && 
            (dto.paymentMethod().iban() == null || dto.paymentMethod().iban().isBlank())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "IBAN ist erforderlich für Lastschrift (DIRECT_DEBIT)");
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
        return OrderResponseDto.fromEntity(savedEntity);
    }

    // NEU: Holt die Bestellungen passend zu den Query-Parametern aus der DB
    @Transactional(readOnly = true)
    public List<OrderResponseDto> getAllOrders(OrderCategory category, Integer limit, Integer offset) {
        int resolvedLimit = (limit != null) ? limit : 10;
        int resolvedOffset = (offset != null) ? offset : 0;
        
        String categoryStr = (category != null) ? category.name() : null;

        List<OrderEntity> entities = orderRepository.findWithFilterAndPaging(categoryStr, resolvedLimit, resolvedOffset);

        return entities.stream()
                .map(OrderResponseDto::fromEntity)
                .toList();
    }

    @Transactional
    public OrderResponseDto patchOrder(UUID id, OrderPatchDto patchDto) {
        OrderEntity entity = orderRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Bestellung nicht gefunden"));

        if (entity.getState() == OrderState.CONFIRMED) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Bestellung ist bereits CONFIRMED und eingefroren.");
        }

        if (entity.getState() == OrderState.SUBMITTED) {
            if (patchDto.orderItems() != null || patchDto.paymentMethod() != null) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Inhalt eingefroren: Wenn SUBMITTED, darf nur noch der Status geändert werden.");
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
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "IBAN ist erforderlich für Lastschrift (DIRECT_DEBIT)");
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
                    "Ungültiger Statusübergang von " + oldState + " zu " + newState);
        }
    }

    private void validateProductWithCatalog(String productOfferingId) {
        try {
            catalogWebClient.get()
                    .uri("/product-offerings/{id}", productOfferingId)
                    .retrieve()
                    .onStatus(status -> status.equals(HttpStatus.NOT_FOUND), response -> 
                        Mono.error(new ResponseStatusException(HttpStatus.BAD_REQUEST, "Ungültige Produkt-ID: " + productOfferingId)))
                    .onStatus(status -> status.is5xxServerError(), response ->
                        Mono.error(new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Katalog-Service meldet internen Fehler")))
                    .toBodilessEntity()
                    .block();
        } catch (ResponseStatusException e) {
            throw e;
        } catch (Exception e) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Katalog-Service ist aktuell nicht erreichbar", e);
        }
    }

    @Transactional(readOnly = true)
    public OrderResponseDto getOrderById(UUID id) {
        OrderEntity entity = orderRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Bestellung nicht gefunden"));
        return OrderResponseDto.fromEntity(entity);
    }
}