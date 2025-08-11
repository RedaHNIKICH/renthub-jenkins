package fr.norsys.renthub.backend.notifications.service;

import fr.norsys.renthub.backend.clients.model.Individual;
import fr.norsys.renthub.backend.rentals.dto.RentalDto;
import fr.norsys.renthub.backend.rentals.enums.PaymentStatus;
import fr.norsys.renthub.backend.rentals.enums.RentalStatus;
import fr.norsys.renthub.backend.rentals.model.Rental;
import fr.norsys.renthub.backend.vehicles.model.Vehicle;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;

import org.mockito.junit.jupiter.MockitoExtension;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;
import org.springframework.mail.javamail.JavaMailSender;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.lang.reflect.Field;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;


@ExtendWith(MockitoExtension.class)
class EmailServiceUpdateTest {

    @Mock
    private TemplateEngine templateEngine;

    @Mock
    private JavaMailSender mailSender;

    @InjectMocks
    private EmailService emailService;

    private RentalDto rentalDto;
    private RentalDto oldRentalDto;

    @BeforeEach
    void setUp() throws Exception {
        Field emailEnabledField = EmailService.class.getDeclaredField("emailEnabled");
        emailEnabledField.setAccessible(true);
        emailEnabledField.set(emailService, true);

        Field agencyNameField = EmailService.class.getDeclaredField("agencyName");
        agencyNameField.setAccessible(true);
        agencyNameField.set(emailService, "RentHub");

        Field agencyPhoneField = EmailService.class.getDeclaredField("agencyPhone");
        agencyPhoneField.setAccessible(true);
        agencyPhoneField.set(emailService, "+212 5 22 12 34 56");

        Field agencyEmailField = EmailService.class.getDeclaredField("agencyEmail");
        agencyEmailField.setAccessible(true);
        agencyEmailField.set(emailService, "contact@renthub.ma");

        Field agencyAddressField = EmailService.class.getDeclaredField("agencyAddress");
        agencyAddressField.setAccessible(true);
        agencyAddressField.set(emailService, "123 Avenue Mohammed V, Casablanca");

        Field fromEmailField = EmailService.class.getDeclaredField("fromEmail");
        fromEmailField.setAccessible(true);
        fromEmailField.set(emailService, "noreply@renthub.com");



        Individual client = new Individual();
        client.setFirstName("test");
        client.setLastName("test");
        client.setEmail("test.test@example.com");

        Vehicle vehicle = new Vehicle();
        vehicle.setBrand("Toyota");
        vehicle.setModel(2023L);
        vehicle.setPlateNumber("12345-A-6");
        vehicle.setType("Sedan");

        rentalDto = new RentalDto();
        rentalDto.setId(1L);
        rentalDto.setClientId(1L);
        rentalDto.setVehicleId(1L);
        rentalDto.setClientName("test test");
        rentalDto.setClientEmail("test.test@example.com");
        rentalDto.setVehicleBrand("Toyota");
        rentalDto.setVehicleModel("2023");
        rentalDto.setStartDate(LocalDateTime.now());
        rentalDto.setEndDate(LocalDateTime.now().plusDays(5));
        rentalDto.setTotalAmount(new BigDecimal("500.00"));
        rentalDto.setRemainingAmount(new BigDecimal("200.00"));
        rentalDto.setRentalStatus("CONFIRMED");
        rentalDto.setPaymentStatus("PARTIALLY_PAID");

        oldRentalDto = new RentalDto();
        oldRentalDto.setId(1L);
        oldRentalDto.setClientId(1L);
        oldRentalDto.setVehicleId(1L);
        oldRentalDto.setClientName("test test");
        oldRentalDto.setClientEmail("test.test@example.com");
        oldRentalDto.setVehicleBrand("Toyota");
        oldRentalDto.setVehicleModel("2023");
        oldRentalDto.setStartDate(LocalDateTime.now());
        oldRentalDto.setEndDate(LocalDateTime.now().plusDays(3));
        oldRentalDto.setTotalAmount(new BigDecimal("300.00"));
        oldRentalDto.setRentalStatus("CONFIRMED");
        oldRentalDto.setPaymentStatus("UNPAID");


    }

    @Test
    void testSendRentalUpdateEmail_Success() {
        when(templateEngine.process(anyString(), any(Context.class)))
                .thenReturn("<html>Test email content</html>");

        emailService.sendRentalUpdateEmail(rentalDto, oldRentalDto);

        verify(templateEngine, times(1)).process(anyString(), any(Context.class));
    }
}
