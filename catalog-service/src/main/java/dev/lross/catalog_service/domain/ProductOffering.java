package dev.lross.catalog_service.domain;

import java.math.BigDecimal;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "product_offerings")
public class ProductOffering {

    @Id
    private String id;
    private String name;
    private BigDecimal price;

    public ProductOffering() {}

    public ProductOffering(String id, String name, BigDecimal price) {
        this.id = id;
        this.name = name;
        this.price = price;
    }

    //Getter
    public String getId() { return id; }
    public String getName() { return name; }
    public BigDecimal getPrice() { return price; }

    //Setter
    public void setId(String id) { this.id = id; }
    public void setName(String name) { this.name = name; }
    public void setPrice(BigDecimal price) { this.price = price; }
}