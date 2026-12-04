package com.quanly.api.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.quanly.api.entity.Product;

public interface ProductRepository extends JpaRepository<Product, Long> {

    boolean existsByCategoryIdAndName(Long categoryId, String name);

    boolean existsByCategoryIdAndNameAndIdNot(Long categoryId, String name, Long id);

    long countByCategoryId(Long categoryId);

    /**
     * keyword: "" = khong loc theo ten.
     * categoryId: 0 = moi danh muc.
     * activeMode: 0 = tat ca, 1 = dang kinh doanh, 2 = da ngung kinh doanh.
     */
    @Query("select p from Product p join fetch p.category c "
            + "where lower(p.name) like lower(concat('%', :keyword, '%')) "
            + "and (:categoryId = 0L or c.id = :categoryId) "
            + "and (:activeMode = 0 or (:activeMode = 1 and p.active = true) "
            + "or (:activeMode = 2 and p.active = false)) "
            + "order by p.name asc, p.id asc")
    List<Product> search(@Param("keyword") String keyword,
                         @Param("categoryId") long categoryId,
                         @Param("activeMode") int activeMode);
}