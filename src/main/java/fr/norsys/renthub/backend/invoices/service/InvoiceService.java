package fr.norsys.renthub.backend.invoices.service;

import fr.norsys.renthub.backend.invoices.model.Invoice;
import fr.norsys.renthub.backend.invoices.dto.InvoiceDto;
import fr.norsys.renthub.backend.invoices.enums.InvoiceStatus;
import fr.norsys.renthub.backend.invoices.repository.InvoiceRepository;
import fr.norsys.renthub.backend.invoices.exceptions.InvoiceNotFoundException;
import fr.norsys.renthub.backend.invoices.exceptions.InvoiceGenerationException;
import fr.norsys.renthub.backend.rentals.model.Rental;
import fr.norsys.renthub.backend.rentals.repository.RentalRepository;
import fr.norsys.renthub.backend.rentals.enums.RentalStatus;
import fr.norsys.renthub.backend.rentals.exceptions.RentalNotFoundException;
import fr.norsys.renthub.backend.auth.models.User;
import fr.norsys.renthub.backend.clients.model.Individual;
import fr.norsys.renthub.backend.clients.model.LegalEntity;
import fr.norsys.renthub.backend.auth.dtos.UserDto;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import java.io.ByteArrayOutputStream;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Collectors;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.Files;
import java.io.IOException;

@Service
@Transactional
@Slf4j
public class InvoiceService {

    @Autowired
    private InvoiceRepository invoiceRepository;

    @Autowired
    private RentalRepository rentalRepository;

    @Autowired
    private InvoicePdfService invoicePdfService;

    @Value("${app.file.upload-dir:uploads/invoices}")
    private String uploadDir;

    @Value("${app.invoice.save-files:true}")
    private boolean saveFiles;

    private static final int DEFAULT_DUE_DAYS = 30;

    public List<InvoiceDto> getAllInvoices() {
        return invoiceRepository.findAll().stream()
                .map(this::convertToDto)
                .collect(Collectors.toList());
    }

    public List<InvoiceDto> getAllActiveInvoices() {
        return invoiceRepository.findAll().stream()
                .filter(invoice -> invoice.getStatus() != InvoiceStatus.ARCHIVED)
                .map(this::convertToDto)
                .collect(Collectors.toList());
    }

    public List<InvoiceDto> getAllArchivedInvoices() {
        return invoiceRepository.findAll().stream()
                .filter(invoice -> invoice.getStatus() == InvoiceStatus.ARCHIVED)
                .map(this::convertToDto)
                .collect(Collectors.toList());
    }

    public InvoiceDto getInvoiceById(Long id) {
        Invoice invoice = invoiceRepository.findById(id)
                .orElseThrow(() -> new InvoiceNotFoundException("Invoice not found with ID: " + id));
        return convertToDto(invoice);
    }

    public List<InvoiceDto> getInvoicesByRentalId(Long rentalId) {
        return invoiceRepository.findByRentalIdOrderByVersionDesc(rentalId).stream()
                .map(this::convertToDto)
                .collect(Collectors.toList());
    }

    @Transactional
    public InvoiceDto generateInvoiceForRental(Long rentalId, User currentUser) {
        log.info("Generating invoice for rental ID: {}", rentalId);

        Rental rental = rentalRepository.findById(rentalId)
                .orElseThrow(() -> new RentalNotFoundException("Rental not found with ID: " + rentalId));

        if (!isValidForInvoiceGeneration(rental.getRentalStatus())) {
            throw new InvoiceGenerationException(
                    String.format("Cannot generate invoice for rental with status: %s. " +
                                    "Invoice can only be generated for CONFIRMED, IN_PROGRESS, or COMPLETED rentals.",
                            rental.getRentalStatus())
            );
        }

        List<Invoice> activeInvoices = invoiceRepository.findActiveInvoicesByRentalId(rentalId);
        if (!activeInvoices.isEmpty()) {
            log.warn("Active invoice already exists for rental ID: {}", rentalId);
            throw new InvoiceGenerationException("An active invoice already exists for this rental");
        }

        Integer version = invoiceRepository.findMaxVersionByRentalId(rentalId).orElse(0) + 1;
        LocalDateTime dueDate = LocalDateTime.now().plusDays(DEFAULT_DUE_DAYS);
        String invoiceReference = generateInvoiceReference();

        Invoice invoice = Invoice.builder()
                .invoiceReference(invoiceReference)
                .version(version)
                .status(InvoiceStatus.GENERATED)
                .rental(rental)
                .totalAmount(rental.getTotalAmount())
                .dueDate(dueDate)
                .generatedBy(currentUser)
                .build();

        try {
            byte[] pdfBytes = invoicePdfService.generateInvoicePdf(invoice);
            String fileName = "invoice-" + invoiceReference + ".pdf";
            String filePath = saveInvoicePdf(pdfBytes, fileName);

            invoice.setFileName(fileName);
            invoice.setFilePath(filePath);
        } catch (Exception e) {
            log.error("Failed to generate PDF for invoice {}: {}", invoiceReference, e.getMessage());
            throw new InvoiceGenerationException("Failed to generate PDF for invoice: " + e.getMessage());
        }

        Invoice savedInvoice = invoiceRepository.save(invoice);
        log.info("Invoice generated successfully with reference: {}", savedInvoice.getInvoiceReference());

        return convertToDto(savedInvoice);
    }

