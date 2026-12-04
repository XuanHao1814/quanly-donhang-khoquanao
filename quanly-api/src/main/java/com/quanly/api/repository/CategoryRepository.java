package com.quanly.api.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.quanly.api.entity.Category;

import jakarta.persistence.LockModeType;

public interface CategoryRepository extends JpaRepository<Category, Long> {

    Optional<Category> findByName(String name);

    boolean existsByName(String name);

    boolean existsByNameAndIdNot(String name, Long id);

    List<Category> findByNameContainingIgnoreCaseOrderByNameAsc(String keyword);

    List<Category> findByActiveAndNameContainingIgnoreCaseOrderByNameAsc(Boolean active, String keyword);

    /** Doc danh muc va khoa dong de khong ai them san pham vao luc dang xoa. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from Category c where c.id = :id")
    Optional<Category> findByIdForUpdate(@Param("id") Long id);
}