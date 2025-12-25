package com.godteam.services.notificationservice.scheduler;

import com.godteam.services.notificationservice.service.EmailLeaveParserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Scheduler to process emails periodically
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class EmailProcessingScheduler {

    private final EmailLeaveParserService emailLeaveParserService;

    /**
     * Process unread emails every 1 minute
     * Cron format: second minute hour day month weekday
     */
    @Scheduled(fixedRate = 60000) // Every 60 seconds (1 minute)
    public void processUnreadEmails() {
        try {
            log.debug("Scheduled task: Processing unread emails...");
            emailLeaveParserService.processUnreadEmails();
        } catch (Exception e) {
            log.error("Error in scheduled email processing task: {}", e.getMessage(), e);
        }
    }
}

