package fr.norsys.renthub.backend.contracts.repository;

import fr.norsys.renthub.backend.contracts.model.Contract;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
@Repository
public interface ContractRepository extends JpaRepository<Contract, Long> {
    Optional<Contract> findByReference(String reference);
    List<Contract> findByIsArchivedFalse();
    List<Contract> findByIsArchivedTrue();
    List<Contract> findByRentalIdAndIsArchivedFalse(Long rentalId);
    long countByIsArchivedFalse();
    long countByIsArchivedTrue();

}


