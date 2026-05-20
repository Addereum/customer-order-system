package dev.lross.order_service.repository;

import dev.lross.order_service.domain.IdempotentRequest;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface IdempotentRepository extends JpaRepository<IdempotentRequest, String> {
}