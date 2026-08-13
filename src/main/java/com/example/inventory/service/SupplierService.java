package com.example.inventory.service;

import com.example.inventory.dto.SupplierRequest;
import com.example.inventory.exception.ConflictException;
import com.example.inventory.exception.ResourceNotFoundException;
import com.example.inventory.model.Supplier;
import com.example.inventory.repository.SupplierRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class SupplierService {

    private final SupplierRepository supplierRepository;

    public SupplierService(SupplierRepository supplierRepository) {
        this.supplierRepository = supplierRepository;
    }

    public List<Supplier> findAll() {
        return supplierRepository.findAll();
    }

    public Supplier findById(Long id) {
        return supplierRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Supplier not found with id " + id));
    }

    @Transactional
    public Supplier create(SupplierRequest request) {
        if (supplierRepository.existsByNameIgnoreCase(request.name())) {
            throw new ConflictException("Supplier already exists: " + request.name());
        }
        return supplierRepository.save(new Supplier(
                request.name(), request.contactPerson(), request.email(), request.phone(), request.address()));
    }

    @Transactional
    public Supplier update(Long id, SupplierRequest request) {
        Supplier supplier = findById(id);
        boolean nameChanged = !supplier.getName().equalsIgnoreCase(request.name());
        if (nameChanged && supplierRepository.existsByNameIgnoreCase(request.name())) {
            throw new ConflictException("Supplier already exists: " + request.name());
        }
        supplier.setName(request.name());
        supplier.setContactPerson(request.contactPerson());
        supplier.setEmail(request.email());
        supplier.setPhone(request.phone());
        supplier.setAddress(request.address());
        return supplierRepository.save(supplier);
    }

    @Transactional
    public void delete(Long id) {
        supplierRepository.delete(findById(id));
    }
}