    @Transactional
    public void cancelInvoicesForRental(Long rentalId, String cancellationReason, User currentUser) {
        log.info("Cancelling invoices for rental ID: {}", rentalId);

        List<Invoice> activeInvoices = invoiceRepository.findActiveInvoicesByRentalId(rentalId);

        for (Invoice invoice : activeInvoices) {
            cancelInvoice(invoice, cancellationReason, currentUser);
        }

        log.info("Cancelled {} invoices for rental ID: {}", activeInvoices.size(), rentalId);
    }

    @Transactional
    public InvoiceDto cancelInvoice(Long invoiceId, String cancellationReason, User currentUser) {
        Invoice invoice = invoiceRepository.findById(invoiceId)
                .orElseThrow(() -> new InvoiceNotFoundException("Invoice not found with ID: " + invoiceId));

        return convertToDto(cancelInvoice(invoice, cancellationReason, currentUser));
    }

    @Transactional
    public InvoiceDto archiveInvoice(Long invoiceId, User currentUser) {
        log.info("Archiving invoice with ID: {}", invoiceId);

        Invoice invoice = invoiceRepository.findById(invoiceId)
                .orElseThrow(() -> new InvoiceNotFoundException("Invoice not found with ID: " + invoiceId));

        if (invoice.getStatus() == InvoiceStatus.ARCHIVED) {
            log.warn("Invoice {} is already archived", invoice.getInvoiceReference());
            return convertToDto(invoice);
        }
        if (invoice.getStatus() != InvoiceStatus.PAID && invoice.getStatus() != InvoiceStatus.CANCELLED) {
            throw new InvoiceGenerationException("Cannot archive invoice with status: " + invoice.getStatus() +
                    ". Only PAID or CANCELLED invoices can be archived.");
        }

        invoice.setStatus(InvoiceStatus.ARCHIVED);
        invoice.setUpdatedAt(LocalDateTime.now());

        Invoice savedInvoice = invoiceRepository.save(invoice);
        log.info("Invoice {} archived successfully", savedInvoice.getInvoiceReference());

        return convertToDto(savedInvoice);
    }

    @Transactional
    public InvoiceDto restoreInvoice(Long invoiceId, User currentUser) {
        log.info("Restoring invoice with ID: {}", invoiceId);

        Invoice invoice = invoiceRepository.findById(invoiceId)
                .orElseThrow(() -> new InvoiceNotFoundException("Invoice not found with ID: " + invoiceId));

        if (invoice.getStatus() != InvoiceStatus.ARCHIVED) {
            throw new InvoiceGenerationException("Cannot restore invoice with status: " + invoice.getStatus() +
                    ". Only ARCHIVED invoices can be restored.");
        }
        InvoiceStatus restoreStatus;
        if (invoice.getCancelledAt() != null) {
            restoreStatus = InvoiceStatus.CANCELLED;
        } else {
            restoreStatus = InvoiceStatus.PAID;
        }

        invoice.setStatus(restoreStatus);
        invoice.setUpdatedAt(LocalDateTime.now());

        Invoice savedInvoice = invoiceRepository.save(invoice);
        log.info("Invoice {} restored successfully to status: {}", savedInvoice.getInvoiceReference(), restoreStatus);

        return convertToDto(savedInvoice);
    }

