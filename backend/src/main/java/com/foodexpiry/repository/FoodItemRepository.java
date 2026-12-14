package com.foodexpiry.repository;

import com.foodexpiry.entity.Disposition;
import com.foodexpiry.entity.FoodItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface FoodItemRepository extends JpaRepository<FoodItem, Long> {

    Optional<FoodItem> findByIdAndUserId(Long id, Long userId);

    @Query("""
            select f from FoodItem f left join fetch f.category
            where f.user.id = :userId
            order by f.expiryDate asc
            """)
    List<FoodItem> findAllByUser(@Param("userId") Long userId);

    @Query("""
            select f from FoodItem f left join fetch f.category
            where f.user.id = :userId and f.disposition = :disposition
            order by f.expiryDate asc
            """)
    List<FoodItem> findByUserAndDisposition(@Param("userId") Long userId,
                                            @Param("disposition") Disposition disposition);

    /** Active items that are expired or expiring on/before the given date. */
    @Query("""
            select f from FoodItem f
            where f.user.id = :userId and f.disposition = com.foodexpiry.entity.Disposition.ACTIVE
              and f.expiryDate <= :limit
            order by f.expiryDate asc
            """)
    List<FoodItem> findActiveExpiringOnOrBefore(@Param("userId") Long userId, @Param("limit") LocalDate limit);

    @Modifying
    @Query("delete from FoodItem f where f.user.id = :userId")
    void deleteAllByUserId(@Param("userId") Long userId);

    @Modifying
    @Query("update FoodItem f set f.category = null where f.category.id = :categoryId")
    void clearCategory(@Param("categoryId") Long categoryId);
}
