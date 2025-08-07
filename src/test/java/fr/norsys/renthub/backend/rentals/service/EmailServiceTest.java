package fr.norsys.renthub.backend.rentals.service;

import fr.norsys.renthub.backend.notifications.exceptions.EmailConfigurationException;
import fr.norsys.renthub.backend.notifications.service.EmailService;
import fr.norsys.renthub.backend.rentals.model.Rental;
import fr.norsys.renthub.backend.clients.model.Individual;
import fr.norsys.renthub.backend.clients.model.LegalEntity;
import fr.norsys.renthub.backend.vehicles.model.Vehicle;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.util.ReflectionTestUtils;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.argThat;

@ExtendWith(MockitoExtension.class)
class EmailServiceTest {

    @Mock
    private JavaMailSender mailSender;

    @Mock
    private TemplateEngine templateEngine;

    @Mock
    private MimeMessage mimeMessage;

    @InjectMocks
    private EmailService emailService;

    private Rental rental;
    private Individual individualClient;
    private LegalEntity legalEntityClient;
    private Vehicle vehicle;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(emailService, "fromEmail", "test@renthub.com");
        ReflectionTestUtils.setField(emailService, "agencyName", "RentHub");
        ReflectionTestUtils.setField(emailService, "agencyPhone", "+212 522 XX XX XX");
        ReflectionTestUtils.setField(emailService, "agencyEmail", "contact@renthub.com");
        ReflectionTestUtils.setField(emailService, "agencyAddress", "Agence RentHub - Casablanca");
        ReflectionTestUtils.setField(emailService, "emailEnabled", true);

        individualClient = new Individual();
        individualClient.setId(1L);
        individualClient.setFirstName("John");
        individualClient.setLastName("Doe");
        individualClient.setEmail("john.doe@example.com");

        legalEntityClient = new LegalEntity();
        legalEntityClient.setId(2L);
        legalEntityClient.setCompanyName("Tech Corp");
        legalEntityClient.setBusinessEmail("contact@techcorp.com");

        vehicle = new Vehicle();
        vehicle.setId(1);
        vehicle.setBrand("Toyota");
        vehicle.setModel(2020L);
        vehicle.setDailyRentalPrice(100L);