    @Transactional
    public void deleteInvoice(Long invoiceId, User currentUser) {
        log.info("Deleting invoice with ID: {}", invoiceId);

        Invoice invoice = invoiceRepository.findById(invoiceId)
                .orElseThrow(() -> new InvoiceNotFoundException("Invoice not found with ID: " + invoiceId));
        if (invoice.getStatus() != InvoiceStatus.CANCELLED && invoice.getStatus() != InvoiceStatus.ARCHIVED) {
            throw new InvoiceGenerationException("Cannot delete invoice with status: " + invoice.getStatus() +
                    ". Only CANCELLED or ARCHIVED invoices can be permanently deleted.");
        }
        if (invoice.getFilePath() != null) {
            try {
                Path filePath = Paths.get(invoice.getFilePath());
                if (Files.exists(filePath)) {
                    Files.delete(filePath);
                    log.info("PDF file deleted: {}", invoice.getFilePath());
                }
            } catch (IOException e) {
                log.warn("Failed to delete PDF file for invoice {}: {}", invoice.getInvoiceReference(), e.getMessage());
            }
        }

        invoiceRepository.delete(invoice);
        log.info("Invoice {} deleted permanently", invoice.getInvoiceReference());
    }

    private Invoice cancelInvoice(Invoice invoice, String cancellationReason, User currentUser) {
        if (invoice.getStatus() == InvoiceStatus.CANCELLED) {
            log.warn("Invoice {} is already cancelled", invoice.getInvoiceReference());
            return invoice;
        }

        if (invoice.getStatus() == InvoiceStatus.PAID) {
            throw new InvoiceGenerationException("Cannot cancel a paid invoice");
        }

        if (invoice.getStatus() == InvoiceStatus.ARCHIVED) {
            throw new InvoiceGenerationException("Cannot cancel an archived invoice");
        }

        invoice.setStatus(InvoiceStatus.CANCELLED);
        invoice.setCancellationReason(cancellationReason);
        invoice.setCancelledAt(LocalDateTime.now());
        invoice.setCancelledBy(currentUser);

        Invoice savedInvoice = invoiceRepository.save(invoice);
        log.info("Invoice {} cancelled successfully", savedInvoice.getInvoiceReference());

        return savedInvoice;
    }

    public byte[] getInvoicePdfContent(Long invoiceId) throws IOException {
        Invoice invoice = invoiceRepository.findById(invoiceId)
                .orElseThrow(() -> new InvoiceNotFoundException("Invoice not found with ID: " + invoiceId));

        if (invoice.getFilePath() == null) {
            throw new InvoiceNotFoundException("PDF file not found for invoice: " + invoice.getInvoiceReference());
        }

        Path filePath = Paths.get(invoice.getFilePath());
        if (!Files.exists(filePath)) {
            throw new InvoiceNotFoundException("PDF file not found on disk for invoice: " + invoice.getInvoiceReference());
        }

        return Files.readAllBytes(filePath);
    }

