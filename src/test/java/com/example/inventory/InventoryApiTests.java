package com.example.inventory;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class InventoryApiTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private long categoryId;
    private long supplierId;

    @BeforeEach
    void setUp() throws Exception {
        String categoryJson = mockMvc.perform(post("/api/categories")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("name", "Test Category", "description", "for tests"))))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        categoryId = objectMapper.readTree(categoryJson).get("id").asLong();

        String supplierJson = mockMvc.perform(post("/api/suppliers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("name", "Test Supplier", "email", "t@test.com"))))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        supplierId = objectMapper.readTree(supplierJson).get("id").asLong();
    }

    private long createProduct(String sku) throws Exception {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("sku", sku);
        body.put("name", "Test Product " + sku);
        body.put("price", new BigDecimal("49.99"));
        body.put("reorderLevel", 10);
        body.put("categoryId", categoryId);
        body.put("supplierId", supplierId);
        String json = mockMvc.perform(post("/api/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(json).get("id").asLong();
    }

    @Test
    void createProductAndAdjustStock() throws Exception {
        long id = createProduct("SKU-T1");

        mockMvc.perform(post("/api/products/" + id + "/stock-in")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"quantity\": 50, \"reason\": \"restock\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.quantityOnHand").value(50));

        mockMvc.perform(post("/api/products/" + id + "/stock-out")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"quantity\": 20, \"reason\": \"sale\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.quantityOnHand").value(30));

        mockMvc.perform(get("/api/products/" + id + "/transactions"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)));
    }

    @Test
    void stockOutAboveAvailableRejected() throws Exception {
        long id = createProduct("SKU-T2");
        mockMvc.perform(post("/api/products/" + id + "/stock-in")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"quantity\": 5}"))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/products/" + id + "/stock-out")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"quantity\": 99}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void validationFailsForInvalidProduct() throws Exception {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("sku", "SKU-T3");
        body.put("name", "No Price Product");
        body.put("price", -5);
        body.put("reorderLevel", 0);
        body.put("categoryId", categoryId);
        body.put("supplierId", supplierId);

        mockMvc.perform(post("/api/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void duplicateSkuRejected() throws Exception {
        createProduct("SKU-T4");
        mockMvc.perform(post("/api/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"sku\":\"SKU-T4\",\"name\":\"dup\",\"price\":10,\"reorderLevel\":1,"
                                + "\"categoryId\":" + categoryId + ",\"supplierId\":" + supplierId + "}"))
                .andExpect(status().isConflict());
    }

    @Test
    void productNotFoundReturns404() throws Exception {
        mockMvc.perform(get("/api/products/999999"))
                .andExpect(status().isNotFound());
    }

    @Test
    void dashboardStatsAvailable() throws Exception {
        mockMvc.perform(get("/api/dashboard/stats"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalProducts").exists());
    }
}