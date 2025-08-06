package fr.norsys.renthub.backend.notifications.service;

import fr.norsys.renthub.backend.notifications.dto.MaintenanceReminderNotification;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.messaging.simp.user.SimpUserRegistry;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class WebSocketNotificationService {

    private final SimpMessagingTemplate messagingTemplate;
    private final SimpUserRegistry userRegistry;

    public void sendMaintenanceReminder(MaintenanceReminderNotification notification) {
        try {
            messagingTemplate.convertAndSend("/topic/maintenance-reminders", notification);
            log.info("Sent maintenance reminder via WebSocket to {} connected users. Notification ID: {}", 
                    userRegistry.getUserCount(), notification.getId());
        } catch (Exception e) {
            log.error("Failed to send WebSocket notification: {}", e.getMessage(), e);
        }
    }

    public void sendToUser(String username, MaintenanceReminderNotification notification) {
        try {
            messagingTemplate.convertAndSendToUser(username, "/queue/notifications", notification);
            log.info("Sent maintenance reminder to user: {} with notification ID: {}", 
                    username, notification.getId());
        } catch (Exception e) {
            log.error("Failed to send WebSocket notification to user {}: {}", username, e.getMessage(), e);
        }
    }
}