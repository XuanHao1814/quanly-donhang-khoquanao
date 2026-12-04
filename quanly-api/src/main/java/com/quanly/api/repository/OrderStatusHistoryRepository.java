package com.quanly.api.repository;

import java.util.List;

import org.springframework.data.repository.Repository;

import com.quanly.api.entity.OrderStatusHistory;

/**
 * Lich su trang thai chi them, khong sua, khong xoa: khong ke thua JpaRepository.
 */
public interface OrderStatusHistoryRepository extends Repository<OrderStatusHistory, Long> {

    OrderStatusHistory save(OrderStatusHistory history);

    List<OrderStatusHistory> findByOrderIdOrderByIdAsc(Long orderId);
}