package fr.norsys.renthub.backend.rentals.service;

import fr.norsys.renthub.backend.auth.models.User;
import fr.norsys.renthub.backend.rentals.dtos.PaymentRequestDto;
import fr.norsys.renthub.backend.rentals.dtos.PaymentResponseDto;
import fr.norsys.renthub.backend.rentals.dtos.RentalPaymentSummaryDto;
import fr.norsys.renthub.backend.rentals.enums.PaymentStatus;
import fr.norsys.renthub.backend.rentals.exceptions.PaymentNotFoundException;
import fr.norsys.renthub.backend.rentals.model.Rental;
import fr.norsys.renthub.backend.rentals.model.RentalPayment;
import fr.norsys.renthub.backend.rentals.repository.RentalPaymentRepository;
import fr.norsys.renthub.backend.rentals.repository.RentalRepository;
import fr.norsys.renthub.backend.rentals.exceptions.RentalNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class PaymentService {

    private final RentalPaymentRepository paymentRepository;
    private final RentalRepository rentalRepository;

    @Transactional
    public PaymentResponseDto createPayment(Long rentalId, PaymentRequestDto paymentRequest, User currentUser) {
        Rental rental = rentalRepository.findById(rentalId)
                .orElseThrow(() -> new RentalNotFoundException("Rental not found with ID: " + rentalId));

        validatePaymentAmount(rental, paymentRequest.getAmount());

        RentalPayment payment = RentalPayment.builder()
                .rental(rental)
                .amount(paymentRequest.getAmount())
                .paymentMethod(paymentRequest.getPaymentMethod())
                .reference(paymentRequest.getReference())
                .note(paymentRequest.getNote())
                .paidAt(LocalDateTime.now())
                .receivedBy(currentUser)
                .build();

        RentalPayment savedPayment = paymentRepository.save(payment);
        updateRentalPaymentStatus(rental);

        return buildPaymentResponse(savedPayment, rental);
    }

    public List<PaymentResponseDto> getPaymentsByRental(Long rentalId) {
        List<RentalPayment> payments = paymentRepository.findByRentalIdOrderByPaidAtDesc(rentalId);
        return payments.stream()
                .map(this::buildPaymentResponse)
                .collect(Collectors.toList());
    }

    public RentalPaymentSummaryDto getPaymentSummary(Long rentalId) {
        Rental rental = rentalRepository.findById(rentalId)
                .orElseThrow(() -> new RentalNotFoundException("Rental not found with ID: " + rentalId));

        BigDecimal totalPaid = paymentRepository.calculateTotalPaidAmount(rentalId);
        long paymentsCount = paymentRepository.countPaymentsByRentalId(rentalId);

        return RentalPaymentSummaryDto.builder()
                .rentalId(rentalId)
                .totalAmount(rental.getTotalAmount())
                .paidAmount(totalPaid)
                .remainingAmount(rental.getTotalAmount().subtract(totalPaid))
                .paymentStatus(rental.getPaymentStatus().name())
                .paymentsCount((int) paymentsCount)
                .payments(getPaymentsByRental(rentalId))
                .build();
    }

    @Transactional
    public void deletePayment(Long paymentId) {
        RentalPayment payment = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new PaymentNotFoundException("Payment not found with ID: " + paymentId));
        Rental rental = payment.getRental();
        paymentRepository.delete(payment);
        updateRentalPaymentStatus(rental);
    }

    @Transactional
    public void recomputeRentalPaymentStatus(Long rentalId) {
        Rental rental = rentalRepository.findById(rentalId)
                .orElseThrow(() -> new RentalNotFoundException("Rental not found with ID: " + rentalId));
        updateRentalPaymentStatus(rental);
    }

    private void validatePaymentAmount(Rental rental, BigDecimal amount) {
        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Payment amount must be greater than 0");
        }

        BigDecimal totalPaid = paymentRepository.calculateTotalPaidAmount(rental.getId());
        BigDecimal remainingAmount = rental.getTotalAmount().subtract(totalPaid);

        if (amount.compareTo(remainingAmount) > 0) {
            throw new IllegalArgumentException("Payment amount cannot exceed remaining amount: " + remainingAmount);
        }
    }

    private void updateRentalPaymentStatus(Rental rental) {
        BigDecimal totalPaid = paymentRepository.calculateTotalPaidAmount(rental.getId());
        BigDecimal remainingAmount = rental.getTotalAmount().subtract(totalPaid);

        if (totalPaid.compareTo(BigDecimal.ZERO) == 0) {
            rental.setPaymentStatus(PaymentStatus.UNPAID);
        } else if (remainingAmount.compareTo(BigDecimal.ZERO) == 0) {
            rental.setPaymentStatus(PaymentStatus.PAID);
        } else {
            rental.setPaymentStatus(PaymentStatus.PARTIALLY_PAID);
        }

        rental.setRemainingAmount(remainingAmount);
        rentalRepository.save(rental);
    }

    private PaymentResponseDto buildPaymentResponse(RentalPayment payment) {
        return buildPaymentResponse(payment, payment.getRental());
    }

    private PaymentResponseDto buildPaymentResponse(RentalPayment payment, Rental rental) {
        BigDecimal totalPaid = paymentRepository.calculateTotalPaidAmount(rental.getId());
        BigDecimal remainingAmount = rental.getTotalAmount().subtract(totalPaid);

        return PaymentResponseDto.builder()
                .id(payment.getId())
                .rentalId(rental.getId())
                .amount(payment.getAmount())
                .paymentMethod(payment.getPaymentMethod())
                .reference(payment.getReference())
                .note(payment.getNote())
                .paidAt(payment.getPaidAt())
                .receivedBy(payment.getReceivedBy() != null ? payment.getReceivedBy().getKeycloakId() : null)
                .totalAmount(rental.getTotalAmount())
                .paidAmount(totalPaid)
                .remainingAmount(remainingAmount)
                .paymentStatus(rental.getPaymentStatus().name())
                .build();
    }
}
