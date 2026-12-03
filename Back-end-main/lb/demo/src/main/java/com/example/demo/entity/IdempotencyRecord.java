package com.example.demo.entity;

import com.example.demo.audit.AuditableEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(
    name = "idempotency_records",
    uniqueConstraints = @UniqueConstraint(columnNames = {"idempotency_key", "username"})
)
@Getter
@Setter
@NoArgsConstructor
public class IdempotencyRecord extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "idempotency_key", nullable = false, length = 128)
    private String idempotencyKey;

    @Column(name = "username", nullable = false, length = 128)
    private String username;

    @Column(name = "http_status", nullable = false)
    private int httpStatus;

    @Column(name = "response_body", nullable = false, length = 4000)
    private String responseBody;

    public IdempotencyRecord(String idempotencyKey, String username, int httpStatus, String responseBody) {
        this.idempotencyKey = idempotencyKey;
        this.username = username;
        this.httpStatus = httpStatus;
        this.responseBody = responseBody;
    }
}