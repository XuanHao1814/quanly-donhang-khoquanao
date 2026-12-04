package com.quanly.api.repository;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import com.quanly.api.entity.CustomerOrder;

public interface ReportRepository extends Repository<CustomerOrder, Long> {

    /** Moi dong: [status, so don, tong total_amount]. Khoang thoi gian: fromTime <= created_at < toTime. */
    @Query("select o.status, count(o), sum(o.totalAmount) from CustomerOrder o "
            + "where o.createdAt >= :fromTime and o.createdAt < :toTime "
            + "group by o.status")
    List<Object[]> countByStatus(@Param("fromTime") LocalDateTime fromTime,
                                 @Param("toTime") LocalDateTime toTime);

    /**
     * Cac don COMPLETED hoan tat trong khoang [fromTime, toTime).
     * Moi dong: [total_amount, subtotal, discount_amount, shipping_fee, thoi diem hoan tat].
     */
    @Query("select o.totalAmount, o.subtotal, o.discountAmount, o.shippingFee, h.createdAt "
            + "from OrderStatusHistory h join h.order o "
            + "where h.toStatus = 'COMPLETED' and o.status = 'COMPLETED' "
            + "and h.createdAt >= :fromTime and h.createdAt < :toTime "
            + "order by h.createdAt asc, h.id asc")
    List<Object[]> completedOrders(@Param("fromTime") LocalDateTime fromTime,
                                   @Param("toTime") LocalDateTime toTime);

    /**
     * Cac dong hang cua don COMPLETED hoan tat trong khoang [fromTime, toTime).
     * Moi dong: [so luong, gia von hien tai cua bien the (co the null)].
     */
    @Query("select d.quantity, v.costPrice "
            + "from OrderDetail d join d.order o join d.variant v, OrderStatusHistory h "
            + "where h.order = o and h.toStatus = 'COMPLETED' and o.status = 'COMPLETED' "
            + "and h.createdAt >= :fromTime and h.createdAt < :toTime")
    List<Object[]> completedLines(@Param("fromTime") LocalDateTime fromTime,
                                  @Param("toTime") LocalDateTime toTime);

    /**
     * Cac dong hang da ban (don COMPLETED hoan tat trong khoang [fromTime, toTime)).
     * Moi dong: [variantId, productId, sku, ten san pham, mau, co, so luong, line_total, orderId].
     * Sap xep theo thoi diem hoan tat de dong ban sau cung la thong tin moi nhat.
     */
    @Query("select v.id, v.product.id, d.sku, d.productName, d.color, d.size, d.quantity, d.lineTotal, o.id "
            + "from OrderDetail d join d.order o join d.variant v, OrderStatusHistory h "
            + "where h.order = o and h.toStatus = 'COMPLETED' and o.status = 'COMPLETED' "
            + "and h.createdAt >= :fromTime and h.createdAt < :toTime "
            + "order by h.createdAt asc, h.id asc, d.id asc")
    List<Object[]> soldLines(@Param("fromTime") LocalDateTime fromTime,
                             @Param("toTime") LocalDateTime toTime);
}