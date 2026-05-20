package dev.lross.catalog_service.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import dev.lross.catalog_service.domain.ProductOffering;

@Repository
public interface ProductOfferingRepository extends JpaRepository<ProductOffering, String> {
}