        rental = new Rental();
        rental.setId(1L);
        rental.setClient(individualClient);
        rental.setVehicle(vehicle);
        rental.setStartDate(LocalDateTime.now().plusDays(1));
        rental.setEndDate(LocalDateTime.now().plusDays(5));
        rental.setTotalAmount(new BigDecimal("400.00"));
        rental.setRemainingAmount(new BigDecimal("400.00"));
    }

    @Test
    void sendRentalConfirmationEmail_shouldSendEmail_whenValidIndividualClient() throws MessagingException {
        when(mailSender.createMimeMessage()).thenReturn(mimeMessage);
        when(templateEngine.process(eq("rental-confirmation-email"), any(Context.class)))
                .thenReturn("<html><body>Test Email Content</body></html>");

        assertDoesNotThrow(() -> emailService.sendRentalConfirmationEmail(rental));

        verify(mailSender).createMimeMessage();
        verify(templateEngine).process(eq("rental-confirmation-email"), any(Context.class));
        verify(mailSender).send(mimeMessage);
    }

    @Test
    void sendRentalConfirmationEmail_shouldSendEmail_whenValidLegalEntityClient() throws MessagingException {
        rental.setClient(legalEntityClient);
        when(mailSender.createMimeMessage()).thenReturn(mimeMessage);
        when(templateEngine.process(eq("rental-confirmation-email"), any(Context.class)))
                .thenReturn("<html><body>Test Email Content</body></html>");

        assertDoesNotThrow(() -> emailService.sendRentalConfirmationEmail(rental));

        verify(mailSender).createMimeMessage();
        verify(templateEngine).process(eq("rental-confirmation-email"), any(Context.class));
        verify(mailSender).send(mimeMessage);
    }

    @Test
    void sendRentalConfirmationEmail_shouldNotSendEmail_whenEmailDisabled() {
        ReflectionTestUtils.setField(emailService, "emailEnabled", false);

        assertDoesNotThrow(() -> emailService.sendRentalConfirmationEmail(rental));

        verify(mailSender, never()).createMimeMessage();
        verify(mailSender, never()).send(any(MimeMessage.class));
    }

    @Test
    void sendRentalConfirmationEmail_shouldNotSendEmail_whenClientHasNoEmail() {
        individualClient.setEmail(null);

        assertDoesNotThrow(() -> emailService.sendRentalConfirmationEmail(rental));

        verify(mailSender, never()).createMimeMessage();
        verify(mailSender, never()).send(any(MimeMessage.class));
    }

    @Test
    void sendRentalConfirmationEmail_shouldNotSendEmail_whenClientHasEmptyEmail() {
        individualClient.setEmail("");

        assertDoesNotThrow(() -> emailService.sendRentalConfirmationEmail(rental));

        verify(mailSender, never()).createMimeMessage();
        verify(mailSender, never()).send(any(MimeMessage.class));
    }

    @Test
    void sendRentalConfirmationEmail_shouldNotSendEmail_whenClientHasInvalidEmail() {
        individualClient.setEmail("invalid-email");

        assertDoesNotThrow(() -> emailService.sendRentalConfirmationEmail(rental));

        verify(mailSender, never()).createMimeMessage();
        verify(mailSender, never()).send(any(MimeMessage.class));
    }

    @Test
    void sendRentalConfirmationEmail_shouldHandleEmailSendingException_gracefully() throws MessagingException {
        when(mailSender.createMimeMessage()).thenReturn(mimeMessage);
        when(templateEngine.process(eq("rental-confirmation-email"), any(Context.class)))
                .thenReturn("<html><body>Test Email Content</body></html>");
        doThrow(new RuntimeException("Email sending failed")).when(mailSender).send(mimeMessage);

        assertDoesNotThrow(() -> emailService.sendRentalConfirmationEmail(rental));
        verify(mailSender).send(mimeMessage);
    }

    @Test
    void sendRentalConfirmationEmail_shouldHandleTemplateProcessingException_gracefully() {
        when(templateEngine.process(eq("rental-confirmation-email"), any(Context.class)))
                .thenThrow(new RuntimeException("Template processing failed"));

        assertDoesNotThrow(() -> emailService.sendRentalConfirmationEmail(rental));
        verify(mailSender, never()).createMimeMessage();
    }

    @Test
    void testEmailConfiguration_shouldSendTestEmail_whenConfigurationIsValid() throws EmailConfigurationException {
        when(mailSender.createMimeMessage()).thenReturn(mimeMessage);

        assertDoesNotThrow(() -> emailService.testEmailConfiguration());

        verify(mailSender).createMimeMessage();
        verify(mailSender).send(mimeMessage);
    }

    @Test
    void testEmailConfiguration_shouldThrowEmailConfigurationException_whenEmailSendingFails() throws MessagingException {
        when(mailSender.createMimeMessage()).thenReturn(mimeMessage);
        doThrow(new RuntimeException("Connection failed")).when(mailSender).send(mimeMessage);

        assertThrows(EmailConfigurationException.class, () -> emailService.testEmailConfiguration());
        verify(mailSender).send(mimeMessage);
    }

    @Test
    void sendRentalConfirmationEmail_shouldUseCorrectEmailContent_forLegalEntityClient() {
        rental.setClient(legalEntityClient);
        when(mailSender.createMimeMessage()).thenReturn(mimeMessage);
        when(templateEngine.process(eq("rental-confirmation-email"), any(Context.class)))
                .thenReturn("<html><body>Test Email Content</body></html>");

        assertDoesNotThrow(() -> emailService.sendRentalConfirmationEmail(rental));

        verify(templateEngine).process(eq("rental-confirmation-email"), argThat(context -> {
            Context ctx = (Context) context;
            return ctx.getVariable("clientName").equals("Tech Corp") &&
                    ctx.getVariable("clientEmail").equals("contact@techcorp.com");
        }));
    }

    @Test
    void sendRentalConfirmationEmail_shouldHandleNullRemainingAmount() {
        rental.setRemainingAmount(null);
        when(mailSender.createMimeMessage()).thenReturn(mimeMessage);
        when(templateEngine.process(eq("rental-confirmation-email"), any(Context.class)))
                .thenReturn("<html><body>Test Email Content</body></html>");

        assertDoesNotThrow(() -> emailService.sendRentalConfirmationEmail(rental));
        verify(templateEngine).process(eq("rental-confirmation-email"), any(Context.class));
    }

    @Test
    void sendRentalConfirmationEmail_shouldCalculateCorrectDuration() {
        LocalDateTime startDate = LocalDateTime.of(2024, 1, 1, 10, 0);
        LocalDateTime endDate = LocalDateTime.of(2024, 1, 5, 16, 0);
        rental.setStartDate(startDate);
        rental.setEndDate(endDate);

        when(mailSender.createMimeMessage()).thenReturn(mimeMessage);
        when(templateEngine.process(eq("rental-confirmation-email"), any(Context.class)))
                .thenReturn("<html><body>Test Email Content</body></html>");

        assertDoesNotThrow(() -> emailService.sendRentalConfirmationEmail(rental));

        verify(templateEngine).process(eq("rental-confirmation-email"), argThat(context -> {
            Context ctx = (Context) context;
            return ctx.getVariable("duration").equals(4L);
        }));
    }

    @Test
    void sendRentalConfirmationEmail_shouldHandleClientDataException_whenClientIsNull() {
        rental.setClient(null);

        assertDoesNotThrow(() -> emailService.sendRentalConfirmationEmail(rental));
        verify(mailSender, never()).createMimeMessage();
    }
}