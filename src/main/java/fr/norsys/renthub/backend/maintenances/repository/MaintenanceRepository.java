package fr.norsys.renthub.backend.maintenances.repository;

import fr.norsys.renthub.backend.maintenances.enums.MaintenanceStatus;
import fr.norsys.renthub.backend.maintenances.model.Maintenance;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.List;

@Repository
public interface MaintenanceRepository extends JpaRepository<Maintenance, Long> {

    @Query("SELECT m FROM Maintenance m LEFT JOIN FETCH m.providers WHERE m.id = :id")
    Optional<Maintenance> findByIdWithProviders(@Param("id") Long id);

    @Query("SELECT m FROM Maintenance m JOIN m.vehicles v WHERE v.id = :vehicleId")
    List<Maintenance> findByVehicleId(@Param("vehicleId") Long vehicleId);

    @Query("SELECT DISTINCT m FROM Maintenance m LEFT JOIN FETCH m.vehicles " +
           "WHERE m.scheduledDate BETWEEN :startDate AND :endDate " +
           "AND m.status = :status " +
           "AND m.reminderSent = false")
    List<Maintenance> findUpcomingMaintenances(@Param("startDate") LocalDateTime startDate,
                                              @Param("endDate") LocalDateTime endDate,
                                              @Param("status") MaintenanceStatus status);
    List<Maintenance> findByIsArchivedFalse();

    List<Maintenance> findByIsArchivedTrue();

    @Query("SELECT m FROM Maintenance m JOIN m.vehicles v WHERE v.id = :vehicleId AND m.isArchived = false")
    List<Maintenance> findByVehicleIdAndNotArchived(@Param("vehicleId") Long vehicleId);
}