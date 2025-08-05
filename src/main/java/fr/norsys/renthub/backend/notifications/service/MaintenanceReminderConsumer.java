package fr.norsys.renthub.backend.notifications.service;

import fr.norsys.renthub.backend.notifications.config.RabbitMQConfig;
import fr.norsys.renthub.backend.notifications.dto.MaintenanceReminderNotification;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class MaintenanceReminderConsumer {

    private final WebSocketNotificationService webSocketNotificationService;

    @RabbitListener(queues = RabbitMQConfig.MAINTENANCE_REMINDER_QUEUE)
    public void handleMaintenanceReminder(MaintenanceReminderNotification notification) {
        try {
            log.info("Received maintenance reminder from queue: {} vehicles, notification ID: {}", 
                    notification.getVehicleCount(), notification.getId());
            
            webSocketNotificationService.sendMaintenanceReminder(notification);
            
            log.info("Successfully processed maintenance reminder notification: {}", notification.getId());
        } catch (Exception e) {
            log.error("Failed to process maintenance reminder notification {}: {}", 
                    notification.getId(), e.getMessage(), e);
        }
    }
}