package com.example.inventory.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record SupplierRequest(
        @NotBlank(message = "Supplier name is required")
        @Size(max = 100, message = "Supplier name must be at most 100 characters")
        String name,

        String contactPerson,

        @Email(message = "Email must be valid")
        String email,

        String phone,

        @Size(max = 300, message = "Address must be at most 300 characters")
        String address
) {
}