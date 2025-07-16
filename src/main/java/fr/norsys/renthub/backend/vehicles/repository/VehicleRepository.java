package fr.norsys.renthub.backend.vehicles.repository;

import fr.norsys.renthub.backend.vehicles.model.Vehicle;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface VehicleRepository extends JpaRepository<Vehicle, Long> {
    Optional<Vehicle> findByIdAndIsArchivedTrue(Long id);
    boolean existsByPlateNumberAndIsArchivedFalse(String plateNumber);
    boolean existsByPlateNumberAndIdNotAndIsArchivedFalse(String plateNumber, Long vehicleId);

}
