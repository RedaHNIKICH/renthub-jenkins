package fr.norsys.renthub.backend.vehicles.repository;

import fr.norsys.renthub.backend.vehicles.model.Image;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ImageRepository extends JpaRepository<Image, Long> {
    List<Image> findByVehicleId(Long vehicleId);
}