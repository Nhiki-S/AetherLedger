package com.aetherledger.repository;

import com.aetherledger.entity.AuditLog;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface AuditLogRepository
        extends JpaRepository<AuditLog, Long> {

    List<AuditLog> findByRequestIdOrderByTimestampDesc(
        Long requestId
    );
}