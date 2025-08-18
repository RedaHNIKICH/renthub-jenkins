package fr.norsys.renthub.backend.notifications.service;

import fr.norsys.renthub.backend.notifications.exceptions.EmailServiceException;
import fr.norsys.renthub.backend.notifications.exceptions.ClientDataException;
import fr.norsys.renthub.backend.notifications.exceptions.EmailSendingException;
import fr.norsys.renthub.backend.notifications.exceptions.TemplateProcessingException;
import fr.norsys.renthub.backend.notifications.exceptions.EmailConfigurationException;
import fr.norsys.renthub.backend.clients.model.Individual;
import fr.norsys.renthub.backend.clients.model.LegalEntity;
import fr.norsys.renthub.backend.rentals.dto.RentalDto;
import fr.norsys.renthub.backend.rentals.enums.PaymentMethod;
import fr.norsys.renthub.backend.rentals.model.Rental;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.springframework.core.io.ClassPathResource;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.nio.charset.StandardCharsets;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.math.BigDecimal;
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

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter DATETIME_FORMATTER = DateTimeFormatter.ofPattern("dd/MM/yyyy 'à' HH:mm");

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
            String content = buildConfirmationEmailContent(rental);
            if (content == null || content.trim().isEmpty()) {
                return;
            }
            sendEmail(recipientEmail, subject, content);
        } catch (EmailServiceException e) {
        } catch (Exception e) {
        }
    }

    public void sendCancellationEmail(RentalDto rental, String cancellationReason) {
        if (!emailEnabled) {
            return;
        }
        String recipientEmail = rental.getClientEmail();
        if (recipientEmail == null || recipientEmail.trim().isEmpty()) {
            return;
        }
        if (!isValidEmail(recipientEmail)) {
            return;
        }
        String subject = "Reservation Cancellation Confirmation – " + agencyName;
        String content = buildCancellationEmailContent(rental, cancellationReason);
        sendEmail(recipientEmail, subject, content);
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

    private String buildConfirmationEmailContent(Rental rental) {
        try {
            Context context = new Context(Locale.FRENCH);
            context.setVariable("clientName", getClientName(rental));
            context.setVariable("clientEmail", getClientEmail(rental));
            context.setVariable("vehicleBrand", rental.getVehicle().getBrand());
            context.setVariable("vehicleModel", rental.getVehicle().getModel());
            context.setVariable("startDate", rental.getStartDate().format(DATETIME_FORMATTER));
            context.setVariable("endDate", rental.getEndDate().format(DATETIME_FORMATTER));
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

    private String buildCancellationEmailContent(RentalDto rental, String cancellationReason) {
        try {
            Context context = new Context(Locale.FRENCH);
            context.setVariable("clientName", safeString(rental.getClientName()));
            context.setVariable("vehicleBrand", safeString(rental.getVehicleBrand()));
            context.setVariable("vehicleModel", safeString(rental.getVehicleModel()));
            context.setVariable("startDate", formatDate(rental.getStartDate()));
            context.setVariable("endDate", formatDate(rental.getEndDate()));
            context.setVariable("cancellationReason", safeString(cancellationReason));
            context.setVariable("cancellationDate", formatCurrentDate());
            context.setVariable("agencyName", agencyName);
            context.setVariable("agencyPhone", agencyPhone);
            context.setVariable("agencyEmail", agencyEmail);
            context.setVariable("agencyAddress", agencyAddress);

            boolean hasRefundInfo = rental.getDepositReturned() != null &&
                    rental.getDepositReturned().compareTo(BigDecimal.ZERO) > 0;
            context.setVariable("refundInfo", hasRefundInfo);

            if (hasRefundInfo) {
                context.setVariable("refundAmount", formatAmount(rental.getDepositReturned()));
                context.setVariable("refundMethod", safeString(rental.getPaymentMethod()));
                context.setVariable("refundDelay", "3-5 jours ouvrables");
            }

            context.setVariable("emailTitle", "Confirmation d'annulation");
            context.setVariable("greetingText", "Bonjour");
            context.setVariable("cancellationNoticeText", "❌ RÉSERVATION ANNULÉE");
            context.setVariable("confirmationMessage", "Nous vous confirmons que votre réservation a été annulée selon votre demande.");
            context.setVariable("reservationDetailsTitle", "Détails de la réservation annulée");
            context.setVariable("clientNameLabel", "Nom du client :");
            context.setVariable("vehicleLabel", "Véhicule :");
            context.setVariable("startDateLabel", "Date de début :");
            context.setVariable("endDateLabel", "Date de fin :");
            context.setVariable("cancellationReasonLabel", "Raison d'annulation :");
            context.setVariable("cancellationDateLabel", "Date d'annulation :");
            context.setVariable("refundInfoTitle", "Informations de remboursement");
            context.setVariable("refundAmountLabel", "Montant remboursé :");
            context.setVariable("refundMethodLabel", "Mode de remboursement :");
            context.setVariable("refundDelayLabel", "Délai de traitement :");
            context.setVariable("currency", "DHS");
            context.setVariable("assistanceTitle", "Besoin d'une assistance ?");
            context.setVariable("assistanceMessage", "Notre équipe reste à votre disposition pour répondre à toutes vos questions concernant cette annulation ou pour vous aider avec une nouvelle réservation.");
            context.setVariable("phoneLabel", "📞 Tél :");
            context.setVariable("emailLabel", "✉ Email :");
            context.setVariable("hopeToSeeYouMessage", "Nous espérons vous revoir prochainement. Pour toute demande supplémentaire, n'hésitez pas à nous contacter.");
            context.setVariable("signatureText", "Cordialement,");
            context.setVariable("teamText", "L'équipe");
            context.setVariable("footerMessage", "Cet email a été envoyé automatiquement, merci de ne pas y répondre.");
            context.setVariable("footerContactMessage", "Pour toute question, contactez-nous aux coordonnées mentionnées ci-dessus.");

            return templateEngine.process("rental-cancellation-email", context);
        } catch (Exception e) {
            throw new TemplateProcessingException("Erreur lors du traitement du template d'annulation", e);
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
        String emailRegex = "^[a-zA-Z0-9_+&-]+(?:\\.[a-zA-Z0-9_+&-]+)*@(?:[a-zA-Z0-9-]+\\.)+[a-zA-Z]{2,7}$";
        return email.matches(emailRegex);
    }

    private String safeString(String value) {
        return value != null ? value : "";
    }

    private String formatDate(java.time.LocalDateTime dateTime) {
        if (dateTime == null) return "";
        return dateTime.format(DATE_FORMATTER);
    }

    private String formatCurrentDate() {
        return java.time.LocalDateTime.now().format(DATE_FORMATTER);
    }

    private String formatAmount(BigDecimal amount) {
        if (amount == null) return "0.00";
        return String.format("%.2f", amount);
    }

    public void sendRentalUpdateEmail(RentalDto rentalDto, RentalDto oldRentalDto) {
        if (!emailEnabled) {
            return;
        }
        
        try {
            String recipientEmail = rentalDto.getClientEmail();
            
            if (recipientEmail == null || recipientEmail.trim().isEmpty()) {
                return;
            }
            
            if (!isValidEmail(recipientEmail)) {
                return;
            }
            
            String subject = "Mise à jour de votre location – " + agencyName;
            String content = buildUpdateEmailContent(rentalDto, oldRentalDto);
            
            if (content == null || content.trim().isEmpty()) {
                return;
            }
            
            sendEmail(recipientEmail, subject, content);
            
        } catch (EmailServiceException e) {
        } catch (Exception e) {
        }
    }

    private String buildUpdateEmailContent(RentalDto rentalDto, RentalDto oldRentalDto) {
        try {
            Context context = new Context(Locale.FRENCH);
            
            context.setVariable("clientName", rentalDto.getClientName());
            context.setVariable("vehicleBrand", rentalDto.getVehicleBrand());
            context.setVariable("vehicleModel", rentalDto.getVehicleModel()); 
            context.setVariable("startDate", rentalDto.getStartDate().format(DATETIME_FORMATTER));
            context.setVariable("endDate", rentalDto.getEndDate().format(DATETIME_FORMATTER));
            
            long duration = ChronoUnit.DAYS.between(
                    rentalDto.getStartDate().toLocalDate(),
                    rentalDto.getEndDate().toLocalDate()
            );
            if (duration == 0) duration = 1;
            context.setVariable("duration", duration);
            
            BigDecimal oldTotalAmount = oldRentalDto.getTotalAmount();
            BigDecimal newTotalAmount = rentalDto.getTotalAmount();
            
            BigDecimal additionalAmount = newTotalAmount.subtract(oldTotalAmount);
            
            BigDecimal balanceDue = additionalAmount;
            
            context.setVariable("additionalAmount", additionalAmount);
            context.setVariable("newTotalAmount", newTotalAmount);
            context.setVariable("balanceDue", balanceDue);
            context.setVariable("hasRemainingAmount",
                    additionalAmount.compareTo(BigDecimal.ZERO) > 0);
            
            context.setVariable("agencyName", agencyName);
            context.setVariable("agencyPhone", agencyPhone);
            context.setVariable("agencyEmail", agencyEmail);
            context.setVariable("agencyAddress", agencyAddress);
            
            return templateEngine.process("rental-update-email", context);
            
        } catch (Exception e) {
            throw new TemplateProcessingException("Error processing rental update email template", e);
        }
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

    public void sendRentalExtensionEmail(Rental rental, java.time.LocalDateTime oldEndDate, java.time.LocalDateTime newEndDate, BigDecimal additionalAmount) {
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

            String subject = "Confirmation de prolongation – " + agencyName;

            Context context = new Context(Locale.FRENCH);
            // Client
            context.setVariable("clientName", getClientName(rental));
            // Véhicule
            String vehicleInfo = safeString(rental.getVehicle().getBrand()) + " / " +
                    String.valueOf(rental.getVehicle().getModel()) + " / " + safeString(rental.getVehicle().getType());
            context.setVariable("vehicleInfo", vehicleInfo);

            // Dates et durées
            context.setVariable("newEndDate", newEndDate);
            long totalDurationDays = java.time.temporal.ChronoUnit.DAYS.between(
                    rental.getStartDate().toLocalDate(), newEndDate.toLocalDate());
            if (totalDurationDays == 0) totalDurationDays = 1;
            context.setVariable("totalDurationDays", totalDurationDays);

            // Montants
            context.setVariable("additionalAmount", additionalAmount);
            context.setVariable("newTotalAmount", rental.getTotalAmount());
            context.setVariable("remainingAmount", rental.getRemainingAmount());

            // Agence
            context.setVariable("agencyName", agencyName);
            context.setVariable("agencyPhone", agencyPhone);
            context.setVariable("agencyEmail", agencyEmail);
            context.setVariable("agencyAddress", agencyAddress);

            String content = templateEngine.process("rental-extension-email", context);
            if (content == null || content.trim().isEmpty()) {
                return;
            }
            sendEmail(recipientEmail, subject, content);
        } catch (Exception e) {
            // swallow to not block business flow
        }
    }
}