package fr.norsys.renthub.backend.providers.repository;

import fr.norsys.renthub.backend.providers.model.Provider;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;


@Repository
public interface ProviderRepository extends JpaRepository<Provider, Long> {
    boolean existsByEmail(String email);
    boolean existsByPhone(String phone);
    
    // Méthodes d'archivage
    List<Provider> findByIsArchivedTrue();
    List<Provider> findByIsArchivedFalse();
    long countByIsArchivedFalse();
    long countByIsArchivedTrue();
    Optional<Provider> findByIdAndIsArchivedTrue(Long id);
}