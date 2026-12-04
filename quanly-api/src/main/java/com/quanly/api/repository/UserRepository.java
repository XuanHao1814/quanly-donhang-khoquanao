package com.quanly.api.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.quanly.api.entity.User;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByUsername(String username);

    boolean existsByUsername(String username);

    boolean existsByRole(String role);

    long countByRoleAndActive(String role, Boolean active);
}