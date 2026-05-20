package dev.lross.order_service.repository;

import dev.lross.order_service.domain.OrderEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface OrderRepository extends JpaRepository<OrderEntity, UUID> {

    @Query(value = "SELECT * FROM orders WHERE (:category IS NULL OR category = :category) " +
                   "ORDER BY created_at DESC LIMIT :limit OFFSET :offset", 
           nativeQuery = true)
    List<OrderEntity> findWithFilterAndPaging(
            @Param("category") String category, 
            @Param("limit") int limit, 
            @Param("offset") int offset
    );

    @Query(value = "SELECT COUNT(*) FROM orders WHERE (:category IS NULL OR category = :category)", 
           nativeQuery = true)
    long countWithFilter(@Param("category") String category);
}