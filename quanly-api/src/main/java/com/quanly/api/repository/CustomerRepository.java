package com.quanly.api.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.quanly.api.entity.Customer;

public interface CustomerRepository extends JpaRepository<Customer, Long> {

    Optional<Customer> findByPhone(String phone);

    boolean existsByPhone(String phone);

    boolean existsByPhoneAndIdNot(String phone, Long id);

    List<Customer> findTop200ByFullNameContainingIgnoreCaseOrPhoneContainingOrderByFullNameAscIdAsc(
            String fullName, String phone);

    /** Chi lay khach chua bi xoa. Pageable gioi han so dong (toi da 200). */
    @Query("select c from Customer c where c.deleted = false "
            + "and (lower(c.fullName) like lower(concat('%', :keyword, '%')) "
            + "or c.phone like concat('%', :keyword, '%')) "
            + "order by c.fullName asc, c.id asc")
    List<Customer> searchActive(@Param("keyword") String keyword, Pageable pageable);
}