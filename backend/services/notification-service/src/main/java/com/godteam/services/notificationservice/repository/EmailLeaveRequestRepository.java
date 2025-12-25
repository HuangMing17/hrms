package com.godteam.services.notificationservice.repository;

import com.godteam.services.notificationservice.entity.EmailLeaveRequest;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface EmailLeaveRequestRepository extends JpaRepository<EmailLeaveRequest, Long> {

    /**
     * Find by email message ID to avoid duplicate processing
     */
    Optional<EmailLeaveRequest> findByEmailMessageId(String emailMessageId);

    /**
     * Check if email message ID already exists
     */
    boolean existsByEmailMessageId(String emailMessageId);

    /**
     * Find by sender email and status
     */
    @Query("SELECT e FROM EmailLeaveRequest e WHERE e.senderEmail = :senderEmail " +
            "AND e.status = :status AND (e.deleted = false OR e.deleted IS NULL)")
    java.util.List<EmailLeaveRequest> findBySenderEmailAndStatus(
            @Param("senderEmail") String senderEmail,
            @Param("status") String status);
}

