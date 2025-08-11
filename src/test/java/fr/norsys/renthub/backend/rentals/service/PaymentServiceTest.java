package fr.norsys.renthub.backend.rentals.service;

import fr.norsys.renthub.backend.auth.models.User;
import fr.norsys.renthub.backend.rentals.dtos.PaymentRequestDto;
import fr.norsys.renthub.backend.rentals.dtos.PaymentResponseDto;
import fr.norsys.renthub.backend.rentals.dtos.RentalPaymentSummaryDto;
import fr.norsys.renthub.backend.rentals.enums.PaymentMethod;
import fr.norsys.renthub.backend.rentals.enums.PaymentStatus;
import fr.norsys.renthub.backend.rentals.exceptions.PaymentNotFoundException;
import fr.norsys.renthub.backend.rentals.exceptions.RentalNotFoundException;
import fr.norsys.renthub.backend.rentals.model.Rental;
import fr.norsys.renthub.backend.rentals.model.RentalPayment;
import fr.norsys.renthub.backend.rentals.repository.RentalPaymentRepository;
import fr.norsys.renthub.backend.rentals.repository.RentalRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PaymentServiceTest {

    @Mock
    private RentalPaymentRepository paymentRepository;

    @Mock
    private RentalRepository rentalRepository;

    @InjectMocks
    private PaymentService paymentService;

    private User testUser;
    private Rental testRental;
    private PaymentRequestDto paymentRequest;

    @BeforeEach
    void setUp() {
        testUser = new User();
        testUser.setId(1);
        testUser.setKeycloakId("testuser");

        testRental = new Rental();
        testRental.setId(1L);
        testRental.setTotalAmount(new BigDecimal("1000.00"));
        testRental.setRemainingAmount(new BigDecimal("1000.00"));
        testRental.setPaymentStatus(PaymentStatus.UNPAID);

        paymentRequest = PaymentRequestDto.builder()
                .amount(new BigDecimal("500.00"))
                .paymentMethod(PaymentMethod.CASH)
                .reference("REF001")
                .note("Test payment")
                .build();
    }

    @Test
    void createPayment_ShouldCreatePaymentSuccessfully() {
        when(rentalRepository.findById(1L)).thenReturn(Optional.of(testRental));
        when(paymentRepository.calculateTotalPaidAmount(1L))
                .thenReturn(BigDecimal.ZERO)
                .thenReturn(new BigDecimal("500.00"));
        when(paymentRepository.save(any(RentalPayment.class))).thenAnswer(invocation -> {
            RentalPayment payment = invocation.getArgument(0);
            payment.setId(1L);
            return payment;
        });

        PaymentResponseDto result = paymentService.createPayment(1L, paymentRequest, testUser);

        assertNotNull(result);
        assertEquals(1L, result.getId());
        assertEquals(0, result.getAmount().compareTo(new BigDecimal("500.00")));
        assertEquals(PaymentMethod.CASH, result.getPaymentMethod());
        assertEquals("REF001", result.getReference());
        assertEquals("testuser", result.getReceivedBy());
        assertEquals(PaymentStatus.PARTIALLY_PAID.name(), result.getPaymentStatus());

        verify(paymentRepository).save(any(RentalPayment.class));
        verify(rentalRepository).save(testRental);
    }

    @Test
    void createPayment_ShouldThrowException_WhenRentalNotFound() {
        when(rentalRepository.findById(1L)).thenReturn(Optional.empty());

        assertThrows(RentalNotFoundException.class, () ->
                paymentService.createPayment(1L, paymentRequest, testUser)
        );

        verify(paymentRepository, never()).save(any());
        verify(rentalRepository, never()).save(any());
    }

    @Test
    void createPayment_ShouldThrowException_WhenAmountExceedsRemaining() {
        when(rentalRepository.findById(1L)).thenReturn(Optional.of(testRental));
        when(paymentRepository.calculateTotalPaidAmount(1L)).thenReturn(BigDecimal.ZERO);

        PaymentRequestDto invalidRequest = PaymentRequestDto.builder()
                .amount(new BigDecimal("1500.00"))
                .paymentMethod(PaymentMethod.CARD)
                .build();

        assertThrows(IllegalArgumentException.class, () ->
                paymentService.createPayment(1L, invalidRequest, testUser)
        );
    }

    @Test
    void createPayment_ShouldUpdateStatusToPaid_WhenFullAmountPaid() {
        when(rentalRepository.findById(1L)).thenReturn(Optional.of(testRental));
        when(paymentRepository.calculateTotalPaidAmount(1L))
                .thenReturn(BigDecimal.ZERO)
                .thenReturn(new BigDecimal("1000.00"));
        when(paymentRepository.save(any(RentalPayment.class))).thenAnswer(invocation -> {
            RentalPayment payment = invocation.getArgument(0);
            payment.setId(1L);
            return payment;
        });

        PaymentRequestDto fullPaymentRequest = PaymentRequestDto.builder()
                .amount(new BigDecimal("1000.00"))
                .paymentMethod(PaymentMethod.CARD)
                .build();

        PaymentResponseDto result = paymentService.createPayment(1L, fullPaymentRequest, testUser);

        assertEquals(PaymentStatus.PAID.name(), result.getPaymentStatus());
        assertEquals(0, result.getRemainingAmount().compareTo(BigDecimal.ZERO));
    }

    @Test
    void deletePayment_ShouldRecomputeStatus() {
        RentalPayment payment = new RentalPayment();
        payment.setId(5L);
        payment.setRental(testRental);
        payment.setAmount(new BigDecimal("300.00"));

        when(paymentRepository.findById(5L)).thenReturn(Optional.of(payment));
        when(paymentRepository.calculateTotalPaidAmount(1L))
                .thenReturn(new BigDecimal("500.00"));

        paymentService.deletePayment(5L);

        verify(paymentRepository).delete(payment);
        verify(rentalRepository).save(testRental);
        assertEquals(PaymentStatus.PARTIALLY_PAID, testRental.getPaymentStatus());
        assertEquals(0, testRental.getRemainingAmount().compareTo(new BigDecimal("500.00")));
    }

    @Test
    void deletePayment_ShouldThrowException_WhenPaymentNotFound() {
        when(paymentRepository.findById(1L)).thenReturn(Optional.empty());

        assertThrows(PaymentNotFoundException.class, () ->
                paymentService.deletePayment(1L)
        );
        verify(paymentRepository, never()).delete(any());
        verify(rentalRepository, never()).save(any());
    }

    @Test
    void getPaymentsByRental_ShouldReturnPaymentsList() {
        RentalPayment payment1 = new RentalPayment();
        payment1.setId(1L);
        payment1.setAmount(new BigDecimal("500.00"));
        payment1.setPaymentMethod(PaymentMethod.CASH);
        payment1.setRental(testRental);

        RentalPayment payment2 = new RentalPayment();
        payment2.setId(2L);
        payment2.setAmount(new BigDecimal("300.00"));
        payment2.setPaymentMethod(PaymentMethod.CARD);
        payment2.setRental(testRental);

        when(paymentRepository.findByRentalIdOrderByPaidAtDesc(1L))
                .thenReturn(Arrays.asList(payment1, payment2));
        when(paymentRepository.calculateTotalPaidAmount(1L)).thenReturn(new BigDecimal("800.00"));

        List<PaymentResponseDto> result = paymentService.getPaymentsByRental(1L);

        assertEquals(2, result.size());
        assertEquals(1L, result.get(0).getId());
        assertEquals(2L, result.get(1).getId());
    }

    @Test
    void getPaymentSummary_ShouldReturnCorrectSummary() {
        when(rentalRepository.findById(1L)).thenReturn(Optional.of(testRental));
        when(paymentRepository.calculateTotalPaidAmount(1L)).thenReturn(new BigDecimal("600.00"));
        when(paymentRepository.countPaymentsByRentalId(1L)).thenReturn(2L);
        when(paymentRepository.findByRentalIdOrderByPaidAtDesc(1L)).thenReturn(Arrays.asList());

        RentalPaymentSummaryDto result = paymentService.getPaymentSummary(1L);

        assertEquals(1L, result.getRentalId());
        assertEquals(0, result.getTotalAmount().compareTo(new BigDecimal("1000.00")));
        assertEquals(0, result.getPaidAmount().compareTo(new BigDecimal("600.00")));
        assertEquals(0, result.getRemainingAmount().compareTo(new BigDecimal("400.00")));
        assertEquals(2, result.getPaymentsCount());
    }

    @Test
    void recomputeRentalPaymentStatus_ShouldSetUnpaid_WhenNoPayments() {
        when(rentalRepository.findById(1L)).thenReturn(Optional.of(testRental));
        when(paymentRepository.calculateTotalPaidAmount(1L)).thenReturn(BigDecimal.ZERO);

        paymentService.recomputeRentalPaymentStatus(1L);

        assertEquals(PaymentStatus.UNPAID, testRental.getPaymentStatus());
        assertEquals(0, testRental.getRemainingAmount().compareTo(new BigDecimal("1000.00")));
        verify(rentalRepository).save(testRental);
    }

    @Test
    void recomputeRentalPaymentStatus_ShouldSetPartiallyPaid_WhenSomePayments() {
        when(rentalRepository.findById(1L)).thenReturn(Optional.of(testRental));
        when(paymentRepository.calculateTotalPaidAmount(1L)).thenReturn(new BigDecimal("400.00"));

        paymentService.recomputeRentalPaymentStatus(1L);

        assertEquals(PaymentStatus.PARTIALLY_PAID, testRental.getPaymentStatus());
        assertEquals(0, testRental.getRemainingAmount().compareTo(new BigDecimal("600.00")));
        verify(rentalRepository).save(testRental);
    }

    @Test
    void recomputeRentalPaymentStatus_ShouldSetPaid_WhenFullyPaid() {
        when(rentalRepository.findById(1L)).thenReturn(Optional.of(testRental));
        when(paymentRepository.calculateTotalPaidAmount(1L)).thenReturn(new BigDecimal("1000.00"));

        paymentService.recomputeRentalPaymentStatus(1L);

        assertEquals(PaymentStatus.PAID, testRental.getPaymentStatus());
        assertEquals(0, testRental.getRemainingAmount().compareTo(BigDecimal.ZERO));
        verify(rentalRepository).save(testRental);
    }
}