    public byte[] exportInvoicesToExcel() throws IOException {
        List<Invoice> invoices = invoiceRepository.findAll();

        try (Workbook workbook = new XSSFWorkbook();
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {

            Sheet sheet = workbook.createSheet("Factures");
            Row headerRow = sheet.createRow(0);
            String[] headers = {
                    "Référence", "Version", "Date de création", "Montant total", "Statut",
                    "Client", "Véhicule", "Date d'échéance", "Date d'annulation", "Raison d'annulation"
            };

            CellStyle headerStyle = workbook.createCellStyle();
            Font headerFont = workbook.createFont();
            headerFont.setBold(true);
            headerStyle.setFont(headerFont);

            for (int i = 0; i < headers.length; i++) {
                Cell cell = headerRow.createCell(i);
                cell.setCellValue(headers[i]);
                cell.setCellStyle(headerStyle);
            }
            int rowNum = 1;
            DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

            for (Invoice invoice : invoices) {
                Row row = sheet.createRow(rowNum++);

                row.createCell(0).setCellValue(invoice.getInvoiceReference());
                row.createCell(1).setCellValue(invoice.getVersion());
                row.createCell(2).setCellValue(invoice.getCreatedAt().format(formatter));
                row.createCell(3).setCellValue(invoice.getTotalAmount().doubleValue());
                row.createCell(4).setCellValue(invoice.getStatus().name());
                String clientName = "";
                if (invoice.getRental().getClient() instanceof Individual) {
                    Individual individual = (Individual) invoice.getRental().getClient();
                    clientName = individual.getFirstName() + " " + individual.getLastName();
                } else if (invoice.getRental().getClient() instanceof LegalEntity) {
                    LegalEntity legalEntity = (LegalEntity) invoice.getRental().getClient();
                    clientName = legalEntity.getCompanyName();
                }
                row.createCell(5).setCellValue(clientName);

                String vehicleInfo = invoice.getRental().getVehicle().getBrand() + " " +
                        invoice.getRental().getVehicle().getModel();
                row.createCell(6).setCellValue(vehicleInfo);

                row.createCell(7).setCellValue(invoice.getDueDate() != null ?
                        invoice.getDueDate().format(formatter) : "");
                row.createCell(8).setCellValue(invoice.getCancelledAt() != null ?
                        invoice.getCancelledAt().format(formatter) : "");
                row.createCell(9).setCellValue(invoice.getCancellationReason() != null ?
                        invoice.getCancellationReason() : "");
            }
            for (int i = 0; i < headers.length; i++) {
                sheet.autoSizeColumn(i);
            }

            workbook.write(out);
            return out.toByteArray();
        }
    }

    private boolean isValidForInvoiceGeneration(RentalStatus status) {
        return status == RentalStatus.CONFIRMED ||
                status == RentalStatus.IN_PROGRESS ||
                status == RentalStatus.COMPLETED;
    }

    private String generateInvoiceReference() {
        LocalDateTime now = LocalDateTime.now();
        String datePrefix = now.format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        long dailyCount = invoiceRepository.countByIssueDate(now) + 1;
        return String.format("INV-%s-%04d", datePrefix, dailyCount);
    }

    private String saveInvoicePdf(byte[] pdfBytes, String fileName) throws IOException {
        if (!saveFiles) {
            String mockPath = uploadDir + "/" + fileName;
            log.info("Test mode: Skipping file creation for {}. Mock path: {}", fileName, mockPath);
            return mockPath;
        }

        Path storageDir = Paths.get(uploadDir);
        Files.createDirectories(storageDir);
        Path filePath = storageDir.resolve(fileName);
        Files.write(filePath, pdfBytes);

        log.info("Invoice PDF saved to: {}", filePath.toString());
        return filePath.toString();
    }

    private InvoiceDto convertToDto(Invoice invoice) {
        String clientName = "";
        if (invoice.getRental().getClient() instanceof Individual) {
            Individual individual = (Individual) invoice.getRental().getClient();
            clientName = individual.getFirstName() + " " + individual.getLastName();
        } else if (invoice.getRental().getClient() instanceof LegalEntity) {
            LegalEntity legalEntity = (LegalEntity) invoice.getRental().getClient();
            clientName = legalEntity.getCompanyName();
        }

        return InvoiceDto.builder()
                .id(invoice.getId())
                .invoiceReference(invoice.getInvoiceReference())
                .version(invoice.getVersion())
                .fileName(invoice.getFileName())
                .filePath(invoice.getFilePath())
                .createdAt(invoice.getCreatedAt())
                .updatedAt(invoice.getUpdatedAt())
                .status(invoice.getStatus())
                .rentalId(invoice.getRental().getId())
                .totalAmount(invoice.getTotalAmount())
                .issueDate(invoice.getIssueDate())
                .dueDate(invoice.getDueDate())
                .cancellationReason(invoice.getCancellationReason())
                .cancelledAt(invoice.getCancelledAt())
                .cancelledBy(invoice.getCancelledBy() != null ? convertUserToDto(invoice.getCancelledBy()) : null)
                .generatedBy(invoice.getGeneratedBy() != null ? convertUserToDto(invoice.getGeneratedBy()) : null)
                .notes(invoice.getNotes())
                .clientName(clientName)
                .vehicleBrand(invoice.getRental().getVehicle().getBrand())
                .vehicleModel(String.valueOf(invoice.getRental().getVehicle().getModel()))
                .rentalStartDate(invoice.getRental().getStartDate())
                .rentalEndDate(invoice.getRental().getEndDate())
                .build();
    }

    private UserDto convertUserToDto(User user) {
        if (user == null) return null;

        UserDto userDto = new UserDto();
        userDto.setId((long) user.getId());
        userDto.setKeycloakId(user.getKeycloakId());
        userDto.setEmail(user.getEmail());
        userDto.setFirstName(user.getFirstName());
        userDto.setLastName(user.getLastName());
        return userDto;
    }
}