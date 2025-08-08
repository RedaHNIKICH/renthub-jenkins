package fr.norsys.renthub.backend.notifications.service;

import fr.norsys.renthub.backend.notifications.exceptions.EmailServiceException;
import fr.norsys.renthub.backend.notifications.exceptions.ClientDataException;
import fr.norsys.renthub.backend.notifications.exceptions.EmailSendingException;
import fr.norsys.renthub.backend.notifications.exceptions.TemplateProcessingException;
import fr.norsys.renthub.backend.notifications.exceptions.EmailConfigurationException;
import fr.norsys.renthub.backend.rentals.enums.PaymentMethod;
import fr.norsys.renthub.backend.rentals.model.Rental;
import fr.norsys.renthub.backend.clients.model.Individual;
import fr.norsys.renthub.backend.clients.model.LegalEntity;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class EmailService {

    private final JavaMailSender mailSender;
    private final TemplateEngine templateEngine;

    @Value("${app.mail.from:noreply@renthub.com}")
    private String fromEmail;

    @Value("${app.agency.name:RentHub}")
    private String agencyName;

    @Value("${app.agency.phone:+212 5XX XX XX XX}")
    private String agencyPhone;

    @Value("${app.agency.email:contact@renthub.com}")
    private String agencyEmail;

    @Value("${app.agency.address:Agence RentHub}")
    private String agencyAddress;

    @Value("${app.mail.enabled:true}")
    private boolean emailEnabled;

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("dd/MM/yyyy 'à' HH:mm");

    public void sendRentalConfirmationEmail(Rental rental) {
        if (!emailEnabled) {
            return;
        }

        try {
            String recipientEmail = getClientEmail(rental);
            if (recipientEmail == null || recipientEmail.trim().isEmpty()) {
                return;
            }

            if (!isValidEmail(recipientEmail)) {
                return;
            }

            String subject = "Booking confirmation – " + agencyName;
            String content = buildEmailContent(rental);

            if (content == null || content.trim().isEmpty()) {
                return;
            }

            sendEmail(recipientEmail, subject, content);

        } catch (EmailServiceException e) {
        } catch (Exception e) {
        }
    }

    private void sendEmail(String to, String subject, String content) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");

            helper.setFrom(fromEmail);
            helper.setTo(to);
            helper.setSubject(subject);
            helper.setText(content, true);
            mailSender.send(message);

        } catch (MessagingException e) {
            throw new EmailSendingException("Error creating MIME message", e);
        } catch (Exception e) {
            throw new EmailSendingException("Error sending email to " + to, e);
        }
    }

    private String buildEmailContent(Rental rental) {
        try {
            Context context = new Context(Locale.FRENCH);

            context.setVariable("clientName", getClientName(rental));
            context.setVariable("clientEmail", getClientEmail(rental));

            context.setVariable("vehicleBrand", rental.getVehicle().getBrand());
            context.setVariable("vehicleModel", rental.getVehicle().getModel());

            context.setVariable("startDate", rental.getStartDate().format(DATE_FORMATTER));
            context.setVariable("endDate", rental.getEndDate().format(DATE_FORMATTER));
            context.setVariable("pickupLocation", agencyAddress);
            context.setVariable("returnLocation", agencyAddress);

            long duration = ChronoUnit.DAYS.between(
                    rental.getStartDate().toLocalDate(),
                    rental.getEndDate().toLocalDate()
            );
            if (duration == 0) duration = 1;
            context.setVariable("duration", duration);

            context.setVariable("totalAmount", rental.getTotalAmount());
            context.setVariable("paymentMethod", getPaymentMethodLabel(rental.getPaymentMethod()));

            BigDecimal remainingAmount = rental.getRemainingAmount();
            context.setVariable("remainingAmount", remainingAmount);
            context.setVariable("hasRemainingAmount",
                    remainingAmount != null && remainingAmount.compareTo(BigDecimal.ZERO) > 0);

            context.setVariable("agencyName", agencyName);
            context.setVariable("agencyPhone", agencyPhone);
            context.setVariable("agencyEmail", agencyEmail);

            return templateEngine.process("rental-confirmation-email", context);

        } catch (Exception e) {
            throw new TemplateProcessingException("Error processing email template", e);
        }
    }

    private String getClientName(Rental rental) {
        try {
            if (rental.getClient() instanceof Individual) {
                Individual individual = (Individual) rental.getClient();
                String firstName = individual.getFirstName() != null ? individual.getFirstName() : "";
                String lastName = individual.getLastName() != null ? individual.getLastName() : "";
                return (firstName + " " + lastName).trim();
            } else if (rental.getClient() instanceof LegalEntity) {
                LegalEntity legalEntity = (LegalEntity) rental.getClient();
                return legalEntity.getCompanyName() != null ? legalEntity.getCompanyName() : "Company";
            }
            return "Client";
        } catch (Exception e) {
            throw new ClientDataException("Error retrieving client name", e);
        }
    }

    private String getClientEmail(Rental rental) {
        try {
            if (rental.getClient() instanceof Individual) {
                Individual individual = (Individual) rental.getClient();
                return individual.getEmail();
            } else if (rental.getClient() instanceof LegalEntity) {
                LegalEntity legalEntity = (LegalEntity) rental.getClient();
                return legalEntity.getBusinessEmail();
            }
            return null;
        } catch (Exception e) {
            throw new ClientDataException("Error retrieving client email", e);
        }
    }

    private String getPaymentMethodLabel(PaymentMethod paymentMethod) {
        if (paymentMethod == null) {
            return "Not specified";
        }

        switch (paymentMethod) {
            case CARD:
                return "Card";
            case CASH:
                return "Cash";
            case ONLINE:
                return "Online";
            case TRANSFER:
                return "Transfer";
            default:
                return paymentMethod.name();
        }
    }

    private boolean isValidEmail(String email) {
        if (email == null || email.trim().isEmpty()) {
            return false;
        }

        String emailRegex = "^[a-zA-Z0-9_+&*-]+(?:\\.[a-zA-Z0-9_+&*-]+)*@(?:[a-zA-Z0-9-]+\\.)+[a-zA-Z]{2,7}$";
        return email.matches(emailRegex);
    }

    public void testEmailConfiguration() throws EmailConfigurationException {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");

            helper.setFrom(fromEmail);
            helper.setTo(agencyEmail);
            helper.setSubject("Email configuration test - " + agencyName);
            helper.setText("<h1>Test successful!</h1><p>Email configuration is working correctly.</p>", true);

            mailSender.send(message);

        } catch (Exception e) {
            throw new EmailConfigurationException("Invalid email configuration: " + e.getMessage(), e);
        }
    }
}