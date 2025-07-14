package fr.norsys.renthub.backend.vehicles.repository;

import fr.norsys.renthub.backend.vehicles.model.Image;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ImageRepository extends JpaRepository<Image, Long> {
}
