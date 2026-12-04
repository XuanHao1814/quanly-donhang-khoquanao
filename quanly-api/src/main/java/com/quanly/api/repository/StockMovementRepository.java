package com.quanly.api.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import com.quanly.api.entity.StockMovement;

/**
 * So cai kho chi them, khong sua, khong xoa: repository nay co chu y
 * khong ke thua JpaRepository nen khong co update/delete.
 */
public interface StockMovementRepository extends Repository<StockMovement, Long> {

    StockMovement save(StockMovement movement);

    Optional<StockMovement> findById(Long id);

    long count();

    /** Bien the da co it nhat mot dong lich su kho chua (chi doc, khong co xoa). */
    boolean existsByVariantId(Long variantId);

    /**
     * variantId: 0 = moi bien the.
     * type: "" = moi loai.
     * fromTime (bao gom) va toTime (khong bao gom): gioi han thoi gian.
     * Sap xep moi nhat truoc; Pageable gioi han so dong.
     */
    @Query("select m from StockMovement m "
            + "join fetch m.variant v join fetch v.product p join fetch m.createdBy u "
            + "where (:variantId = 0L or v.id = :variantId) "
            + "and (:type = '' or m.movementType = :type) "
            + "and m.createdAt >= :fromTime and m.createdAt < :toTime "
            + "order by m.createdAt desc, m.id desc")
    List<StockMovement> search(@Param("variantId") long variantId,
                               @Param("type") String type,
                               @Param("fromTime") LocalDateTime fromTime,
                               @Param("toTime") LocalDateTime toTime,
                               Pageable pageable);
}