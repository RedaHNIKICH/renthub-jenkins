package fr.norsys.renthub.backend.maintenances.repository;

import fr.norsys.renthub.backend.maintenances.model.PaymentDocument;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PaymentDocumentRepository extends JpaRepository<PaymentDocument, Long> {

    @Query("SELECT pd FROM PaymentDocument pd WHERE pd.maintenance.id = :maintenanceId")
    List<PaymentDocument> findByMaintenanceId(@Param("maintenanceId") Long maintenanceId);

}