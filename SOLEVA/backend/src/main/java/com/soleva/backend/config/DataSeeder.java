package com.soleva.backend.config;

import com.soleva.backend.entity.*;
import com.soleva.backend.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.*;

@Component
@RequiredArgsConstructor
@Slf4j
public class DataSeeder implements CommandLineRunner {

    private final UserRepository userRepository;
    private final CategoryRepository categoryRepository;
    private final ProductRepository productRepository;
    private final ProductVariantRepository variantRepository;
    private final CouponRepository couponRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.low-stock-threshold}")
    private int lowStockThreshold;

    @Override
    public void run(String... args) {
        seedAdmin();
        seedCategories();
        seedProducts();
        seedCoupons();
    }

    private void seedAdmin() {
        if (userRepository.findByEmail("admin@soleva.com").isEmpty()) {
            User admin = User.builder()
                .name("SOLEVA Admin")
                .email("admin@soleva.com")
                .password(passwordEncoder.encode("Admin@12345"))
                .phone("9999999999")
                .role(User.Role.ADMIN)
                .active(true)
                .build();
            userRepository.save(admin);
            log.info("✅ Admin account created: admin@soleva.com / Admin@12345");
        }

        // Demo customer
        if (userRepository.findByEmail("customer@soleva.com").isEmpty()) {
            User customer = User.builder()
                .name("Demo Customer")
                .email("customer@soleva.com")
                .password(passwordEncoder.encode("Customer@12345"))
                .phone("9876543210")
                .role(User.Role.CUSTOMER)
                .active(true)
                .build();
            userRepository.save(customer);
        }
    }

    private void seedCategories() {
        if (categoryRepository.count() > 0) return;

        List<String[]> cats = List.of(
            new String[]{"Sneakers", "sneakers", "Trendy and comfortable sneakers for everyday wear"},
            new String[]{"Sports Shoes", "sports-shoes", "High-performance sports shoes for athletes"},
            new String[]{"Casual Shoes", "casual-shoes", "Relaxed and stylish casual footwear"},
            new String[]{"Formal Shoes", "formal-shoes", "Elegant formal footwear for professional settings"},
            new String[]{"Sandals", "sandals", "Breathable and stylish sandals for warm weather"},
            new String[]{"Slippers", "slippers", "Comfortable slippers for home and casual use"}
        );

        for (int i = 0; i < cats.size(); i++) {
            String[] c = cats.get(i);
            Category cat = Category.builder()
                .name(c[0]).slug(c[1]).description(c[2])
                .active(true).displayOrder(i + 1)
                .build();
            categoryRepository.save(cat);
        }
        log.info("✅ Categories seeded");
    }

    private void seedProducts() {
        if (productRepository.count() > 0) return;

        Category sneakers = categoryRepository.findBySlug("sneakers").orElse(null);
        Category sports = categoryRepository.findBySlug("sports-shoes").orElse(null);
        Category casual = categoryRepository.findBySlug("casual-shoes").orElse(null);
        Category formal = categoryRepository.findBySlug("formal-shoes").orElse(null);
        Category sandals = categoryRepository.findBySlug("sandals").orElse(null);

        // Sneakers
        createProduct("NIKAIR001", "Nike Air Max 270", "nike-air-max-270", "Nike",
            "Experience ultimate comfort with the Nike Air Max 270. The large Air unit provides exceptional cushioning.",
            new BigDecimal("12999"), new BigDecimal("9999"), "Men", sneakers, true, true, true,
            List.of(
                new VariantInfo("UK 7", "White/Black", 25),
                new VariantInfo("UK 8", "White/Black", 30),
                new VariantInfo("UK 9", "White/Black", 20),
                new VariantInfo("UK 10", "White/Black", 15),
                new VariantInfo("UK 7", "Black/Red", 18),
                new VariantInfo("UK 8", "Black/Red", 22),
                new VariantInfo("UK 9", "Black/Red", 12)
            ));

        createProduct("ADBOOST002", "Adidas Ultraboost 22", "adidas-ultraboost-22", "Adidas",
            "Run with unprecedented energy return. The Ultraboost 22 delivers a smooth, responsive ride.",
            new BigDecimal("15999"), new BigDecimal("11999"), "Unisex", sneakers, true, true, false,
            List.of(
                new VariantInfo("UK 6", "Core Black", 20),
                new VariantInfo("UK 7", "Core Black", 25),
                new VariantInfo("UK 8", "Core Black", 30),
                new VariantInfo("UK 6", "Cloud White", 15),
                new VariantInfo("UK 7", "Cloud White", 20)
            ));

        createProduct("PUMA001", "Puma RS-X Bold", "puma-rs-x-bold", "Puma",
            "Bold design meets incredible comfort. The RS-X Bold pushes boundaries with its chunky retro silhouette.",
            new BigDecimal("8999"), new BigDecimal("6999"), "Men", sneakers, false, false, true,
            List.of(
                new VariantInfo("UK 7", "Puma White", 20),
                new VariantInfo("UK 8", "Puma White", 25),
                new VariantInfo("UK 9", "Navy Blue", 18)
            ));

        // Women's sneakers
        createProduct("NIKAFREE001", "Nike Free Run 5.0", "nike-free-run-5-womens", "Nike",
            "Move naturally with Nike Free Run 5.0. Its flexible sole adapts to your foot movement.",
            new BigDecimal("9999"), new BigDecimal("7499"), "Women", sneakers, true, true, true,
            List.of(
                new VariantInfo("UK 4", "Pink/White", 20),
                new VariantInfo("UK 5", "Pink/White", 25),
                new VariantInfo("UK 6", "Pink/White", 30),
                new VariantInfo("UK 4", "Lavender", 15)
            ));

        // Sports
        createProduct("NIKZOOM001", "Nike ZoomX Vaporfly NEXT%", "nike-zoomx-vaporfly", "Nike",
            "Race to your best time with Nike ZoomX Vaporfly NEXT%. Carbon fiber plate technology delivers unmatched speed.",
            new BigDecimal("24999"), new BigDecimal("19999"), "Unisex", sports, true, false, true,
            List.of(
                new VariantInfo("UK 7", "Bright Crimson", 10),
                new VariantInfo("UK 8", "Bright Crimson", 15),
                new VariantInfo("UK 9", "Bright Crimson", 12)
            ));

        createProduct("ASICS001", "ASICS Gel-Nimbus 25", "asics-gel-nimbus-25", "ASICS",
            "Long run luxury redefined. The GEL-NIMBUS 25 delivers premium cushioning for high-mileage training.",
            new BigDecimal("13999"), new BigDecimal("10999"), "Men", sports, false, true, false,
            List.of(
                new VariantInfo("UK 7", "Sheet Rock", 20),
                new VariantInfo("UK 8", "Sheet Rock", 25),
                new VariantInfo("UK 9", "Sunrise Red", 18)
            ));

        // Casual
        createProduct("CONV001", "Converse Chuck Taylor All Star", "converse-chuck-taylor", "Converse",
            "The iconic Chuck Taylor All Star has been a street style staple since 1917.",
            new BigDecimal("5999"), new BigDecimal("4499"), "Unisex", casual, false, true, false,
            List.of(
                new VariantInfo("UK 6", "Optical White", 40),
                new VariantInfo("UK 7", "Optical White", 45),
                new VariantInfo("UK 8", "Optical White", 35),
                new VariantInfo("UK 6", "Black", 30),
                new VariantInfo("UK 7", "Black", 35)
            ));

        createProduct("VANS001", "Vans Old Skool", "vans-old-skool", "Vans",
            "The Vans Old Skool is the first shoe to bear the iconic Vans side stripe.",
            new BigDecimal("5499"), new BigDecimal("4299"), "Unisex", casual, false, false, true,
            List.of(
                new VariantInfo("UK 6", "Black/White", 35),
                new VariantInfo("UK 7", "Black/White", 40),
                new VariantInfo("UK 8", "Navy/White", 25)
            ));

        // Formal
        createProduct("CLARKS001", "Clarks Desert Boot", "clarks-desert-boot", "Clarks",
            "The original Clarks Desert Boot, crafted in natural suede with a crepe rubber sole.",
            new BigDecimal("8999"), null, "Men", formal, false, true, false,
            List.of(
                new VariantInfo("UK 7", "Sand Suede", 20),
                new VariantInfo("UK 8", "Sand Suede", 25),
                new VariantInfo("UK 9", "Beeswax", 15)
            ));

        createProduct("BATA001", "Bata Comfit Oxford", "bata-comfit-oxford", "Bata",
            "Classic Oxford design with modern comfort technology for all-day wear.",
            new BigDecimal("3999"), new BigDecimal("2999"), "Men", formal, false, false, false,
            List.of(
                new VariantInfo("UK 7", "Black", 30),
                new VariantInfo("UK 8", "Black", 35),
                new VariantInfo("UK 9", "Black", 25),
                new VariantInfo("UK 7", "Brown", 20)
            ));

        // Low stock item (for testing)
        createProduct("NEWB001", "New Balance 574", "new-balance-574", "New Balance",
            "Classic 574 silhouette with ENCAP midsole technology for all-day comfort.",
            new BigDecimal("7999"), new BigDecimal("5999"), "Unisex", sneakers, false, false, true,
            List.of(
                new VariantInfo("UK 7", "Grey", 3), // Low stock
                new VariantInfo("UK 8", "Grey", 0)  // Out of stock
            ));

        // Women's collection
        createProduct("STEVE001", "Steve Madden Irenee Heeled Sandal", "steve-madden-irenee", "Steve Madden",
            "Chic heeled sandal with adjustable ankle strap, perfect for any occasion.",
            new BigDecimal("6999"), new BigDecimal("5499"), "Women", sandals, true, true, true,
            List.of(
                new VariantInfo("UK 4", "Nude", 20),
                new VariantInfo("UK 5", "Nude", 25),
                new VariantInfo("UK 6", "Black", 18)
            ));

        log.info("✅ Sample products seeded");
    }

    private void seedCoupons() {
        if (couponRepository.count() > 0) return;

        couponRepository.save(Coupon.builder()
            .code("WELCOME10")
            .description("10% off on first order")
            .discountType(Coupon.DiscountType.PERCENTAGE)
            .discountValue(new BigDecimal("10"))
            .minimumOrderAmount(new BigDecimal("999"))
            .maximumDiscountAmount(new BigDecimal("500"))
            .active(true).usageLimit(0).build());

        couponRepository.save(Coupon.builder()
            .code("FLAT500")
            .description("Flat ₹500 off on orders above ₹3000")
            .discountType(Coupon.DiscountType.FIXED)
            .discountValue(new BigDecimal("500"))
            .minimumOrderAmount(new BigDecimal("3000"))
            .active(true).usageLimit(100).build());

        couponRepository.save(Coupon.builder()
            .code("SOLEVA20")
            .description("20% off - limited time offer")
            .discountType(Coupon.DiscountType.PERCENTAGE)
            .discountValue(new BigDecimal("20"))
            .minimumOrderAmount(new BigDecimal("2000"))
            .maximumDiscountAmount(new BigDecimal("1000"))
            .active(true).usageLimit(50).build());

        log.info("✅ Sample coupons seeded");
    }

    private record VariantInfo(String size, String color, int stock) {}

    private void createProduct(String sku, String name, String slug, String brand,
                                String description, BigDecimal price, BigDecimal discountedPrice,
                                String gender, Category category, boolean featured,
                                boolean bestSeller, boolean newArrival,
                                List<VariantInfo> variants) {
        Product product = Product.builder()
            .sku(sku).name(name).slug(slug).brand(brand).description(description)
            .price(price).discountedPrice(discountedPrice).gender(gender).category(category)
            .featured(featured).bestSeller(bestSeller).newArrival(newArrival).active(true)
            .soldCount(new java.util.Random().nextInt(500) + 50)
            .avgRating(3.5 + Math.random() * 1.5)
            .reviewCount(new java.util.Random().nextInt(100) + 10)
            .build();

        productRepository.save(product);

        for (VariantInfo vi : variants) {
            String variantSku = sku + "-" + vi.size().replaceAll("\\s+", "") + "-" +
                vi.color().replaceAll("[^A-Za-z0-9]", "").toUpperCase().substring(0, Math.min(5, vi.color().replaceAll("[^A-Za-z0-9]", "").length()));
            ProductVariant variant = ProductVariant.builder()
                .product(product)
                .variantSku(variantSku)
                .size(vi.size()).color(vi.color())
                .stockQuantity(vi.stock())
                .build();
            variant.updateStockStatus(lowStockThreshold);
            variantRepository.save(variant);
        }
    }
}
