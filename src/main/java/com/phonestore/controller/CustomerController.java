package com.phonestore.controller;

import com.phonestore.dto.common.PageResponse;
import com.phonestore.dto.customer.*;
import com.phonestore.service.CustomerService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/customers")
@RequiredArgsConstructor
public class CustomerController {

    private final CustomerService customerService;

    @GetMapping
    public ResponseEntity<PageResponse<CustomerListItemResponse>> getCustomers(
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return ResponseEntity.ok(customerService.getCustomers(keyword, page, size));
    }

    @GetMapping("/me")
    public ResponseEntity<CustomerDetailResponse> getMyProfile() {
        return ResponseEntity.ok(customerService.getMyProfile());
    }

    @PutMapping("/me")
    public ResponseEntity<CustomerDetailResponse> updateMyProfile(@Valid @RequestBody CustomerUpdateRequest request) {
        return ResponseEntity.ok(customerService.updateMyProfile(request));
    }

    @GetMapping("/{id}")
    public ResponseEntity<CustomerDetailResponse> getCustomerById(@PathVariable Long id) {
        return ResponseEntity.ok(customerService.getCustomerById(id));
    }

    @PutMapping("/{id}")
    public ResponseEntity<CustomerDetailResponse> updateCustomer(
            @PathVariable Long id,
            @Valid @RequestBody CustomerUpdateRequest request
    ) {
        return ResponseEntity.ok(customerService.updateCustomerByAdmin(id, request));
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<CustomerStatusResponse> updateCustomerStatus(
            @PathVariable Long id,
            @Valid @RequestBody UpdateCustomerStatusRequest request
    ) {
        return ResponseEntity.ok(customerService.updateCustomerStatus(id, request));
    }
}
