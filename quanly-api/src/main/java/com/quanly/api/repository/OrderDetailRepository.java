package com.quanly.api.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.quanly.api.entity.OrderDetail;

public interface OrderDetailRepository extends JpaRepository<OrderDetail, Long> {

    List<OrderDetail> findByOrderIdOrderByIdAsc(Long orderId);

    /** Bien the da nam trong it nhat mot dong chi tiet don hang (bat ky trang thai don) chua. */
    boolean existsByVariantId(Long variantId);
}