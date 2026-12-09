package com.aetherledger.repository;

import com.aetherledger.entity.ServiceRequest;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ServiceRequestRepository
        extends JpaRepository<ServiceRequest, Long> {

    List<ServiceRequest> findByCreatedBy(Long userId);

    List<ServiceRequest> findByAssignedTo(Long userId);

    List<ServiceRequest> findByStatus(String status);

    List<ServiceRequest> findByPriority(String priority);

    List<ServiceRequest> findByTitleContainingIgnoreCase(
        String title
    );

    long countByStatus(String status);
}