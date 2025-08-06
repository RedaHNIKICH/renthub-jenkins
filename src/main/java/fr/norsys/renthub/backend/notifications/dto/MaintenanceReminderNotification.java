package fr.norsys.renthub.backend.notifications.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MaintenanceReminderNotification {
    
    private String id;
    private String type;
    private Integer vehicleCount;
    private List<Long> maintenanceIds;
    private LocalDateTime scheduledDate;
    private LocalDateTime timestamp;
    
    public static MaintenanceReminderNotification createReminder(List<Long> maintenanceIds, 
                                                                Integer vehicleCount, 
                                                                LocalDateTime scheduledDate) {
        return MaintenanceReminderNotification.builder()
                .id(UUID.randomUUID().toString())
                .type("MAINTENANCE_REMINDER")
                .vehicleCount(vehicleCount)
                .maintenanceIds(maintenanceIds)
                .scheduledDate(scheduledDate)
                .timestamp(LocalDateTime.now())
                .build();
    }
}