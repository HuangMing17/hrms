package com.godteam.services.notificationservice.service;

import jakarta.mail.*;
import jakarta.mail.search.FlagTerm;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Properties;

/**
 * Service to read emails from IMAP server
 */
@Slf4j
@Service
public class EmailReaderService {

    @Value("${email.imap.host:imap.gmail.com}")
    private String imapHost;

    @Value("${email.imap.port:993}")
    private int imapPort;

    @Value("${email.imap.username:}")
    private String imapUsername;

    @Value("${email.imap.password:}")
    private String imapPassword;

    /**
     * Get unread emails from INBOX
     */
    public List<EmailMessage> getUnreadEmails() {
        List<EmailMessage> emails = new ArrayList<>();

        if (imapUsername == null || imapUsername.isEmpty() ||
                imapPassword == null || imapPassword.isEmpty()) {
            log.warn("IMAP credentials not configured, skipping email reading");
            return emails;
        }

        Store store = null;
        Folder inbox = null;

        try {
            // Setup properties
            Properties properties = new Properties();
            properties.put("mail.store.protocol", "imap");
            properties.put("mail.imap.host", imapHost);
            properties.put("mail.imap.port", String.valueOf(imapPort));
            properties.put("mail.imap.ssl.enable", "true");
            properties.put("mail.imap.ssl.trust", imapHost);

            // Get session
            Session session = Session.getDefaultInstance(properties);

            // Connect to store
            store = session.getStore("imap");
            store.connect(imapHost, imapPort, imapUsername, imapPassword);
            log.debug("Connected to IMAP server: {}", imapHost);

            // Get INBOX folder
            inbox = store.getFolder("INBOX");
            inbox.open(Folder.READ_WRITE);

            // Search for unread messages
            Message[] messages = inbox.search(new FlagTerm(new Flags(Flags.Flag.SEEN), false));

            log.info("Found {} unread email(s)", messages.length);

            // Process each message
            for (Message message : messages) {
                try {
                    EmailMessage emailMessage = extractEmailMessage(message);
                    emails.add(emailMessage);
                    log.debug("Extracted email: messageId={}, from={}, subject={}",
                            emailMessage.getMessageId(), emailMessage.getFrom(), emailMessage.getSubject());
                } catch (Exception e) {
                    log.error("Failed to extract email message: {}", e.getMessage(), e);
                }
            }

        } catch (Exception e) {
            log.error("Failed to read emails from IMAP: {}", e.getMessage(), e);
        } finally {
            try {
                if (inbox != null && inbox.isOpen()) {
                    inbox.close(false);
                }
                if (store != null && store.isConnected()) {
                    store.close();
                }
            } catch (MessagingException e) {
                log.error("Error closing IMAP connection: {}", e.getMessage(), e);
            }
        }

        return emails;
    }

    /**
     * Mark email as read
     */
    public void markAsRead(String messageId) {
        // This will be called after processing to mark email as SEEN
        // Implementation can be added if needed
        log.debug("Marking email as read: {}", messageId);
    }

    /**
     * Extract email message details
     */
    private EmailMessage extractEmailMessage(Message message) throws MessagingException, java.io.IOException {
        String messageId = getMessageId(message);
        String from = message.getFrom()[0].toString();
        String subject = message.getSubject();
        String content = getTextContent(message);

        return EmailMessage.builder()
                .messageId(messageId)
                .from(from)
                .subject(subject)
                .content(content)
                .receivedDate(message.getReceivedDate())
                .build();
    }

    /**
     * Get message ID
     */
    private String getMessageId(Message message) throws MessagingException {
        String[] messageIds = message.getHeader("Message-ID");
        if (messageIds != null && messageIds.length > 0) {
            return messageIds[0];
        }
        // Fallback: use subject + from + date
        return String.format("%s_%s_%d",
                message.getSubject() != null ? message.getSubject() : "no-subject",
                message.getFrom()[0].toString(),
                message.getReceivedDate() != null ? message.getReceivedDate().getTime() : System.currentTimeMillis());
    }

    /**
     * Get text content from message
     */
    private String getTextContent(Message message) throws MessagingException, java.io.IOException {
        Object content = message.getContent();

        if (content instanceof String) {
            return (String) content;
        } else if (content instanceof Multipart) {
            Multipart multipart = (Multipart) content;
            for (int i = 0; i < multipart.getCount(); i++) {
                BodyPart bodyPart = multipart.getBodyPart(i);
                if (bodyPart.isMimeType("text/plain")) {
                    return (String) bodyPart.getContent();
                } else if (bodyPart.isMimeType("text/html")) {
                    // Extract text from HTML (simple approach)
                    String html = (String) bodyPart.getContent();
                    return html.replaceAll("<[^>]+>", ""); // Remove HTML tags
                }
            }
        }

        return "";
    }

    /**
     * DTO for email message
     */
    @lombok.Data
    @lombok.Builder
    public static class EmailMessage {
        private String messageId;
        private String from;
        private String subject;
        private String content;
        private java.util.Date receivedDate;
    }
}
