package dev.lross.order_service.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.OffsetDateTime;
import org.hibernate.annotations.CreationTimestamp;

@Entity
@Table(name = "idempotent_requests")
public class IdempotentRequest {

    @Id
    private String key;

    @Column(columnDefinition = "TEXT", nullable = false)
    private String responseBody;

    @CreationTimestamp
    private OffsetDateTime createdAt;

    public IdempotentRequest() {}

    public IdempotentRequest(String key, String responseBody) {
        this.key = key;
        this.responseBody = responseBody;
    }

    public String getKey() { return key; }
    public void setKey(String key) { this.key = key; }

    public String getResponseBody() { return responseBody; }
    public void setResponseBody(String responseBody) { this.responseBody = responseBody; }

    public OffsetDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(OffsetDateTime createdAt) { this.createdAt = createdAt; }
}