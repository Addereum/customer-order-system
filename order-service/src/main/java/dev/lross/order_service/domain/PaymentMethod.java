package dev.lross.order_service.domain;

import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;

@Embeddable
public class PaymentMethod {

    @Enumerated(EnumType.STRING)
    private PaymentType type;
    private String iban;

    public PaymentMethod() {}

    public PaymentMethod(PaymentType type, String iban) {
        this.type = type;
        this.iban = iban;
    }

    public PaymentType getType() { return type; }
    public void setType(PaymentType type) { this.type = type; }

    public String getIban() { return iban; }
    public void setIban(String iban) { this.iban = iban; }
}
