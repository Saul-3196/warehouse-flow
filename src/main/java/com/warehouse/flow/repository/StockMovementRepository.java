package com.warehouse.flow.repository;

import com.warehouse.flow.entity.StockMovement;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface StockMovementRepository extends JpaRepository<StockMovement, Long> {

    List<StockMovement> findByItemIdOrderByCreatedAtDesc(Long itemId);

    List<StockMovement> findByItemSkuOrderByCreatedAtDesc(String sku);

    List<StockMovement> findTop50ByOrderByCreatedAtDesc();
}