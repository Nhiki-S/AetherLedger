package com.aetherledger.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "service_requests")
public class ServiceRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    @Column(nullable = false)
    public String title;

    @Column(nullable = false, length = 2000)
    public String description;

    @Column(nullable = false)
    public String category;

    @Column(nullable = false)
    public String priority = "MEDIUM";

    @Column(nullable = false)
    public String status = "OPEN";

    @Column(nullable = false)
    public Long createdBy;

    public Long assignedTo;

    @Column(nullable = false)
    public LocalDateTime createdAt = LocalDateTime.now();

    @Column(nullable = false)
    public LocalDateTime updatedAt = LocalDateTime.now();

    @Version
    public Long version;

    @PreUpdate
    public void updateTimestamp() {
        updatedAt = LocalDateTime.now();
    }
}