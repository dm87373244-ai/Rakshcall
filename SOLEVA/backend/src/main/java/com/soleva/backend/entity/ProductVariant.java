package com.soleva.backend.entity;

import jakarta.persistence.*;
import lombok.*;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;

@Entity
@Table(name = "product_variants",
    uniqueConstraints = @UniqueConstraint(columnNames = {"product_id", "size", "color"}),
    indexes = {
        @Index(name = "idx_variant_product", columnList = "product_id"),
        @Index(name = "idx_variant_sku", columnList = "variantSku")
    }
)
@EntityListeners(AuditingEntityListener.class)
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class ProductVariant {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @Column(nullable = false, unique = true, length = 80)
    private String variantSku;

    @Column(nullable = false, length = 20)
    private String size;

    @Column(nullable = false, length = 50)
    private String color;

    @Column(nullable = false)
    @Builder.Default
    private Integer stockQuantity = 0;

    @LastModifiedDate
    private LocalDateTime lastUpdated;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Builder.Default
    private StockStatus stockStatus = StockStatus.OUT_OF_STOCK;

    public enum StockStatus {
        IN_STOCK, LOW_STOCK, OUT_OF_STOCK
    }

    public void updateStockStatus(int lowStockThreshold) {
        if (stockQuantity <= 0) {
            this.stockStatus = StockStatus.OUT_OF_STOCK;
        } else if (stockQuantity <= lowStockThreshold) {
            this.stockStatus = StockStatus.LOW_STOCK;
        } else {
            this.stockStatus = StockStatus.IN_STOCK;
        }
    }
}
