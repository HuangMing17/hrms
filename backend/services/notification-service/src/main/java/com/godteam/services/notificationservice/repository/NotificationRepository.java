package com.godteam.services.notificationservice.repository;

import com.godteam.services.notificationservice.entity.Notification;
import com.godteam.services.notificationservice.enums.NotificationType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;

@Repository
public interface NotificationRepository extends JpaRepository<Notification, Long> {

    @Query("SELECT n FROM Notification n WHERE (n.deleted = false OR n.deleted IS NULL) ORDER BY n.createdAt DESC")
    Page<Notification> findAllNotDeleted(Pageable pageable);

    @Query("SELECT n FROM Notification n WHERE n.recipientId = :recipientId AND (n.deleted = false OR n.deleted IS NULL) ORDER BY n.createdAt DESC")
    Page<Notification> findByRecipient(@Param("recipientId") Long recipientId, Pageable pageable);

    @Query("SELECT n FROM Notification n WHERE n.recipientId = :recipientId AND n.isRead = false AND (n.deleted = false OR n.deleted IS NULL) ORDER BY n.createdAt DESC")
    Page<Notification> findUnreadByRecipient(@Param("recipientId") Long recipientId, Pageable pageable);

    @Query("SELECT n FROM Notification n WHERE n.recipientId = :recipientId AND n.type = :type AND (n.deleted = false OR n.deleted IS NULL) ORDER BY n.createdAt DESC")
    Page<Notification> findByRecipientAndType(@Param("recipientId") Long recipientId,
                                              @Param("type") NotificationType type,
                                              Pageable pageable);

    @Query("SELECT n FROM Notification n WHERE (n.deleted = false OR n.deleted IS NULL) AND n.createdAt >= :from ORDER BY n.createdAt DESC")
    Page<Notification> findByCreatedAtGreaterThanEqual(@Param("from") LocalDateTime from, Pageable pageable);

    @Query("SELECT n FROM Notification n WHERE (n.deleted = false OR n.deleted IS NULL) AND n.createdAt <= :to ORDER BY n.createdAt DESC")
    Page<Notification> findByCreatedAtLessThanEqual(@Param("to") LocalDateTime to, Pageable pageable);

    @Query("SELECT n FROM Notification n WHERE (n.deleted = false OR n.deleted IS NULL) AND n.createdAt >= :from AND n.createdAt <= :to ORDER BY n.createdAt DESC")
    Page<Notification> findByCreatedAtBetween(@Param("from") LocalDateTime from, 
                                             @Param("to") LocalDateTime to, 
                                             Pageable pageable);
}
