package fr.norsys.renthub.backend.rentals.repository;

import fr.norsys.renthub.backend.rentals.model.Rental;
import fr.norsys.renthub.backend.rentals.enums.RentalStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface RentalRepository extends JpaRepository<Rental, Long> {

    List<Rental> findByIsArchivedFalse();

    List<Rental> findByIsArchivedTrue();

    Optional<Rental> findByIdAndIsArchivedTrue(Long id);

    Long countByIsArchivedFalse();

    Long countByIsArchivedTrue();

    List<Rental> findByClientId(Long clientId);

    List<Rental> findByVehicleId(Long vehicleId);

    List<Rental> findByRentalStatus(RentalStatus rentalStatus);

    @Query("SELECT r FROM Rental r WHERE r.vehicle.id = :vehicleId " +
            "AND r.isArchived = false " +
            "AND (r.rentalStatus = 'CONFIRMED' OR r.rentalStatus = 'IN_PROGRESS' OR r.rentalStatus = 'OVERDUE') " +
            "AND NOT (r.endDate <= :startDate OR r.startDate >= :endDate)")
    List<Rental> findOverlappingRentalsForCreation(
            @Param("vehicleId") Long vehicleId,
            @Param("startDate") LocalDateTime startDate,
            @Param("endDate") LocalDateTime endDate
    );

    @Query("SELECT r FROM Rental r WHERE r.vehicle.id = :vehicleId " +
            "AND r.id != :excludeRentalId " +
            "AND r.isArchived = false " +
            "AND (r.rentalStatus = 'CONFIRMED' OR r.rentalStatus = 'IN_PROGRESS' OR r.rentalStatus = 'OVERDUE') " +
            "AND NOT (r.endDate <= :startDate OR r.startDate >= :endDate)")
    List<Rental> findOverlappingRentals(
            @Param("vehicleId") Long vehicleId,
            @Param("startDate") LocalDateTime startDate,
            @Param("endDate") LocalDateTime endDate,
            @Param("excludeRentalId") Long excludeRentalId
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT r FROM Rental r WHERE r.vehicle.id = :vehicleId " +
            "AND r.isArchived = false " +
            "AND (r.rentalStatus = 'CONFIRMED' OR r.rentalStatus = 'IN_PROGRESS' OR r.rentalStatus = 'OVERDUE') " +
            "AND NOT (r.endDate <= :startDate OR r.startDate >= :endDate)")
    List<Rental> findOverlappingRentalsForCreationWithLock(
            @Param("vehicleId") Long vehicleId,
            @Param("startDate") LocalDateTime startDate,
            @Param("endDate") LocalDateTime endDate
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT r FROM Rental r WHERE r.vehicle.id = :vehicleId " +
            "AND r.id != :excludeRentalId " +
            "AND r.isArchived = false " +
            "AND (r.rentalStatus = 'CONFIRMED' OR r.rentalStatus = 'IN_PROGRESS' OR r.rentalStatus = 'OVERDUE') " +
            "AND NOT (r.endDate <= :startDate OR r.startDate >= :endDate)")
    List<Rental> findOverlappingRentalsWithLock(
            @Param("vehicleId") Long vehicleId,
            @Param("startDate") LocalDateTime startDate,
            @Param("endDate") LocalDateTime endDate,
            @Param("excludeRentalId") Long excludeRentalId
    );
    @Query("SELECT COUNT(r) FROM Rental r WHERE r.isArchived = false " +
            "AND (r.rentalStatus = 'CONFIRMED' OR r.rentalStatus = 'IN_PROGRESS') " +
            "AND r.endDate >= :currentDate")
    Long countActiveRentals(@Param("currentDate") LocalDateTime currentDate);

}