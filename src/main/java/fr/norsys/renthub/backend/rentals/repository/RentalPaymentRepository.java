package fr.norsys.renthub.backend.rentals.repository;

import fr.norsys.renthub.backend.rentals.model.RentalPayment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;

@Repository
public interface RentalPaymentRepository extends JpaRepository<RentalPayment, Long> {

    List<RentalPayment> findByRentalIdOrderByPaidAtDesc(Long rentalId);

    @Query("SELECT COALESCE(SUM(p.amount), 0) FROM RentalPayment p WHERE p.rental.id = :rentalId")
    BigDecimal calculateTotalPaidAmount(@Param("rentalId") Long rentalId);

    @Query("SELECT COUNT(p) FROM RentalPayment p WHERE p.rental.id = :rentalId")
    long countPaymentsByRentalId(@Param("rentalId") Long rentalId);
}
