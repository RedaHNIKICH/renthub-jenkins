package fr.norsys.renthub.backend.vehicles.repository;

import fr.norsys.renthub.backend.vehicles.model.Vehicle;
import org.springframework.data.jpa.repository.JpaRepository;

public interface VehicleRepository extends JpaRepository<Vehicle, Long> {
}
