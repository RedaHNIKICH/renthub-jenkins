package fr.norsys.renthub.backend.rentals.repository;

import fr.norsys.renthub.backend.rentals.model.Rental;
import fr.norsys.renthub.backend.rentals.enums.RentalStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface RentalRepository extends JpaRepository<Rental, Long> {
    
    @Query("SELECT r FROM Rental r WHERE r.client.id = :clientId")
    List<Rental> findByClientId(@Param("clientId") Long clientId);
    
    @Query("SELECT r FROM Rental r WHERE r.vehicle.id = :vehicleId")
    List<Rental> findByVehicleId(@Param("vehicleId") Long vehicleId);
    
    @Query("SELECT r FROM Rental r WHERE r.rentalStatus = :status")
    List<Rental> findByRentalStatus(@Param("status") RentalStatus status);
    
    @Query("SELECT r FROM Rental r WHERE r.startDate BETWEEN :startDate AND :endDate")
    List<Rental> findByDateRange(@Param("startDate") LocalDateTime startDate, @Param("endDate") LocalDateTime endDate);
    
    @Query("SELECT r FROM Rental r WHERE r.vehicle.id = :vehicleId AND r.startDate <= :endDate AND r.endDate >= :startDate AND r.id != :excludeRentalId")
    List<Rental> findOverlappingRentals(@Param("vehicleId") Long vehicleId, @Param("startDate") LocalDateTime startDate, @Param("endDate") LocalDateTime endDate, @Param("excludeRentalId") Long excludeRentalId);
    
    @Query("SELECT r FROM Rental r WHERE r.vehicle.id = :vehicleId AND r.startDate <= :endDate AND r.endDate >= :startDate")
    List<Rental> findOverlappingRentalsForCreation(@Param("vehicleId") Long vehicleId, @Param("startDate") LocalDateTime startDate, @Param("endDate") LocalDateTime endDate);
    
    List<Rental> findByIsArchivedTrue();
    List<Rental> findByIsArchivedFalse();
    long countByIsArchivedFalse();
    long countByIsArchivedTrue();
    Optional<Rental> findByIdAndIsArchivedTrue(Long id);
} 