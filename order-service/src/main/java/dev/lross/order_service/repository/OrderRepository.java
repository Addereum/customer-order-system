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

    // Ein natives Query für PostgreSQL, um LIMIT und OFFSET sauber zu nutzen.
    // Wenn :category null ist, sorgt der COALESCE-Trick dafür, dass der Filter ignoriert wird.
    @Query(value = "SELECT * FROM orders WHERE (:category IS NULL OR category = :category) " +
                   "ORDER BY created_at DESC LIMIT :limit OFFSET :offset", 
           nativeQuery = true)
    List<OrderEntity> findWithFilterAndPaging(
            @Param("category") String category, 
            @Param("limit") int limit, 
            @Param("offset") int offset
    );
}