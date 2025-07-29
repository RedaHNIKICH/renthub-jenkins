package fr.norsys.renthub.backend.providers.repository;

import fr.norsys.renthub.backend.providers.model.Provider;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;


@Repository
public interface ProviderRepository extends JpaRepository<Provider, Long> {
    boolean existsByEmail(String email);
    boolean existsByPhone(String phone);
}