package dev.lross.catalog_service.dto;

import java.math.BigDecimal;

import dev.lross.catalog_service.domain.ProductOffering;

public record ProductOfferingDto(String id, String name, BigDecimal price) {
    
    // Kompakter Mapping-Konstruktor, um die Entität direkt in das DTO zu überführen
    public static ProductOfferingDto fromEntity(ProductOffering entity) {
        return new ProductOfferingDto(entity.getId(), entity.getName(), entity.getPrice());
    }
}