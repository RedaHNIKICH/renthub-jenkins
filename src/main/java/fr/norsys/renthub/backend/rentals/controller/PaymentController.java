package fr.norsys.renthub.backend.rentals.controller;

import fr.norsys.renthub.backend.auth.models.User;
import fr.norsys.renthub.backend.rentals.dtos.PaymentRequestDto;
import fr.norsys.renthub.backend.rentals.dtos.PaymentResponseDto;
import fr.norsys.renthub.backend.rentals.dtos.RentalPaymentSummaryDto;
import fr.norsys.renthub.backend.rentals.service.PaymentService;
import fr.norsys.renthub.backend.rentals.exceptions.PaymentNotFoundException;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/v1/api/rental")
@RequiredArgsConstructor
public class PaymentController {

    private final PaymentService paymentService;

    @PostMapping("/{rentalId}/payments")
    @PreAuthorize("hasAnyRole('ADMIN', 'USER')")
    public ResponseEntity<PaymentResponseDto> createPayment(
            @PathVariable Long rentalId,
            @Valid @RequestBody PaymentRequestDto paymentRequest,
            @AuthenticationPrincipal User currentUser) {
        
        PaymentResponseDto payment = paymentService.createPayment(rentalId, paymentRequest, currentUser);
        return ResponseEntity.status(HttpStatus.CREATED).body(payment);
    }

    @GetMapping("/{rentalId}/payments")
    @PreAuthorize("hasAnyRole('ADMIN', 'USER')")
    public ResponseEntity<List<PaymentResponseDto>> getPaymentsByRental(@PathVariable Long rentalId) {
        List<PaymentResponseDto> payments = paymentService.getPaymentsByRental(rentalId);
        return ResponseEntity.ok(payments);
    }

    @GetMapping("/{rentalId}/payments/summary")
    @PreAuthorize("hasAnyRole('ADMIN', 'USER')")
    public ResponseEntity<RentalPaymentSummaryDto> getPaymentSummary(@PathVariable Long rentalId) {
        RentalPaymentSummaryDto summary = paymentService.getPaymentSummary(rentalId);
        return ResponseEntity.ok(summary);
    }

    @DeleteMapping("/payments/{paymentId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'USER')")
    public ResponseEntity<Void> deletePayment(@PathVariable Long paymentId) {
        try {
            paymentService.deletePayment(paymentId);
            return ResponseEntity.noContent().build();
        } catch (PaymentNotFoundException ex) {
            return ResponseEntity.notFound().build();
        }
    }
}
