package fr.norsys.renthub.backend.contracts.repository;

import fr.norsys.renthub.backend.contracts.model.Contract;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
@Repository
public interface ContractRepository extends JpaRepository<Contract, Long> {
    List<Contract> findByIsArchivedFalse();
}


