package fr.norsys.renthub.backend.clients.repositories;

import fr.norsys.renthub.backend.clients.model.Client;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

@Repository
public interface ClientRepository extends JpaRepository<Client, Long> {

    @Query("SELECT COUNT(c) FROM Client c WHERE c.archived = false")
    long countActiveClients();

    @Query("SELECT COUNT(i) FROM Individual i WHERE i.archived = false")
    long countActiveIndividuals();

    @Query("SELECT COUNT(l) FROM LegalEntity l WHERE l.archived = false")
    long countActiveLegalEntities();
}