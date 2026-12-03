package com.soleva.backend.repository;

import com.soleva.backend.entity.ProductVariant;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;

@Repository
public interface ProductVariantRepository extends JpaRepository<ProductVariant, Long> {

    List<ProductVariant> findByProductId(Long productId);

    Optional<ProductVariant> findByVariantSku(String variantSku);

    boolean existsByVariantSku(String variantSku);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT v FROM ProductVariant v WHERE v.id = :id")
    Optional<ProductVariant> findByIdForUpdate(@Param("id") Long id);

    @Query("SELECT DISTINCT v.size FROM ProductVariant v WHERE v.product.id = :productId AND v.stockQuantity > 0 ORDER BY v.size")
    List<String> findAvailableSizesByProductId(@Param("productId") Long productId);

    @Query("SELECT DISTINCT v.color FROM ProductVariant v WHERE v.product.id = :productId AND v.stockQuantity > 0 ORDER BY v.color")
    List<String> findAvailableColorsByProductId(@Param("productId") Long productId);

    @Query("SELECT v FROM ProductVariant v WHERE v.stockQuantity <= :threshold AND v.stockQuantity > 0")
    List<ProductVariant> findLowStockVariants(@Param("threshold") int threshold);

    @Query("SELECT v FROM ProductVariant v WHERE v.stockQuantity = 0")
    List<ProductVariant> findOutOfStockVariants();

    Optional<ProductVariant> findByProductIdAndSizeAndColor(Long productId, String size, String color);
}
