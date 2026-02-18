package com.productcatalog.config;

import com.productcatalog.model.Category;
import com.productcatalog.model.Product;
import com.productcatalog.unitofwork.IUnitOfWork;
import com.productcatalog.unitofwork.UnitOfWorkFactory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;

/**
 * Seeds the database with initial products and categories on startup.
 * Only runs when the database is empty and seeding is enabled.
 */
@Component
public class DataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    private final UnitOfWorkFactory unitOfWorkFactory;

    @Value("${app.seed-data:true}")
    private boolean seedData;

    public DataSeeder(UnitOfWorkFactory unitOfWorkFactory) {
        this.unitOfWorkFactory = unitOfWorkFactory;
    }

    @Override
    public void run(String... args) {
        if (!seedData) {
            log.info("Data seeding is disabled");
            return;
        }

        try (IUnitOfWork uow = unitOfWorkFactory.create()) {
            uow.begin();
            try {
                // Check if data already exists
                if (uow.getCategoryRepository().count() > 0) {
                    log.info("Database already contains data, skipping seed");
                    uow.commit();
                    return;
                }

                log.info("Seeding database with initial data...");

                // Create 3 categories
                Category electronics = Category.builder()
                        .name("Electronics")
                        .description("Electronic devices, gadgets, and accessories")
                        .build();
                Category clothing = Category.builder()
                        .name("Clothing")
                        .description("Apparel, fashion items, and wearable accessories")
                        .build();
                Category homeGarden = Category.builder()
                        .name("Home & Garden")
                        .description("Home decor, furniture, and gardening supplies")
                        .build();

                uow.getCategoryRepository().save(electronics);
                uow.getCategoryRepository().save(clothing);
                uow.getCategoryRepository().save(homeGarden);

                // Create 12 products across categories
                List<Product> products = List.of(
                        Product.builder()
                                .name("Wireless Bluetooth Headphones")
                                .description("Premium noise-cancelling wireless headphones with 30-hour battery life and Hi-Res audio support")
                                .price(new BigDecimal("149.99"))
                                .sku("ELEC-WBH-001")
                                .categories(Set.of(electronics))
                                .build(),
                        Product.builder()
                                .name("Smartphone 15 Pro")
                                .description("Latest flagship smartphone with 6.7-inch OLED display, 256GB storage, and 5G connectivity")
                                .price(new BigDecimal("999.99"))
                                .sku("ELEC-SP15-002")
                                .categories(Set.of(electronics))
                                .build(),
                        Product.builder()
                                .name("4K Ultra HD Smart TV 55\"")
                                .description("55-inch 4K UHD Smart TV with HDR10+, Dolby Vision, and built-in streaming apps")
                                .price(new BigDecimal("599.99"))
                                .sku("ELEC-TV55-003")
                                .categories(Set.of(electronics, homeGarden))
                                .build(),
                        Product.builder()
                                .name("Mechanical Gaming Keyboard")
                                .description("RGB mechanical keyboard with Cherry MX switches, programmable keys, and aluminum frame")
                                .price(new BigDecimal("89.99"))
                                .sku("ELEC-MGK-004")
                                .categories(Set.of(electronics))
                                .build(),
                        Product.builder()
                                .name("Men's Classic Fit Oxford Shirt")
                                .description("100% cotton classic fit oxford shirt, available in multiple colors, wrinkle-resistant")
                                .price(new BigDecimal("45.00"))
                                .sku("CLTH-MOS-005")
                                .categories(Set.of(clothing))
                                .build(),
                        Product.builder()
                                .name("Women's Running Shoes")
                                .description("Lightweight running shoes with responsive cushioning, breathable mesh upper, and durable outsole")
                                .price(new BigDecimal("120.00"))
                                .sku("CLTH-WRS-006")
                                .categories(Set.of(clothing))
                                .build(),
                        Product.builder()
                                .name("Denim Jacket Unisex")
                                .description("Classic denim jacket with modern slim fit, available in light and dark wash")
                                .price(new BigDecimal("75.50"))
                                .sku("CLTH-DJU-007")
                                .categories(Set.of(clothing))
                                .build(),
                        Product.builder()
                                .name("Smart LED Desk Lamp")
                                .description("Adjustable LED desk lamp with touch controls, 5 brightness levels, and USB charging port")
                                .price(new BigDecimal("39.99"))
                                .sku("HOME-SDL-008")
                                .categories(Set.of(homeGarden, electronics))
                                .build(),
                        Product.builder()
                                .name("Ergonomic Office Chair")
                                .description("Ergonomic mesh office chair with lumbar support, adjustable height, and 360-degree swivel")
                                .price(new BigDecimal("299.99"))
                                .sku("HOME-EOC-009")
                                .categories(Set.of(homeGarden))
                                .build(),
                        Product.builder()
                                .name("Indoor Plant Pot Set")
                                .description("Set of 3 ceramic indoor plant pots with drainage holes, modern minimalist design")
                                .price(new BigDecimal("34.99"))
                                .sku("HOME-IPS-010")
                                .categories(Set.of(homeGarden))
                                .build(),
                        Product.builder()
                                .name("Portable Bluetooth Speaker")
                                .description("Waterproof portable speaker with 360-degree sound, 12-hour battery, and built-in microphone")
                                .price(new BigDecimal("59.99"))
                                .sku("ELEC-PBS-011")
                                .categories(Set.of(electronics))
                                .build(),
                        Product.builder()
                                .name("Wool Blend Winter Scarf")
                                .description("Premium wool blend scarf, ultra-soft and warm, perfect for winter layering")
                                .price(new BigDecimal("28.00"))
                                .sku("CLTH-WBS-012")
                                .categories(Set.of(clothing))
                                .build()
                );

                for (Product product : products) {
                    uow.getProductRepository().save(product);
                }

                uow.commit();
                log.info("Database seeded successfully with {} categories and {} products",
                        3, products.size());

            } catch (Exception e) {
                uow.rollback();
                log.error("Failed to seed database: {}", e.getMessage(), e);
            }
        }
    }
}
