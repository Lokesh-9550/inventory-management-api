package com.example.inventory.service;

import com.example.inventory.dto.ProductRequest;
import com.example.inventory.dto.StockRequest;
import com.example.inventory.exception.ConflictException;
import com.example.inventory.exception.InsufficientStockException;
import com.example.inventory.exception.ResourceNotFoundException;
import com.example.inventory.model.Category;
import com.example.inventory.model.Product;
import com.example.inventory.model.StockTransaction;
import com.example.inventory.model.StockTransactionType;
import com.example.inventory.model.Supplier;
import com.example.inventory.repository.ProductRepository;
import com.example.inventory.repository.StockTransactionRepository;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
public class ProductService {

    private final ProductRepository productRepository;
    private final StockTransactionRepository transactionRepository;
    private final CategoryService categoryService;
    private final SupplierService supplierService;

    public ProductService(ProductRepository productRepository,
                          StockTransactionRepository transactionRepository,
                          CategoryService categoryService,
                          SupplierService supplierService) {
        this.productRepository = productRepository;
        this.transactionRepository = transactionRepository;
        this.categoryService = categoryService;
        this.supplierService = supplierService;
    }

    public List<Product> findAll(String name, Long categoryId, Boolean lowStock) {
        Specification<Product> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (name != null && !name.isBlank()) {
                predicates.add(cb.like(cb.lower(root.get("name")), "%" + name.toLowerCase() + "%"));
            }
            if (categoryId != null) {
                predicates.add(cb.equal(root.get("category").get("id"), categoryId));
            }
            if (Boolean.TRUE.equals(lowStock)) {
                predicates.add(cb.lessThanOrEqualTo(root.get("quantityOnHand"), root.get("reorderLevel")));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
        return productRepository.findAll(spec, Sort.by("name"));
    }

    public Product findById(Long id) {
        return productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found with id " + id));
    }

    @Transactional
    public Product create(ProductRequest request) {
        if (productRepository.existsBySkuIgnoreCase(request.sku())) {
            throw new ConflictException("Product SKU already exists: " + request.sku());
        }
        Category category = categoryService.findById(request.categoryId());
        Supplier supplier = supplierService.findById(request.supplierId());

        Product product = new Product();
        product.setSku(request.sku());
        product.setName(request.name());
        product.setDescription(request.description());
        product.setPrice(request.price());
        product.setQuantityOnHand(0);
        product.setReorderLevel(request.reorderLevel());
        product.setCategory(category);
        product.setSupplier(supplier);
        return productRepository.save(product);
    }

    @Transactional
    public Product update(Long id, ProductRequest request) {
        Product product = findById(id);
        boolean skuChanged = !product.getSku().equalsIgnoreCase(request.sku());
        if (skuChanged && productRepository.existsBySkuIgnoreCase(request.sku())) {
            throw new ConflictException("Product SKU already exists: " + request.sku());
        }
        product.setSku(request.sku());
        product.setName(request.name());
        product.setDescription(request.description());
        product.setPrice(request.price());
        product.setReorderLevel(request.reorderLevel());
        product.setCategory(categoryService.findById(request.categoryId()));
        product.setSupplier(supplierService.findById(request.supplierId()));
        return productRepository.save(product);
    }

    @Transactional
    public void delete(Long id) {
        productRepository.delete(findById(id));
    }

    @Transactional
    public Product stockIn(Long id, StockRequest request) {
        Product product = findById(id);
        product.setQuantityOnHand(product.getQuantityOnHand() + request.quantity());
        productRepository.save(product);
        saveTransaction(product, StockTransactionType.IN, request.quantity(), request.reason());
        return product;
    }

    @Transactional
    public Product stockOut(Long id, StockRequest request) {
        Product product = findById(id);
        if (product.getQuantityOnHand() < request.quantity()) {
            throw new InsufficientStockException(
                    "Insufficient stock for product '" + product.getName() + "'. Available: "
                            + product.getQuantityOnHand() + ", requested: " + request.quantity());
        }
        product.setQuantityOnHand(product.getQuantityOnHand() - request.quantity());
        productRepository.save(product);
        saveTransaction(product, StockTransactionType.OUT, request.quantity(), request.reason());
        return product;
    }

    @Transactional
    public Product adjust(Long id, StockRequest request) {
        Product product = findById(id);
        product.setQuantityOnHand(request.quantity());
        productRepository.save(product);
        saveTransaction(product, StockTransactionType.ADJUSTMENT, request.quantity(), request.reason());
        return product;
    }

    public List<StockTransaction> transactions(Long id) {
        findById(id);
        return transactionRepository.findByProductIdOrderByCreatedAtDesc(id);
    }

    private void saveTransaction(Product product, StockTransactionType type, int quantity, String reason) {
        StockTransaction transaction = new StockTransaction();
        transaction.setProduct(product);
        transaction.setType(type);
        transaction.setQuantity(quantity);
        transaction.setReason(reason);
        transactionRepository.save(transaction);
    }
}