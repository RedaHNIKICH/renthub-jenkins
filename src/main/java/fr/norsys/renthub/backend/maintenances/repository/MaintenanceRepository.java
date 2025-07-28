package fr.norsys.renthub.backend.maintenances.repository;

import fr.norsys.renthub.backend.maintenances.model.Maintenance;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface MaintenanceRepository extends JpaRepository<Maintenance, Long> {
}