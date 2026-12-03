package com.soleva.backend.repository;

import com.soleva.backend.entity.Product;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@Repository
public interface ProductRepository extends JpaRepository<Product, Long> {

    Optional<Product> findBySlug(String slug);
    Optional<Product> findBySku(String sku);
    boolean existsBySku(String sku);

    @Query("SELECT p FROM Product p WHERE p.active = true AND p.featured = true ORDER BY p.soldCount DESC")
    List<Product> findFeaturedProducts(Pageable pageable);

    @Query("SELECT p FROM Product p WHERE p.active = true AND p.bestSeller = true ORDER BY p.soldCount DESC")
    List<Product> findBestSellers(Pageable pageable);

    @Query("SELECT p FROM Product p WHERE p.active = true AND p.newArrival = true ORDER BY p.createdAt DESC")
    List<Product> findNewArrivals(Pageable pageable);

    @Query("SELECT p FROM Product p WHERE p.active = true ORDER BY p.soldCount DESC")
    List<Product> findTrending(Pageable pageable);

    @Query("SELECT p FROM Product p WHERE p.active = true AND p.category.id = :categoryId ORDER BY p.soldCount DESC")
    List<Product> findByCategoryId(@Param("categoryId") Long categoryId, Pageable pageable);

    @Query("SELECT p FROM Product p LEFT JOIN p.variants v WHERE p.active = true AND " +
           "(:search IS NULL OR LOWER(p.name) LIKE LOWER(CONCAT('%', :search, '%')) OR LOWER(p.brand) LIKE LOWER(CONCAT('%', :search, '%'))) AND " +
           "(:categoryId IS NULL OR p.category.id = :categoryId) AND " +
           "(:gender IS NULL OR LOWER(p.gender) = LOWER(:gender)) AND " +
           "(:brand IS NULL OR LOWER(p.brand) = LOWER(:brand)) AND " +
           "(:minPrice IS NULL OR COALESCE(p.discountedPrice, p.price) >= :minPrice) AND " +
           "(:maxPrice IS NULL OR COALESCE(p.discountedPrice, p.price) <= :maxPrice)")
    Page<Product> findWithFilters(
        @Param("search") String search,
        @Param("categoryId") Long categoryId,
        @Param("gender") String gender,
        @Param("brand") String brand,
        @Param("minPrice") BigDecimal minPrice,
        @Param("maxPrice") BigDecimal maxPrice,
        Pageable pageable);

    @Query("SELECT DISTINCT p.brand FROM Product p WHERE p.active = true AND p.brand IS NOT NULL ORDER BY p.brand")
    List<String> findAllBrands();

    @Query("SELECT COUNT(p) FROM Product p")
    long countTotalProducts();

    @Query("SELECT COUNT(p) FROM Product p WHERE p.active = true")
    long countActiveProducts();

    @Query("SELECT p FROM Product p ORDER BY p.soldCount DESC")
    List<Product> findBestSellingProducts(Pageable pageable);

    @Query("SELECT SUM(v.stockQuantity) FROM ProductVariant v")
    Long getTotalStockUnits();

    @Query("SELECT COUNT(DISTINCT v.product) FROM ProductVariant v WHERE v.stockQuantity = 0")
    long countOutOfStockProducts();

    @Query("SELECT COUNT(DISTINCT v.product) FROM ProductVariant v WHERE v.stockQuantity > 0 AND v.stockQuantity <= :threshold")
    long countLowStockProducts(@Param("threshold") int threshold);
}
