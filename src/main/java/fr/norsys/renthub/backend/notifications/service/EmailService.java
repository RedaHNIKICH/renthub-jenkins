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

    public void sendRentalUpdateEmail(Rental rental, RentalDto oldRentalDto) {
        System.out.println("=== DEBUG: sendRentalUpdateEmail called ===");
        System.out.println("Email enabled: " + emailEnabled);
        
        if (!emailEnabled) {
            System.out.println("DEBUG: Email sending is disabled");
            return;
        }
        
        try {
            String recipientEmail = getClientEmail(rental);
            System.out.println("DEBUG: Recipient email: " + recipientEmail);
            
            if (recipientEmail == null || recipientEmail.trim().isEmpty()) {
                System.out.println("DEBUG: Recipient email is null or empty");
                return;
            }
            
            if (!isValidEmail(recipientEmail)) {
                System.out.println("DEBUG: Invalid email format: " + recipientEmail);
                return;
            }
            
            String subject = "Mise à jour de votre location – " + agencyName;
            System.out.println("DEBUG: Email subject: " + subject);
            
            String content = buildUpdateEmailContent(rental, oldRentalDto);
            System.out.println("DEBUG: Email content length: " + (content != null ? content.length() : "null"));
            
            if (content == null || content.trim().isEmpty()) {
                System.out.println("DEBUG: Email content is null or empty");
                return;
            }
            
            System.out.println("DEBUG: About to send email to: " + recipientEmail);
            sendEmail(recipientEmail, subject, content);
            System.out.println("DEBUG: Email sent successfully!");
            
        } catch (EmailServiceException e) {
            System.err.println("Error sending rental update email: " + e.getMessage());
            e.printStackTrace();
        } catch (Exception e) {
            System.err.println("Unexpected error sending rental update email: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private String buildUpdateEmailContent(Rental rental, RentalDto oldRentalDto) {
        try {
            Context context = new Context(Locale.FRENCH);
            
            // Variables simples comme dans votre méthode de confirmation
            context.setVariable("clientName", getClientName(rental));
            context.setVariable("vehicleBrand", rental.getVehicle().getBrand());
            context.setVariable("vehicleModel", rental.getVehicle().getModel());
            context.setVariable("vehicleType", rental.getVehicle().getType());
            context.setVariable("startDate", rental.getStartDate().format(DATETIME_FORMATTER));
            context.setVariable("endDate", rental.getEndDate().format(DATETIME_FORMATTER));
            
            // Calculer la durée comme vous le faites
            long duration = ChronoUnit.DAYS.between(
                    rental.getStartDate().toLocalDate(),
                    rental.getEndDate().toLocalDate()
            );
            if (duration == 0) duration = 1;
            context.setVariable("duration", duration);
            
            // Montants avec conditions simples
            context.setVariable("totalAmount", rental.getTotalAmount());
            BigDecimal remainingAmount = rental.getRemainingAmount();
            context.setVariable("remainingAmount", remainingAmount);
            context.setVariable("hasRemainingAmount",
                    remainingAmount != null && remainingAmount.compareTo(BigDecimal.ZERO) > 0);
            
            // Variables d'agence
            context.setVariable("agencyName", agencyName);
            context.setVariable("agencyPhone", agencyPhone);
            context.setVariable("agencyEmail", agencyEmail);
            context.setVariable("agencyAddress", agencyAddress);
            
            return templateEngine.process("rental-update-email", context);
            
        } catch (Exception e) {
            throw new TemplateProcessingException("Erreur lors du traitement du template de mise à jour", e);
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
}