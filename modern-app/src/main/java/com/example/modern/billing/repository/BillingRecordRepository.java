package com.example.modern.billing.repository;

import com.example.modern.billing.domain.BillingRecord;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface BillingRecordRepository extends JpaRepository<BillingRecord, UUID> {

    Optional<BillingRecord> findById(UUID id);

    List<BillingRecord> findBySubscriptionId(UUID subscriptionId);

    List<BillingRecord> findByStatus(BillingRecord.BillingStatus status);

    Page<BillingRecord> findByCustomerEmail(String email, Pageable pageable);
}