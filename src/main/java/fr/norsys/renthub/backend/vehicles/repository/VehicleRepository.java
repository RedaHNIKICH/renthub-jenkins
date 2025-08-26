package fr.norsys.renthub.backend.vehicles.repository;

import fr.norsys.renthub.backend.vehicles.enums.VehicleStatus;
import fr.norsys.renthub.backend.vehicles.model.Vehicle;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface VehicleRepository extends JpaRepository<Vehicle, Long> {
    Optional<Vehicle> findByPlateNumber(String plateNumber);
    Optional<Vehicle> findByIdAndIsArchivedTrue(Long id);
    boolean existsByPlateNumberAndIsArchivedFalse(String plateNumber);
    boolean existsByPlateNumberAndIdNotAndIsArchivedFalse(String plateNumber, Long vehicleId);
    List<Vehicle> findByIsArchivedTrue();
    List<Vehicle> findByIsArchivedFalse();
    long countByIsArchivedFalse();
    long countByStatusAndIsArchivedFalse(VehicleStatus status);
    long countByIsArchivedTrue();
    List<Vehicle> findByStatusAndIsArchivedFalse(VehicleStatus status);
}