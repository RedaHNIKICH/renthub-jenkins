package fr.norsys.renthub.backend.rentals.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import fr.norsys.renthub.backend.auth.models.User;
import fr.norsys.renthub.backend.rentals.dtos.PaymentRequestDto;
import fr.norsys.renthub.backend.rentals.dtos.PaymentResponseDto;
import fr.norsys.renthub.backend.rentals.dtos.RentalPaymentSummaryDto;
import fr.norsys.renthub.backend.auth.dtos.UserDto;
import fr.norsys.renthub.backend.rentals.enums.PaymentMethod;
import fr.norsys.renthub.backend.rentals.enums.PaymentStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;

@WebMvcTest(PaymentController.class)
class PaymentControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private fr.norsys.renthub.backend.rentals.service.PaymentService paymentService;

    private PaymentResponseDto sampleResponse;

    @BeforeEach
    void setup() {
        sampleResponse = PaymentResponseDto.builder()
                .id(10L)
                .rentalId(1L)
                .amount(new BigDecimal("500.00"))
                .paymentMethod(PaymentMethod.CASH)
                .paidAt(LocalDateTime.now())
                .receivedBy(UserDto.builder()
                        .id(1L)
                        .keycloakId("testuser")
                        .email("test@example.com")
                        .firstName("Test")
                        .lastName("User")
                        .build())
                .paymentStatus(PaymentStatus.PARTIALLY_PAID)
                .build();
    }

    @Test
    @WithMockUser(roles = {"ADMIN"})
    void createPayment_ShouldReturnCreated_WhenValidRequest() throws Exception {
        PaymentRequestDto paymentRequest = PaymentRequestDto.builder()
                .amount(new BigDecimal("500.00"))
                .paymentMethod(PaymentMethod.CASH)
                .build();

        when(paymentService.createPayment(anyLong(), any(PaymentRequestDto.class), any(User.class)))
                .thenReturn(sampleResponse);

        mockMvc.perform(post("/v1/api/rental/1/payments").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(paymentRequest)))
                .andExpect(status().isCreated());
    }

    @Test
    @WithMockUser(roles = {"USER"})
    void createPayment_ShouldReturnCreated_WhenUserRole() throws Exception {
        PaymentRequestDto paymentRequest = PaymentRequestDto.builder()
                .amount(new BigDecimal("300.00"))
                .paymentMethod(PaymentMethod.CARD)
                .build();

        PaymentResponseDto responseForUser = PaymentResponseDto.builder()
                .id(sampleResponse.getId())
                .rentalId(sampleResponse.getRentalId())
                .amount(new BigDecimal("300.00"))
                .paymentMethod(PaymentMethod.CARD)
                .paidAt(sampleResponse.getPaidAt())
                .receivedBy(sampleResponse.getReceivedBy())
                .paymentStatus(sampleResponse.getPaymentStatus())
                .build();

        when(paymentService.createPayment(anyLong(), any(PaymentRequestDto.class), any(User.class)))
                .thenReturn(responseForUser);

        mockMvc.perform(post("/v1/api/rental/1/payments").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(paymentRequest)))
                .andExpect(status().isCreated());
    }

    @Test
    void createPayment_ShouldReturnUnauthorized_WhenNoAuthentication() throws Exception {
        PaymentRequestDto paymentRequest = PaymentRequestDto.builder()
                .amount(new BigDecimal("500.00"))
                .paymentMethod(PaymentMethod.CASH)
                .build();

        mockMvc.perform(post("/v1/api/rental/1/payments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(paymentRequest)))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = {"ADMIN"})
    void createPayment_ShouldReturnBadRequest_WhenInvalidAmount() throws Exception {
        PaymentRequestDto paymentRequest = PaymentRequestDto.builder()
                .amount(new BigDecimal("-100.00"))
                .paymentMethod(PaymentMethod.CASH)
                .build();

        mockMvc.perform(post("/v1/api/rental/1/payments").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(paymentRequest)))
                .andExpect(status().isBadRequest());
    }

    @Test
    @WithMockUser(roles = {"ADMIN"})
    void getPaymentsByRental_ShouldReturnOk_WhenAuthenticated() throws Exception {
        when(paymentService.getPaymentsByRental(anyLong()))
                .thenReturn(List.of(sampleResponse));

        mockMvc.perform(get("/v1/api/rental/1/payments"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].rentalId").value(1));
    }

    @Test
    @WithMockUser(roles = {"USER"})
    void getPaymentSummary_ShouldReturnOk_WhenAuthenticated() throws Exception {
        RentalPaymentSummaryDto summary = RentalPaymentSummaryDto.builder()
                .rentalId(1L)
                .totalAmount(new BigDecimal("1000.00"))
                .paidAmount(new BigDecimal("500.00"))
                .remainingAmount(new BigDecimal("500.00"))
                .paymentStatus(PaymentStatus.PARTIALLY_PAID)
                .payments(List.of(sampleResponse))
                .build();

        when(paymentService.getPaymentSummary(anyLong())).thenReturn(summary);

        mockMvc.perform(get("/v1/api/rental/1/payments/summary"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rentalId").value(1));
    }

    @Test
    void getPaymentsByRental_ShouldReturnUnauthorized_WhenNoAuthentication() throws Exception {
        mockMvc.perform(get("/v1/api/rental/1/payments"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(roles = {"ADMIN"})
    void deletePayment_ShouldReturnNoContent() throws Exception {
        doNothing().when(paymentService).deletePayment(5L);

        mockMvc.perform(delete("/v1/api/rental/payments/5").with(csrf()))
                .andExpect(status().isNoContent());
    }

    @Test
    @WithMockUser(roles = {"ADMIN"})
    void deletePayment_ShouldReturnNotFound_WhenPaymentMissing() throws Exception {
        org.mockito.Mockito.doThrow(new fr.norsys.renthub.backend.rentals.exceptions.PaymentNotFoundException("Payment not found with ID: 5"))
                .when(paymentService).deletePayment(5L);

        mockMvc.perform(delete("/v1/api/rental/payments/5").with(csrf()))
                .andExpect(status().isNotFound());
    }
}
