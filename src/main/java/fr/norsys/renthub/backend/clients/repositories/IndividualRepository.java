package fr.norsys.renthub.backend.clients.repositories;

import fr.norsys.renthub.backend.clients.model.Individual;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface IndividualRepository extends JpaRepository<Individual, Long> {
    boolean existsByCin(String cin);
    boolean existsByPassport(String passport);
    boolean existsByCinAndIdNot(String cin, Long id);
    boolean existsByPassportAndIdNot(String passport, Long id);

    List<Individual> findByArchivedFalse();
    List<Individual> findByArchivedTrue();
}