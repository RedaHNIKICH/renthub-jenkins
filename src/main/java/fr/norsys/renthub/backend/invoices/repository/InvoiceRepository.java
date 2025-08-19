package fr.norsys.renthub.backend.invoices.repository;

import fr.norsys.renthub.backend.invoices.model.Invoice;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface InvoiceRepository extends JpaRepository<Invoice, Long> {

    List<Invoice> findByRentalIdOrderByVersionDesc(Long rentalId);

    @Query("SELECT i FROM Invoice i WHERE i.rental.id = :rentalId AND i.status != 'CANCELLED'")
    List<Invoice> findActiveInvoicesByRentalId(@Param("rentalId") Long rentalId);

    @Query("SELECT i FROM Invoice i WHERE i.dueDate < :currentDate AND i.status = 'GENERATED'")
    List<Invoice> findOverdueInvoices(@Param("currentDate") LocalDateTime currentDate);

    @Query("SELECT MAX(i.version) FROM Invoice i WHERE i.rental.id = :rentalId")
    Optional<Integer> findMaxVersionByRentalId(@Param("rentalId") Long rentalId);

    @Query("SELECT COUNT(i) FROM Invoice i WHERE DATE(i.issueDate) = DATE(:date)")
    long countByIssueDate(@Param("date") LocalDateTime date);

}