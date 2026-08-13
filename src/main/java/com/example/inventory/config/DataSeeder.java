package com.example.inventory.config;

import com.example.inventory.dto.CategoryRequest;
import com.example.inventory.dto.ProductRequest;
import com.example.inventory.dto.StockRequest;
import com.example.inventory.dto.SupplierRequest;
import com.example.inventory.model.Category;
import com.example.inventory.model.Product;
import com.example.inventory.model.Supplier;
import com.example.inventory.repository.CategoryRepository;
import com.example.inventory.repository.ProductRepository;
import com.example.inventory.repository.SupplierRepository;
import com.example.inventory.service.ProductService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

@Component
public class DataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    private final CategoryRepository categoryRepository;
    private final SupplierRepository supplierRepository;
    private final ProductRepository productRepository;
    private final ProductService productService;

    public DataSeeder(CategoryRepository categoryRepository,
                      SupplierRepository supplierRepository,
                      ProductRepository productRepository,
                      ProductService productService) {
        this.categoryRepository = categoryRepository;
        this.supplierRepository = supplierRepository;
        this.productRepository = productRepository;
        this.productService = productService;
    }

    @Override
    public void run(String... args) {
        if (categoryRepository.count() > 0) {
            return;
        }
        log.info("Seeding sample data...");

        Category electronics = saveCategory("Electronics", "Gadgets and electronic devices");
        Category clothing = saveCategory("Clothing", "Apparel and accessories");
        Category food = saveCategory("Food & Beverage", "Perishable and packaged goods");
        Category office = saveCategory("Office Supplies", "Stationery and office equipment");

        Supplier techDist = saveSupplier("TechDist Ltd", "Ravi Kumar", "sales@techdist.com", "+91-98765-43210",
                "22 MG Road, Bengaluru, India");
        Supplier garUni = saveSupplier("Garment Universe", "Meera Nair", "orders@garmentuniverse.com", "+91-87654-32109",
                "45 Linking Road, Mumbai, India");
        Supplier freshFarms = saveSupplier("Fresh Farms Co", "Anil Sharma", "fresh@freshfarms.in", "+91-76543-21098",
                "8 Carter Road, Pune, India");
        Supplier officeHub = saveSupplier("OfficeHub Supplies", "Sunita Rao", "hi@officehub.in", "+91-65432-10987",
                "101 SP Road, Hyderabad, India");

        Product laptop = saveProduct("SKU-EL-001", "Laptop Pro 15", "15-inch laptop, 16GB RAM, 512GB SSD",
                "1599.99", 25, 5, electronics.getId(), techDist.getId());
        saveProduct("SKU-EL-002", "Wireless Mouse", "Ergonomic wireless mouse", "29.99", 120, 20,
                electronics.getId(), techDist.getId());
        saveProduct("SKU-EL-003", "27-inch Monitor", "4K UHD monitor", "399.99", 8, 10,
                electronics.getId(), techDist.getId());
        saveProduct("SKU-CL-001", "Cotton T-Shirt", "100% cotton, size M", "19.99", 45, 15,
                clothing.getId(), garUni.getId());
        saveProduct("SKU-CL-002", "Denim Jacket", "Classic blue denim jacket", "79.99", 3, 10,
                clothing.getId(), garUni.getId());
        saveProduct("SKU-FB-001", "Green Tea (200g)", "Organic green tea leaves", "12.50", 200, 30,
                food.getId(), freshFarms.getId());
        saveProduct("SKU-FB-002", "Honey (500g)", "Pure organic honey jar", "18.75", 60, 25,
                food.getId(), freshFarms.getId());
        saveProduct("SKU-OF-001", "A4 Paper Ream", "500 sheets, 80gsm", "5.99", 4, 50,
                office.getId(), officeHub.getId());
        saveProduct("SKU-OF-002", "Gel Pens (pack of 10)", "Black gel pens", "7.49", 300, 60,
                office.getId(), officeHub.getId());
        saveProduct("SKU-OF-003", "Whiteboard", "90x60cm magnetic whiteboard", "39.99", 15, 5,
                office.getId(), officeHub.getId());

        productService.stockIn(laptop.getId(), new StockRequest(25, "Initial stock from supplier"));
        log.info("Sample data seeded successfully.");
    }

    private Category saveCategory(String name, String description) {
        return categoryRepository.save(new Category(name, description));
    }

    private Supplier saveSupplier(String name, String contact, String email, String phone, String address) {
        return supplierRepository.save(new Supplier(name, contact, email, phone, address));
    }

    private Product saveProduct(String sku, String name, String description, String price,
                                int reorderLevel, int initialQty, Long categoryId, Long supplierId) {
        try {
            Product product = productService.create(new ProductRequest(
                    sku, name, description, new BigDecimal(price), reorderLevel, categoryId, supplierId));
            if (initialQty > 0) {
                productService.stockIn(product.getId(), new StockRequest(initialQty, "Initial stock"));
            }
            return product;
        } catch (RuntimeException e) {
            log.warn("Skipping product {}: {}", sku, e.getMessage());
            return null;
        }
    }
}