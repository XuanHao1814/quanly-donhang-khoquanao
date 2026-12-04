package com.quanly.api.dto;

import com.quanly.api.entity.Customer;

public record CustomerResponse(
        Long id,
        String fullName,
        String phone,
        String email,
        String address,
        String note) {

    public static CustomerResponse from(Customer customer) {
        return new CustomerResponse(
                customer.getId(),
                customer.getFullName(),
                customer.getPhone(),
                customer.getEmail(),
                customer.getAddress(),
                customer.getNote());
    }
}