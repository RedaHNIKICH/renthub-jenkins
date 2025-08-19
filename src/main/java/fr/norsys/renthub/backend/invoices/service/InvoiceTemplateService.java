package fr.norsys.renthub.backend.invoices.service;

import fr.norsys.renthub.backend.invoices.model.Invoice;
import fr.norsys.renthub.backend.rentals.model.Rental;
import fr.norsys.renthub.backend.clients.model.Individual;
import fr.norsys.renthub.backend.clients.model.LegalEntity;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;
import lombok.extern.slf4j.Slf4j;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.Map;

@Service
@Slf4j
public class InvoiceTemplateService {

    @Value("${app.agency.name:RentHub}")
    private String agencyName;

    @Value("${app.agency.address:Agence RentHub - Casablanca, Maroc}")
    private String agencyAddress;

    @Value("${app.agency.phone:+212 522 XX XX XX}")
    private String agencyPhone;

    @Value("${app.agency.email:renthubnorsys@gmail.com}")
    private String agencyEmail;

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter DATETIME_FORMATTER = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    public String generateInvoiceHtml(Invoice invoice) {
        try {
            String template = loadTemplate();
            Map<String, Object> templateData = buildTemplateData(invoice);
            return processTemplate(template, templateData);
        } catch (Exception e) {
            log.error("Error generating invoice HTML: {}", e.getMessage(), e);
            throw new RuntimeException("Failed to generate invoice HTML", e);
        }
    }

