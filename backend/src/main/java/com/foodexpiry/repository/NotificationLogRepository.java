package com.foodexpiry.repository;

import com.foodexpiry.entity.AlertType;
import com.foodexpiry.entity.NotificationChannelType;
import com.foodexpiry.entity.NotificationLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface NotificationLogRepository extends JpaRepository<NotificationLog, Long> {

    Optional<NotificationLog> findByFoodItemIdAndAlertTypeAndChannel(Long foodItemId, AlertType alertType,
                                                                    NotificationChannelType channel);

    @Query("""
            select n from NotificationLog n join fetch n.foodItem
            where n.user.id = :userId order by n.sentAt desc
            """)
    List<NotificationLog> findRecentForUser(@Param("userId") Long userId,
                                            org.springframework.data.domain.Pageable pageable);

    @Modifying
    @Query("delete from NotificationLog n where n.user.id = :userId")
    void deleteAllByUserId(@Param("userId") Long userId);

    @Modifying
    @Query("delete from NotificationLog n where n.foodItem.id = :foodItemId")
    void deleteByFoodItemId(@Param("foodItemId") Long foodItemId);
}
