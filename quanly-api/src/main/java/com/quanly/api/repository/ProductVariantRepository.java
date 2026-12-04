package com.quanly.api.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.quanly.api.entity.ProductVariant;

import jakarta.persistence.LockModeType;

public interface ProductVariantRepository extends JpaRepository<ProductVariant, Long> {

    Optional<ProductVariant> findBySku(String sku);

    boolean existsBySku(String sku);

    boolean existsBySkuAndIdNot(String sku, Long id);

    boolean existsByProductIdAndColorAndSize(Long productId, String color, String size);

    boolean existsByProductIdAndColorAndSizeAndIdNot(Long productId, String color, String size, Long id);

    List<ProductVariant> findByProductIdOrderByColorAscSizeAsc(Long productId);

    /**
     * keyword: "" = khong loc; khop SKU, mau, co hoac ten san pham.
     * productId: 0 = moi san pham.
     * activeMode: 0 = tat ca, 1 = dang kinh doanh, 2 = da ngung kinh doanh.
     * lowStockOnly: true = chi lay bien the co ton kho nho hon hoac bang nguong canh bao.
     */
    @Query("select v from ProductVariant v join fetch v.product p "
            + "where (lower(v.sku) like lower(concat('%', :keyword, '%')) "
            + "or lower(v.color) like lower(concat('%', :keyword, '%')) "
            + "or lower(v.size) like lower(concat('%', :keyword, '%')) "
            + "or lower(p.name) like lower(concat('%', :keyword, '%'))) "
            + "and (:productId = 0L or p.id = :productId) "
            + "and (:activeMode = 0 or (:activeMode = 1 and v.active = true) "
            + "or (:activeMode = 2 and v.active = false)) "
            + "and (:lowStockOnly = false or v.stockQuantity <= v.lowStockThreshold) "
            + "order by p.name asc, v.color asc, v.size asc, v.id asc")
    List<ProductVariant> search(@Param("keyword") String keyword,
                                @Param("productId") long productId,
                                @Param("activeMode") int activeMode,
                                @Param("lowStockOnly") boolean lowStockOnly);

    /** Doc bien the va KHOA dong nay cho den khi transaction ket thuc (SELECT ... FOR UPDATE). */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select v from ProductVariant v where v.id = :id")
    Optional<ProductVariant> findByIdForUpdate(@Param("id") Long id);

    /**
     * Cap nhat ton kho CHI KHI ton kho hien tai van bang gia tri vua doc (before).
     * Tra ve so dong da cap nhat: 1 la thanh cong, 0 la ton kho vua bi thay doi.
     */
    @Modifying(flushAutomatically = true)
    @Query("update ProductVariant v set v.stockQuantity = :after "
            + "where v.id = :id and v.stockQuantity = :before")
    int updateStock(@Param("id") Long id,
                    @Param("before") int before,
                    @Param("after") int after);
}