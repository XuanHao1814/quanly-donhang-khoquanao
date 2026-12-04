package com.quanly.api.repository;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.quanly.api.entity.CustomerOrder;

import jakarta.persistence.LockModeType;

public interface CustomerOrderRepository extends JpaRepository<CustomerOrder, Long> {

    Optional<CustomerOrder> findByOrderCode(String orderCode);

    /** Khach da tung co don hang (bat ky trang thai) chua. */
    boolean existsByCustomerId(Long customerId);

    /** Khach con don o cac trang thai da cho (vi du DRAFT, CONFIRMED, SHIPPING) chua. */
    boolean existsByCustomerIdAndStatusIn(Long customerId, Collection<String> statuses);

    /** Doc don hang va KHOA dong nay cho den khi transaction ket thuc (SELECT ... FOR UPDATE). */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select o from CustomerOrder o where o.id = :id")
    Optional<CustomerOrder> findByIdForUpdate(@Param("id") Long id);

    /**
     * keyword: "" = khong loc; khop ma don, ten khach, ten hoac so dien thoai nguoi nhan.
     * status: "" = moi trang thai.
     * customerId: 0 = moi khach.
     * fromTime (bao gom) va toTime (khong bao gom): gioi han thoi gian tao don.
     * Sap xep moi nhat truoc; Pageable gioi han so dong.
     */
    @Query("select o from CustomerOrder o join fetch o.customer c join fetch o.createdBy u "
            + "where (:status = '' or o.status = :status) "
            + "and (:customerId = 0L or c.id = :customerId) "
            + "and o.createdAt >= :fromTime and o.createdAt < :toTime "
            + "and (:keyword = '' "
            + "or lower(o.orderCode) like lower(concat('%', :keyword, '%')) "
            + "or lower(c.fullName) like lower(concat('%', :keyword, '%')) "
            + "or lower(o.receiverName) like lower(concat('%', :keyword, '%')) "
            + "or o.receiverPhone like concat('%', :keyword, '%')) "
            + "order by o.createdAt desc, o.id desc")
    List<CustomerOrder> search(@Param("keyword") String keyword,
                               @Param("status") String status,
                               @Param("customerId") long customerId,
                               @Param("fromTime") LocalDateTime fromTime,
                               @Param("toTime") LocalDateTime toTime,
                               Pageable pageable);
}