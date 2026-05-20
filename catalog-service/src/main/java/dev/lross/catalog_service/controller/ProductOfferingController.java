package dev.lross.catalog_service.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import dev.lross.catalog_service.dto.ProductOfferingDto;
import dev.lross.catalog_service.repository.ProductOfferingRepository;

@RestController
@RequestMapping("/product-offerings")
public class ProductOfferingController {

    private final ProductOfferingRepository repository;

    public ProductOfferingController(ProductOfferingRepository repository) {
        this.repository = repository;
    }

    @GetMapping("/{id}")
    public ResponseEntity<ProductOfferingDto> getOfferingById(@PathVariable String id) {
        return repository.findById(id)
                .map(ProductOfferingDto::fromEntity)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }
}