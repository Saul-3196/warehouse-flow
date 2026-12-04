package com.warehouse.flow.repository;

import com.warehouse.flow.entity.InventoryItem;
import com.warehouse.flow.model.enums.ItemCategory;
import com.warehouse.flow.model.enums.ItemSubcategory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface InventoryItemRepository extends JpaRepository<InventoryItem, Long> {

    @Query("SELECT i FROM InventoryItem i ORDER BY i.expirationDate ASC NULLS LAST, i.batchNumber ASC, i.id ASC")
    List<InventoryItem> findAllOrderedByFefo();

    List<InventoryItem> findBySkuOrderByExpirationDateAscBatchNumberAsc(String sku);

    boolean existsBySkuAndBatchNumberAndLocation(String sku, String batchNumber, String location);

    @Query("SELECT i FROM InventoryItem i WHERE LOWER(i.name) LIKE LOWER(CONCAT('%', :query, '%')) " +
            "OR LOWER(i.sku) LIKE LOWER(CONCAT('%', :query, '%')) " +
            "OR LOWER(i.batchNumber) LIKE LOWER(CONCAT('%', :query, '%')) " +
            "ORDER BY i.expirationDate ASC NULLS LAST, i.batchNumber ASC")
    List<InventoryItem> searchOrderedByFefo(@Param("query") String query);

    List<InventoryItem> findByCategoryOrderByExpirationDateAscBatchNumberAsc(ItemCategory category);

    List<InventoryItem> findBySubcategoryOrderByExpirationDateAscBatchNumberAsc(ItemSubcategory subcategory);
}