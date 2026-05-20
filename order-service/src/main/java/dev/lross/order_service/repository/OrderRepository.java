package dev.lross.order_service.repository;

import dev.lross.order_service.domain.OrderEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.UUID;

public interface OrderRepository extends JpaRepository<OrderEntity, UUID> {


    
}
