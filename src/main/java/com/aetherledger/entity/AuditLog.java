package com.aetherledger.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "audit_logs")
public class AuditLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    @Column(nullable = false)
    public Long requestId;

    @Column(nullable = false)
    public Long performedBy;

    @Column(nullable = false)
    public String action;

    @Column(length = 2000)
    public String details;

    @Column(nullable = false)
    public LocalDateTime timestamp = LocalDateTime.now();
}