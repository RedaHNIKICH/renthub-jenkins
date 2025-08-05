package fr.norsys.renthub.backend.notifications.scheduler;

import fr.norsys.renthub.backend.maintenances.enums.MaintenanceStatus;
import fr.norsys.renthub.backend.maintenances.model.Maintenance;
import fr.norsys.renthub.backend.maintenances.repository.MaintenanceRepository;
import fr.norsys.renthub.backend.notifications.dto.MaintenanceReminderNotification;
import fr.norsys.renthub.backend.notifications.service.MaintenanceReminderPublisher;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
@Slf4j
@EnableScheduling
public class MaintenanceReminderScheduler {

    private final MaintenanceRepository maintenanceRepository;
    private final MaintenanceReminderPublisher reminderPublisher;

    @Scheduled(fixedRate = 3600000)
    @Transactional
    public void checkUpcomingMaintenances() {
        log.info("Starting maintenance reminder check...");
        
        try {
            LocalDateTime now = LocalDateTime.now();
            LocalDateTime fortyEightHoursLater = now.plusHours(48);
            
            List<Maintenance> upcomingMaintenances = maintenanceRepository
                    .findUpcomingMaintenances(now, fortyEightHoursLater, MaintenanceStatus.SCHEDULED);
            
            if (upcomingMaintenances.isEmpty()) {
                log.info("No upcoming maintenances found in the next 48 hours");
                return;
            }
            
            Map<LocalDateTime, List<Maintenance>> groupedByDate = upcomingMaintenances.stream()
                    .collect(Collectors.groupingBy(Maintenance::getScheduledDate));
            
            for (Map.Entry<LocalDateTime, List<Maintenance>> entry : groupedByDate.entrySet()) {
                List<Maintenance> maintenances = entry.getValue();
                int totalVehicles = maintenances.stream()
                        .mapToInt(m -> m.getVehicles() != null ? m.getVehicles().size() : 0)
                        .sum();
                
                List<Long> maintenanceIds = maintenances.stream()
                        .map(Maintenance::getId)
                        .collect(Collectors.toList());
                
                MaintenanceReminderNotification notification = 
                        MaintenanceReminderNotification.createReminder(
                                maintenanceIds, 
                                totalVehicles, 
                                entry.getKey()
                        );
                
                reminderPublisher.publishReminder(notification);
                
                maintenances.forEach(maintenance -> {
                    maintenance.setReminderSent(true);
                    maintenanceRepository.save(maintenance);
                });
                
                log.info("Sent reminder for {} maintenances with {} vehicles scheduled for {}", 
                        maintenances.size(), totalVehicles, entry.getKey());
            }
            
        } catch (Exception e) {
            log.error("Error during maintenance reminder check: {}", e.getMessage(), e);
        }
    }
}