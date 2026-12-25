package com.example.modern.subscriptions.repository;

import com.example.modern.subscriptions.domain.Subscription;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface SubscriptionRepository extends JpaRepository<Subscription, UUID> {

    Optional<Subscription> findById(UUID id);

    Page<Subscription> findByCustomerEmail(String email, Pageable pageable);

    List<Subscription> findByProductId(UUID productId);

    List<Subscription> findByStatus(Subscription.SubscriptionStatus status);

    long countByProductIdAndStatus(UUID productId, Subscription.SubscriptionStatus status);
}