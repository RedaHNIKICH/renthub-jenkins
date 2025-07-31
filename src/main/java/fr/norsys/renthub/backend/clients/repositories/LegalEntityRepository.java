package fr.norsys.renthub.backend.clients.repositories;

import fr.norsys.renthub.backend.clients.model.LegalEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface LegalEntityRepository extends JpaRepository<LegalEntity, Long> {
    boolean existsByTaxId(String taxId);
    boolean existsByTradeRegister(String tradeRegister);
    boolean existsByTaxIdAndIdNot(String taxId, Long id);
    boolean existsByTradeRegisterAndIdNot(String tradeRegister, Long id);

    List<LegalEntity> findByArchivedFalse();
    List<LegalEntity> findByArchivedTrue();
}