    private String loadTemplate() throws IOException {
        ClassPathResource resource = new ClassPathResource("templates/invoice-template.html");
        return new String(resource.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
    }

    private Map<String, Object> buildTemplateData(Invoice invoice) {
        Map<String, Object> data = new HashMap<>();
        Rental rental = invoice.getRental();

        data.put("agencyName", agencyName);
        data.put("agencyAddress", agencyAddress);
        data.put("agencyPhone", agencyPhone);
        data.put("agencyEmail", agencyEmail);

        data.put("invoiceReference", invoice.getInvoiceReference());
        data.put("issueDate", invoice.getIssueDate() != null ?
                invoice.getIssueDate().format(DATE_FORMATTER) :
                java.time.LocalDateTime.now().format(DATE_FORMATTER));
        data.put("generationDate", invoice.getIssueDate() != null ?
                invoice.getIssueDate().format(DATETIME_FORMATTER) :
                java.time.LocalDateTime.now().format(DATETIME_FORMATTER));

        if (rental != null) {
            buildClientData(data, rental);
            buildVehicleData(data, rental);
            buildRentalData(data, rental);
            buildPaymentData(data, rental);
        }

        buildInvoiceAmounts(data, invoice);

        return data;
    }

    private void buildClientData(Map<String, Object> data, Rental rental) {
        if (rental.getClient() instanceof Individual) {
            Individual individual = (Individual) rental.getClient();
            data.put("isIndividual", true);
            data.put("isLegalEntity", false);
            data.put("clientFirstName", individual.getFirstName() != null ? individual.getFirstName() : "");
            data.put("clientLastName", individual.getLastName() != null ? individual.getLastName() : "");

            if (individual.getCin() != null) {
                data.put("clientCin", individual.getCin());
            }
            if (individual.getPhone() != null) {
                data.put("clientPhone", individual.getPhone());
            }
            if (individual.getEmail() != null) {
                data.put("clientEmail", individual.getEmail());
            }
        } else if (rental.getClient() instanceof LegalEntity) {
            LegalEntity entity = (LegalEntity) rental.getClient();
            data.put("isIndividual", false);
            data.put("isLegalEntity", true);

            if (entity.getCompanyName() != null) {
                data.put("companyName", entity.getCompanyName());
            }
            if (entity.getTaxId() != null) {
                data.put("taxId", entity.getTaxId());
            }
            if (entity.getBusinessPhone() != null) {
                data.put("businessPhone", entity.getBusinessPhone());
            }
            if (entity.getBusinessEmail() != null) {
                data.put("businessEmail", entity.getBusinessEmail());
            }
        }
    }

    private void buildVehicleData(Map<String, Object> data, Rental rental) {
        if (rental.getVehicle() != null) {
            data.put("vehicleBrand", rental.getVehicle().getBrand() != null ? rental.getVehicle().getBrand() : "");
            data.put("vehicleModel", rental.getVehicle().getModel() != null ?
                    String.valueOf(rental.getVehicle().getModel()) : "");

            if (rental.getVehicle().getPlateNumber() != null) {
                data.put("vehiclePlateNumber", rental.getVehicle().getPlateNumber());
            }
            if (rental.getVehicle().getColor() != null) {
                data.put("vehicleColor", rental.getVehicle().getColor());
            }
            if (rental.getVehicle().getDailyRentalPrice() > 0) {
                data.put("dailyPrice", formatCurrency(rental.getVehicle().getDailyRentalPrice()));
            }
        }
    }

    private void buildRentalData(Map<String, Object> data, Rental rental) {
        if (rental.getStartDate() != null) {
            data.put("startDate", rental.getStartDate().format(DATETIME_FORMATTER));
        }
        if (rental.getEndDate() != null) {
            data.put("endDate", rental.getEndDate().format(DATETIME_FORMATTER));
        }

        long duration = 1;
        if (rental.getStartDate() != null && rental.getEndDate() != null) {
            duration = ChronoUnit.DAYS.between(rental.getStartDate(), rental.getEndDate());
            if (duration == 0) duration = 1;
        }
        data.put("duration", duration);

        if (rental.getDepositAmount() != null && rental.getDepositAmount().doubleValue() > 0) {
            data.put("depositAmount", formatCurrency(rental.getDepositAmount()));
        }
        if (rental.getRemainingAmount() != null && rental.getRemainingAmount().doubleValue() > 0) {
            data.put("remainingAmount", formatCurrency(rental.getRemainingAmount()));
        }
    }

    private void buildPaymentData(Map<String, Object> data, Rental rental) {
        boolean hasPaymentInfo = false;

        if (rental.getPaymentMethod() != null) {
            data.put("paymentMethod", rental.getPaymentMethod().toString());
            hasPaymentInfo = true;
        }
        if (rental.getPaymentProof() != null) {
            data.put("paymentProof", rental.getPaymentProof());
            hasPaymentInfo = true;
        }
        if (rental.getPaymentStatus() != null) {
            data.put("paymentStatus", rental.getPaymentStatus().toString());
            hasPaymentInfo = true;
        }

        data.put("hasPaymentInfo", hasPaymentInfo);
    }

    private void buildInvoiceAmounts(Map<String, Object> data, Invoice invoice) {
        if (invoice.getTotalAmount() != null) {
            data.put("totalAmount", formatCurrency(invoice.getTotalAmount()));
        }
    }

    private String processTemplate(String template, Map<String, Object> data) {
        String result = template;

        for (Map.Entry<String, Object> entry : data.entrySet()) {
            String placeholder = "{{" + entry.getKey() + "}}";
            String value = entry.getValue() != null ? entry.getValue().toString() : "";
            result = result.replace(placeholder, value);
        }

        result = processConditionalBlocks(result, data);
        result = removeUnusedPlaceholders(result);

        return result;
    }

    private String processConditionalBlocks(String template, Map<String, Object> data) {
        String result = template;

        for (Map.Entry<String, Object> entry : data.entrySet()) {
            String key = entry.getKey();
            Object value = entry.getValue();

            String startTag = "{{#" + key + "}}";
            String endTag = "{{/" + key + "}}";

            int startIndex = result.indexOf(startTag);
            while (startIndex != -1) {
                int endIndex = result.indexOf(endTag, startIndex);
                if (endIndex != -1) {
                    String block = result.substring(startIndex + startTag.length(), endIndex);

                    if (shouldShowBlock(value)) {
                        String processedBlock = processTemplate(block, data);
                        result = result.substring(0, startIndex) +
                                processedBlock +
                                result.substring(endIndex + endTag.length());
                        startIndex = result.indexOf(startTag, startIndex + processedBlock.length());
                    } else {
                        result = result.substring(0, startIndex) + result.substring(endIndex + endTag.length());
                        startIndex = result.indexOf(startTag, startIndex);
                    }
                } else {
                    break;
                }
            }
        }

        return result;
    }

    private boolean shouldShowBlock(Object value) {
        if (value == null) return false;
        if (value instanceof Boolean) return (Boolean) value;
        if (value instanceof String) return !((String) value).trim().isEmpty();
        if (value instanceof Number) return ((Number) value).doubleValue() != 0;
        return true;
    }

    private String removeUnusedPlaceholders(String template) {
        return template.replaceAll("\\{\\{[^}]*\\}\\}", "");
    }

    private String formatCurrency(double amount) {
        return String.format("%.2f MAD", amount);
    }

    private String formatCurrency(BigDecimal amount) {
        if (amount == null) {
            return "0.00 MAD";
        }
        return String.format("%.2f MAD", amount.doubleValue());
    }
}