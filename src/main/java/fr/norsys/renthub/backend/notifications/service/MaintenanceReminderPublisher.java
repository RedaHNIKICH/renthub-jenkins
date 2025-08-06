package fr.norsys.renthub.backend.notifications.service;

import fr.norsys.renthub.backend.notifications.config.RabbitMQConfig;
import fr.norsys.renthub.backend.notifications.dto.MaintenanceReminderNotification;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class MaintenanceReminderPublisher {

    private final RabbitTemplate rabbitTemplate;

    public void publishReminder(MaintenanceReminderNotification notification) {
        try {
            rabbitTemplate.convertAndSend(
                    RabbitMQConfig.MAINTENANCE_EXCHANGE,
                    RabbitMQConfig.MAINTENANCE_REMINDER_ROUTING_KEY,
                    notification
            );
            log.info("Published maintenance reminder for {} vehicles with ID: {}", 
                    notification.getVehicleCount(), notification.getId());
        } catch (Exception e) {
            log.error("Failed to publish maintenance reminder: {}", e.getMessage(), e);
        }
    }
}