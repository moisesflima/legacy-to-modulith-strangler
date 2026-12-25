package com.example.legacy.repository;

import com.example.legacy.domain.Product;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ProductRepository extends JpaRepository<Product, UUID> {

    Optional<Product> findBySku(String sku);

    Page<Product> findByCategoryIgnoreCase(String category, Pageable pageable);

    Page<Product> findByIsActiveTrue(Pageable pageable);

    @Query("SELECT p FROM Product p WHERE p.isActive = true AND (:category IS NULL OR LOWER(p.category) = LOWER(:category))")
    Page<Product> findActiveByCategory(@Param("category") String category, Pageable pageable);

    List<Product> findByIsActiveTrueOrderByNameAsc();

    boolean existsBySku(String sku);
}