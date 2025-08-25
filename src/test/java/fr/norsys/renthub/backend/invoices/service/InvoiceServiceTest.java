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
import fr.norsys.renthub.backend.vehicles.model.Vehicle;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import java.io.ByteArrayInputStream;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Row;

@ExtendWith(MockitoExtension.class)
class InvoiceServiceTest {

    @Mock
    private InvoiceRepository invoiceRepository;

    @Mock
    private RentalRepository rentalRepository;

    @Mock
    private InvoicePdfService invoicePdfService;

    @InjectMocks
    private InvoiceService invoiceService;

    private Invoice invoice;
    private Rental rental;
    private Individual individualClient;
    private LegalEntity legalEntityClient;
    private Vehicle vehicle;
    private User user;
    private byte[] samplePdfBytes;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(invoiceService, "uploadDir", "test-uploads/invoices");
        ReflectionTestUtils.setField(invoiceService, "saveFiles", false);

        user = new User();
        user.setId(1L);
        user.setKeycloakId("test-keycloak-id");
        user.setEmail("test@example.com");
        user.setFirstName("Test");
        user.setLastName("User");

        vehicle = new Vehicle();
        vehicle.setId(1L);
        vehicle.setBrand("Toyota");
        vehicle.setModel(2020L);
        vehicle.setPlateNumber("ABC-123");
        vehicle.setColor("Red");

        individualClient = new Individual();
        individualClient.setId(1L);
        individualClient.setFirstName("John");
        individualClient.setLastName("Doe");
        individualClient.setEmail("john.doe@example.com");
        individualClient.setPhone("+212-123-456789");
        individualClient.setCin("AB123456");

        legalEntityClient = new LegalEntity();
        legalEntityClient.setId(2L);
        legalEntityClient.setCompanyName("Acme Corp");
        legalEntityClient.setBusinessEmail("contact@acme.com");
        legalEntityClient.setBusinessPhone("+212-987-654321");
        legalEntityClient.setTaxId("TAX123456");

        rental = new Rental();
        rental.setId(1L);
        rental.setClient(individualClient);
        rental.setVehicle(vehicle);
        rental.setStartDate(LocalDateTime.now().plusDays(1));
        rental.setEndDate(LocalDateTime.now().plusDays(5));
        rental.setRentalStatus(RentalStatus.CONFIRMED);
        rental.setTotalAmount(new BigDecimal("400.00"));

        invoice = Invoice.builder()
                .id(1L)
                .invoiceReference("INV-20250101-0001")
                .version(1)
                .fileName("invoice-INV-20250101-0001.pdf")
                .filePath("test-uploads/invoices/invoice-INV-20250101-0001.pdf")
                .status(InvoiceStatus.GENERATED)
                .rental(rental)
                .totalAmount(new BigDecimal("400.00"))
                .issueDate(LocalDateTime.now())
                .dueDate(LocalDateTime.now().plusDays(30))
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .generatedBy(user)
                .build();

        samplePdfBytes = "Sample PDF content".getBytes();
    }

    @Test
    void getInvoiceById_shouldReturnInvoiceDto_whenInvoiceExists() {
        when(invoiceRepository.findById(1L)).thenReturn(Optional.of(invoice));

        InvoiceDto result = invoiceService.getInvoiceById(1L);

        assertNotNull(result);
        assertEquals(1L, result.getId());
        assertEquals("INV-20250101-0001", result.getInvoiceReference());
        assertEquals(InvoiceStatus.GENERATED, result.getStatus());
        assertEquals("John Doe", result.getClientName());
        assertEquals("Toyota", result.getVehicleBrand());
        assertEquals("2020", result.getVehicleModel());
        verify(invoiceRepository).findById(1L);
    }

    @Test
    void getInvoiceById_shouldThrowException_whenInvoiceNotExists() {
        when(invoiceRepository.findById(999L)).thenReturn(Optional.empty());

        InvoiceNotFoundException exception = assertThrows(InvoiceNotFoundException.class, () -> {
            invoiceService.getInvoiceById(999L);
        });

        assertTrue(exception.getMessage().contains("Invoice not found with ID: 999"));
        verify(invoiceRepository).findById(999L);
    }

    @Test
    void getInvoiceById_shouldHandleLegalEntityClient() {
        rental.setClient(legalEntityClient);
        when(invoiceRepository.findById(1L)).thenReturn(Optional.of(invoice));

        InvoiceDto result = invoiceService.getInvoiceById(1L);

        assertNotNull(result);
        assertEquals("Acme Corp", result.getClientName());
        verify(invoiceRepository).findById(1L);
    }

    @Test
    void getInvoicesByRentalId_shouldReturnListOfInvoices() {
        List<Invoice> invoices = Arrays.asList(invoice);
        when(invoiceRepository.findByRentalIdOrderByVersionDesc(1L)).thenReturn(invoices);

        List<InvoiceDto> result = invoiceService.getInvoicesByRentalId(1L);

        assertNotNull(result);
        assertEquals(1, result.size());
        assertEquals("INV-20250101-0001", result.get(0).getInvoiceReference());
        verify(invoiceRepository).findByRentalIdOrderByVersionDesc(1L);
    }

    @Test
    void getInvoicesByRentalId_shouldReturnEmptyList_whenNoInvoices() {
        when(invoiceRepository.findByRentalIdOrderByVersionDesc(1L)).thenReturn(Collections.emptyList());

        List<InvoiceDto> result = invoiceService.getInvoicesByRentalId(1L);

        assertNotNull(result);
        assertTrue(result.isEmpty());
        verify(invoiceRepository).findByRentalIdOrderByVersionDesc(1L);
    }

    @Test
    void generateInvoiceForRental_shouldReturnInvoiceDto_whenValidRental() {
        when(rentalRepository.findById(1L)).thenReturn(Optional.of(rental));
        when(invoiceRepository.findActiveInvoicesByRentalId(1L)).thenReturn(Collections.emptyList());
        when(invoiceRepository.findMaxVersionByRentalId(1L)).thenReturn(Optional.empty());
        when(invoiceRepository.countByIssueDate(any(LocalDateTime.class))).thenReturn(0L);
        when(invoicePdfService.generateInvoicePdf(any(Invoice.class))).thenReturn(samplePdfBytes);
        when(invoiceRepository.save(any(Invoice.class))).thenReturn(invoice);

        InvoiceDto result = invoiceService.generateInvoiceForRental(1L, user);

        assertNotNull(result);
        assertEquals(1L, result.getId());
        assertEquals(InvoiceStatus.GENERATED, result.getStatus());
        verify(rentalRepository).findById(1L);
        verify(invoiceRepository).findActiveInvoicesByRentalId(1L);
        verify(invoiceRepository).findMaxVersionByRentalId(1L);
        verify(invoicePdfService).generateInvoicePdf(any(Invoice.class));
        verify(invoiceRepository).save(any(Invoice.class));
    }

    @Test
    void generateInvoiceForRental_shouldThrowException_whenRentalNotFound() {
        when(rentalRepository.findById(999L)).thenReturn(Optional.empty());

        RentalNotFoundException exception = assertThrows(RentalNotFoundException.class, () -> {
            invoiceService.generateInvoiceForRental(999L, user);
        });

        assertTrue(exception.getMessage().contains("Rental not found with ID: 999"));
        verify(rentalRepository).findById(999L);
        verify(invoiceRepository, never()).save(any(Invoice.class));
    }

    @Test
    void generateInvoiceForRental_shouldThrowException_whenRentalStatusInvalid() {
        rental.setRentalStatus(RentalStatus.CANCELLED);
        when(rentalRepository.findById(1L)).thenReturn(Optional.of(rental));

        InvoiceGenerationException exception = assertThrows(InvoiceGenerationException.class, () -> {
            invoiceService.generateInvoiceForRental(1L, user);
        });

        assertTrue(exception.getMessage().contains("Cannot generate invoice for rental with status: CANCELLED"));
        verify(rentalRepository).findById(1L);
        verify(invoiceRepository, never()).save(any(Invoice.class));
    }

    @Test
    void generateInvoiceForRental_shouldAllowConfirmedStatus() {
        rental.setRentalStatus(RentalStatus.CONFIRMED);
        when(rentalRepository.findById(1L)).thenReturn(Optional.of(rental));
        when(invoiceRepository.findActiveInvoicesByRentalId(1L)).thenReturn(Collections.emptyList());
        when(invoiceRepository.findMaxVersionByRentalId(1L)).thenReturn(Optional.empty());
        when(invoiceRepository.countByIssueDate(any(LocalDateTime.class))).thenReturn(0L);
        when(invoicePdfService.generateInvoicePdf(any(Invoice.class))).thenReturn(samplePdfBytes);
        when(invoiceRepository.save(any(Invoice.class))).thenReturn(invoice);

        InvoiceDto result = invoiceService.generateInvoiceForRental(1L, user);

        assertNotNull(result);
        verify(invoiceRepository).save(any(Invoice.class));
    }

    @Test
    void generateInvoiceForRental_shouldAllowInProgressStatus() {
        rental.setRentalStatus(RentalStatus.IN_PROGRESS);
        when(rentalRepository.findById(1L)).thenReturn(Optional.of(rental));
        when(invoiceRepository.findActiveInvoicesByRentalId(1L)).thenReturn(Collections.emptyList());
        when(invoiceRepository.findMaxVersionByRentalId(1L)).thenReturn(Optional.empty());
        when(invoiceRepository.countByIssueDate(any(LocalDateTime.class))).thenReturn(0L);
        when(invoicePdfService.generateInvoicePdf(any(Invoice.class))).thenReturn(samplePdfBytes);
        when(invoiceRepository.save(any(Invoice.class))).thenReturn(invoice);

        InvoiceDto result = invoiceService.generateInvoiceForRental(1L, user);

        assertNotNull(result);
        verify(invoiceRepository).save(any(Invoice.class));
    }

    @Test
    void generateInvoiceForRental_shouldAllowCompletedStatus() {
        rental.setRentalStatus(RentalStatus.COMPLETED);
        when(rentalRepository.findById(1L)).thenReturn(Optional.of(rental));
        when(invoiceRepository.findActiveInvoicesByRentalId(1L)).thenReturn(Collections.emptyList());
        when(invoiceRepository.findMaxVersionByRentalId(1L)).thenReturn(Optional.empty());
        when(invoiceRepository.countByIssueDate(any(LocalDateTime.class))).thenReturn(0L);
        when(invoicePdfService.generateInvoicePdf(any(Invoice.class))).thenReturn(samplePdfBytes);
        when(invoiceRepository.save(any(Invoice.class))).thenReturn(invoice);

        InvoiceDto result = invoiceService.generateInvoiceForRental(1L, user);

        assertNotNull(result);
        verify(invoiceRepository).save(any(Invoice.class));
    }

    @Test
    void generateInvoiceForRental_shouldThrowException_whenActiveInvoiceExists() {
        when(rentalRepository.findById(1L)).thenReturn(Optional.of(rental));
        when(invoiceRepository.findActiveInvoicesByRentalId(1L)).thenReturn(Arrays.asList(invoice));

        InvoiceGenerationException exception = assertThrows(InvoiceGenerationException.class, () -> {
            invoiceService.generateInvoiceForRental(1L, user);
        });

        assertEquals("An active invoice already exists for this rental", exception.getMessage());
        verify(rentalRepository).findById(1L);
        verify(invoiceRepository).findActiveInvoicesByRentalId(1L);
        verify(invoiceRepository, never()).save(any(Invoice.class));
    }

    @Test
    void generateInvoiceForRental_shouldIncrementVersionNumber() {
        when(rentalRepository.findById(1L)).thenReturn(Optional.of(rental));
        when(invoiceRepository.findActiveInvoicesByRentalId(1L)).thenReturn(Collections.emptyList());
        when(invoiceRepository.findMaxVersionByRentalId(1L)).thenReturn(Optional.of(2));
        when(invoiceRepository.countByIssueDate(any(LocalDateTime.class))).thenReturn(0L);
        when(invoicePdfService.generateInvoicePdf(any(Invoice.class))).thenReturn(samplePdfBytes);
        when(invoiceRepository.save(any(Invoice.class))).thenAnswer(invocation -> {
            Invoice savedInvoice = invocation.getArgument(0);
            assertEquals(3, savedInvoice.getVersion());
            return savedInvoice;
        });

        InvoiceDto result = invoiceService.generateInvoiceForRental(1L, user);

        assertNotNull(result);
        verify(invoiceRepository).findMaxVersionByRentalId(1L);
        verify(invoiceRepository).save(any(Invoice.class));
    }

    @Test
    void generateInvoiceForRental_shouldGenerateCorrectReference() {
        when(rentalRepository.findById(1L)).thenReturn(Optional.of(rental));
        when(invoiceRepository.findActiveInvoicesByRentalId(1L)).thenReturn(Collections.emptyList());
        when(invoiceRepository.findMaxVersionByRentalId(1L)).thenReturn(Optional.empty());
        when(invoiceRepository.countByIssueDate(any(LocalDateTime.class))).thenReturn(5L);
        when(invoicePdfService.generateInvoicePdf(any(Invoice.class))).thenReturn(samplePdfBytes);
        when(invoiceRepository.save(any(Invoice.class))).thenAnswer(invocation -> {
            Invoice savedInvoice = invocation.getArgument(0);
            String expectedPrefix = "INV-" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
            assertTrue(savedInvoice.getInvoiceReference().startsWith(expectedPrefix));
            assertTrue(savedInvoice.getInvoiceReference().endsWith("-0006"));
            return savedInvoice;
        });

        InvoiceDto result = invoiceService.generateInvoiceForRental(1L, user);

        assertNotNull(result);
        verify(invoiceRepository).countByIssueDate(any(LocalDateTime.class));
    }

    @Test
    void generateInvoiceForRental_shouldThrowException_whenPdfGenerationFails() {
        when(rentalRepository.findById(1L)).thenReturn(Optional.of(rental));
        when(invoiceRepository.findActiveInvoicesByRentalId(1L)).thenReturn(Collections.emptyList());
        when(invoiceRepository.findMaxVersionByRentalId(1L)).thenReturn(Optional.empty());
        when(invoiceRepository.countByIssueDate(any(LocalDateTime.class))).thenReturn(0L);
        when(invoicePdfService.generateInvoicePdf(any(Invoice.class)))
                .thenThrow(new RuntimeException("PDF generation failed"));

        InvoiceGenerationException exception = assertThrows(InvoiceGenerationException.class, () -> {
            invoiceService.generateInvoiceForRental(1L, user);
        });

        assertTrue(exception.getMessage().contains("Failed to generate PDF for invoice"));
        verify(invoicePdfService).generateInvoicePdf(any(Invoice.class));
        verify(invoiceRepository, never()).save(any(Invoice.class));
    }

    @Test
    void cancelInvoice_shouldReturnCancelledInvoice_whenValidInvoice() {
        when(invoiceRepository.findById(1L)).thenReturn(Optional.of(invoice));
        when(invoiceRepository.save(any(Invoice.class))).thenAnswer(invocation -> {
            Invoice cancelledInvoice = invocation.getArgument(0);
            cancelledInvoice.setStatus(InvoiceStatus.CANCELLED);
            cancelledInvoice.setCancellationReason("Customer request");
            cancelledInvoice.setCancelledAt(LocalDateTime.now());
            cancelledInvoice.setCancelledBy(user);
            return cancelledInvoice;
        });

        InvoiceDto result = invoiceService.cancelInvoice(1L, "Customer request", user);

        assertNotNull(result);
        assertEquals(InvoiceStatus.CANCELLED, result.getStatus());
        assertEquals("Customer request", result.getCancellationReason());
        assertNotNull(result.getCancelledAt());
        verify(invoiceRepository).findById(1L);
        verify(invoiceRepository).save(any(Invoice.class));
    }

    @Test
    void cancelInvoice_shouldThrowException_whenInvoiceNotFound() {
        when(invoiceRepository.findById(999L)).thenReturn(Optional.empty());

        InvoiceNotFoundException exception = assertThrows(InvoiceNotFoundException.class, () -> {
            invoiceService.cancelInvoice(999L, "Customer request", user);
        });

        assertTrue(exception.getMessage().contains("Invoice not found with ID: 999"));
        verify(invoiceRepository).findById(999L);
        verify(invoiceRepository, never()).save(any(Invoice.class));
    }

    @Test
    void cancelInvoice_shouldThrowException_whenInvoiceAlreadyPaid() {
        invoice.setStatus(InvoiceStatus.PAID);
        when(invoiceRepository.findById(1L)).thenReturn(Optional.of(invoice));

        InvoiceGenerationException exception = assertThrows(InvoiceGenerationException.class, () -> {
            invoiceService.cancelInvoice(1L, "Customer request", user);
        });

        assertEquals("Cannot cancel a paid invoice", exception.getMessage());
        verify(invoiceRepository).findById(1L);
        verify(invoiceRepository, never()).save(any(Invoice.class));
    }

    @Test
    void cancelInvoice_shouldReturnSameInvoice_whenAlreadyCancelled() {
        invoice.setStatus(InvoiceStatus.CANCELLED);
        when(invoiceRepository.findById(1L)).thenReturn(Optional.of(invoice));

        InvoiceDto result = invoiceService.cancelInvoice(1L, "Customer request", user);

        assertNotNull(result);
        assertEquals(InvoiceStatus.CANCELLED, result.getStatus());
        verify(invoiceRepository).findById(1L);
        verify(invoiceRepository, never()).save(any(Invoice.class));
    }

    @Test
    void cancelInvoicesForRental_shouldCancelAllActiveInvoices() {
        Invoice invoice2 = Invoice.builder()
                .id(2L)
                .invoiceReference("INV-20250101-0002")
                .status(InvoiceStatus.GENERATED)
                .rental(rental)
                .build();

        List<Invoice> activeInvoices = Arrays.asList(invoice, invoice2);
        when(invoiceRepository.findActiveInvoicesByRentalId(1L)).thenReturn(activeInvoices);
        when(invoiceRepository.save(any(Invoice.class))).thenAnswer(invocation -> invocation.getArgument(0));

        invoiceService.cancelInvoicesForRental(1L, "Rental cancelled", user);

        verify(invoiceRepository).findActiveInvoicesByRentalId(1L);
        verify(invoiceRepository, times(2)).save(any(Invoice.class));
    }

    @Test
    void cancelInvoicesForRental_shouldHandleEmptyActiveInvoices() {
        when(invoiceRepository.findActiveInvoicesByRentalId(1L)).thenReturn(Collections.emptyList());

        invoiceService.cancelInvoicesForRental(1L, "Rental cancelled", user);

        verify(invoiceRepository).findActiveInvoicesByRentalId(1L);
        verify(invoiceRepository, never()).save(any(Invoice.class));
    }

    @Test
    void getInvoicePdfContent_shouldReturnPdfBytes_whenFileExists() throws IOException {
        Path tempFile = Files.createTempFile("test-invoice", ".pdf");
        Files.write(tempFile, samplePdfBytes);
        invoice.setFilePath(tempFile.toString());

        when(invoiceRepository.findById(1L)).thenReturn(Optional.of(invoice));

        byte[] result = invoiceService.getInvoicePdfContent(1L);

        assertNotNull(result);
        assertArrayEquals(samplePdfBytes, result);
        verify(invoiceRepository).findById(1L);

        Files.deleteIfExists(tempFile);
    }

    @Test
    void getInvoicePdfContent_shouldThrowException_whenInvoiceNotFound() {
        when(invoiceRepository.findById(999L)).thenReturn(Optional.empty());

        InvoiceNotFoundException exception = assertThrows(InvoiceNotFoundException.class, () -> {
            invoiceService.getInvoicePdfContent(999L);
        });

        assertTrue(exception.getMessage().contains("Invoice not found with ID: 999"));
        verify(invoiceRepository).findById(999L);
    }

    @Test
    void getInvoicePdfContent_shouldThrowException_whenFilePathIsNull() {
        invoice.setFilePath(null);
        when(invoiceRepository.findById(1L)).thenReturn(Optional.of(invoice));

        InvoiceNotFoundException exception = assertThrows(InvoiceNotFoundException.class, () -> {
            invoiceService.getInvoicePdfContent(1L);
        });

        assertTrue(exception.getMessage().contains("PDF file not found for invoice"));
        verify(invoiceRepository).findById(1L);
    }

    @Test
    void getInvoicePdfContent_shouldThrowException_whenFileDoesNotExist() {
        invoice.setFilePath("non-existent-file.pdf");
        when(invoiceRepository.findById(1L)).thenReturn(Optional.of(invoice));

        InvoiceNotFoundException exception = assertThrows(InvoiceNotFoundException.class, () -> {
            invoiceService.getInvoicePdfContent(1L);
        });

        assertTrue(exception.getMessage().contains("PDF file not found on disk"));
        verify(invoiceRepository).findById(1L);
    }

    @Test
    void convertToDto_shouldHandleIndividualClient() {
        when(invoiceRepository.findById(1L)).thenReturn(Optional.of(invoice));

        InvoiceDto result = invoiceService.getInvoiceById(1L);

        assertEquals("John Doe", result.getClientName());
        assertEquals(1L, result.getRentalId());
        assertEquals("Toyota", result.getVehicleBrand());
        assertEquals("2020", result.getVehicleModel());
        assertEquals(rental.getStartDate(), result.getRentalStartDate());
        assertEquals(rental.getEndDate(), result.getRentalEndDate());
    }

    @Test
    void convertToDto_shouldHandleLegalEntityClient() {
        rental.setClient(legalEntityClient);
        when(invoiceRepository.findById(1L)).thenReturn(Optional.of(invoice));

        InvoiceDto result = invoiceService.getInvoiceById(1L);

        assertEquals("Acme Corp", result.getClientName());
    }

    @Test
    void convertToDto_shouldHandleNullUser() {
        invoice.setGeneratedBy(null);
        invoice.setCancelledBy(null);
        when(invoiceRepository.findById(1L)).thenReturn(Optional.of(invoice));

        InvoiceDto result = invoiceService.getInvoiceById(1L);

        assertNotNull(result);
        assertNull(result.getGeneratedBy());
        assertNull(result.getCancelledBy());
    }

    @Test
    void convertToDto_shouldConvertUserToDto() {
        when(invoiceRepository.findById(1L)).thenReturn(Optional.of(invoice));

        InvoiceDto result = invoiceService.getInvoiceById(1L);

        assertNotNull(result.getGeneratedBy());
        assertEquals("test-keycloak-id", result.getGeneratedBy().getKeycloakId());
        assertEquals("test@example.com", result.getGeneratedBy().getEmail());
        assertEquals("Test", result.getGeneratedBy().getFirstName());
        assertEquals("User", result.getGeneratedBy().getLastName());
    }

    @Test
    void generateInvoiceReference_shouldFormatCorrectly() {
        when(rentalRepository.findById(1L)).thenReturn(Optional.of(rental));
        when(invoiceRepository.findActiveInvoicesByRentalId(1L)).thenReturn(Collections.emptyList());
        when(invoiceRepository.findMaxVersionByRentalId(1L)).thenReturn(Optional.empty());
        when(invoiceRepository.countByIssueDate(any(LocalDateTime.class))).thenReturn(42L);
        when(invoicePdfService.generateInvoicePdf(any(Invoice.class))).thenReturn(samplePdfBytes);
        when(invoiceRepository.save(any(Invoice.class))).thenAnswer(invocation -> {
            Invoice savedInvoice = invocation.getArgument(0);
            String reference = savedInvoice.getInvoiceReference();

            assertTrue(reference.matches("INV-\\d{8}-\\d{4}"));
            assertTrue(reference.endsWith("-0043"));

            return savedInvoice;
        });

        invoiceService.generateInvoiceForRental(1L, user);

        verify(invoiceRepository).countByIssueDate(any(LocalDateTime.class));
    }

    @Test
    void generateInvoiceForRental_shouldSetCorrectDueDate() {
        when(rentalRepository.findById(1L)).thenReturn(Optional.of(rental));
        when(invoiceRepository.findActiveInvoicesByRentalId(1L)).thenReturn(Collections.emptyList());
        when(invoiceRepository.findMaxVersionByRentalId(1L)).thenReturn(Optional.empty());
        when(invoiceRepository.countByIssueDate(any(LocalDateTime.class))).thenReturn(0L);
        when(invoicePdfService.generateInvoicePdf(any(Invoice.class))).thenReturn(samplePdfBytes);
        when(invoiceRepository.save(any(Invoice.class))).thenAnswer(invocation -> {
            Invoice savedInvoice = invocation.getArgument(0);

            LocalDateTime expectedDueDate = LocalDateTime.now().plusDays(30);
            LocalDateTime actualDueDate = savedInvoice.getDueDate();

            assertTrue(Math.abs(java.time.Duration.between(expectedDueDate, actualDueDate).toMinutes()) < 1);

            return savedInvoice;
        });

        invoiceService.generateInvoiceForRental(1L, user);
    }

    @Test
    void generateInvoiceForRental_shouldCopyTotalAmountFromRental() {
        BigDecimal expectedAmount = new BigDecimal("750.50");
        rental.setTotalAmount(expectedAmount);

        when(rentalRepository.findById(1L)).thenReturn(Optional.of(rental));
        when(invoiceRepository.findActiveInvoicesByRentalId(1L)).thenReturn(Collections.emptyList());
        when(invoiceRepository.findMaxVersionByRentalId(1L)).thenReturn(Optional.empty());
        when(invoiceRepository.countByIssueDate(any(LocalDateTime.class))).thenReturn(0L);
        when(invoicePdfService.generateInvoicePdf(any(Invoice.class))).thenReturn(samplePdfBytes);
        when(invoiceRepository.save(any(Invoice.class))).thenAnswer(invocation -> {
            Invoice savedInvoice = invocation.getArgument(0);
            assertEquals(expectedAmount, savedInvoice.getTotalAmount());
            return savedInvoice;
        });

        invoiceService.generateInvoiceForRental(1L, user);
    }

    @Test
    void getAllInvoices_shouldReturnListOfInvoiceDtos_whenInvoicesExist() {
        Invoice invoice2 = Invoice.builder()
                .id(2L)
                .invoiceReference("INV-20250101-0002")
                .version(1)
                .status(InvoiceStatus.SENT)
                .rental(rental)
                .totalAmount(new BigDecimal("300.00"))
                .createdAt(LocalDateTime.now())
                .build();

        List<Invoice> invoices = Arrays.asList(invoice, invoice2);
        when(invoiceRepository.findAll()).thenReturn(invoices);

        List<InvoiceDto> result = invoiceService.getAllInvoices();

        assertNotNull(result);
        assertEquals(2, result.size());
        assertEquals("INV-20250101-0001", result.get(0).getInvoiceReference());
        assertEquals("INV-20250101-0002", result.get(1).getInvoiceReference());
        assertEquals(InvoiceStatus.GENERATED, result.get(0).getStatus());
        assertEquals(InvoiceStatus.SENT, result.get(1).getStatus());
        verify(invoiceRepository).findAll();
    }

    @Test
    void getAllInvoices_shouldReturnEmptyList_whenNoInvoicesExist() {
        when(invoiceRepository.findAll()).thenReturn(Collections.emptyList());

        List<InvoiceDto> result = invoiceService.getAllInvoices();

        assertNotNull(result);
        assertTrue(result.isEmpty());
        verify(invoiceRepository).findAll();
    }
    @Test
    void exportInvoicesToExcel_shouldReturnExcelBytes_whenInvoicesExist() throws IOException {
        Invoice invoice2 = Invoice.builder()
                .id(2L)
                .invoiceReference("INV-20250101-0002")
                .version(2)
                .status(InvoiceStatus.CANCELLED)
                .rental(rental)
                .totalAmount(new BigDecimal("300.00"))
                .createdAt(LocalDateTime.now().minusDays(1))
                .dueDate(LocalDateTime.now().plusDays(15))
                .cancelledAt(LocalDateTime.now())
                .cancellationReason("Client request")
                .build();

        List<Invoice> invoices = Arrays.asList(invoice, invoice2);
        when(invoiceRepository.findAll()).thenReturn(invoices);

        byte[] result = invoiceService.exportInvoicesToExcel();

        assertNotNull(result);
        assertTrue(result.length > 0);
        verify(invoiceRepository).findAll();
    }

    @Test
    void exportInvoicesToExcel_shouldCreateCorrectExcelStructure() throws IOException {
        List<Invoice> invoices = Arrays.asList(invoice);
        when(invoiceRepository.findAll()).thenReturn(invoices);

        byte[] result = invoiceService.exportInvoicesToExcel();

        assertNotNull(result);
        assertTrue(result.length > 0);

        try (Workbook workbook = new XSSFWorkbook(new ByteArrayInputStream(result))) {
            Sheet sheet = workbook.getSheet("Factures");
            assertNotNull(sheet);

            Row headerRow = sheet.getRow(0);
            assertNotNull(headerRow);
            assertEquals("Référence", headerRow.getCell(0).getStringCellValue());
            assertEquals("Version", headerRow.getCell(1).getStringCellValue());
            assertEquals("Date de création", headerRow.getCell(2).getStringCellValue());
            assertEquals("Montant total", headerRow.getCell(3).getStringCellValue());
            assertEquals("Statut", headerRow.getCell(4).getStringCellValue());
            assertEquals("Client", headerRow.getCell(5).getStringCellValue());
            assertEquals("Véhicule", headerRow.getCell(6).getStringCellValue());
            assertEquals("Date d'échéance", headerRow.getCell(7).getStringCellValue());
            assertEquals("Date d'annulation", headerRow.getCell(8).getStringCellValue());
            assertEquals("Raison d'annulation", headerRow.getCell(9).getStringCellValue());

            Row dataRow = sheet.getRow(1);
            assertNotNull(dataRow);
            assertEquals("INV-20250101-0001", dataRow.getCell(0).getStringCellValue());
            assertEquals(1, (int) dataRow.getCell(1).getNumericCellValue());
            assertEquals("GENERATED", dataRow.getCell(4).getStringCellValue());
            assertEquals("John Doe", dataRow.getCell(5).getStringCellValue());
            assertEquals("Toyota 2020", dataRow.getCell(6).getStringCellValue());
        }

        verify(invoiceRepository).findAll();
    }

    @Test
    void exportInvoicesToExcel_shouldHandleIndividualClient() throws IOException {
        List<Invoice> invoices = Arrays.asList(invoice);
        when(invoiceRepository.findAll()).thenReturn(invoices);

        byte[] result = invoiceService.exportInvoicesToExcel();

        assertNotNull(result);
        assertTrue(result.length > 0);

        try (Workbook workbook = new XSSFWorkbook(new ByteArrayInputStream(result))) {
            Sheet sheet = workbook.getSheet("Factures");
            Row dataRow = sheet.getRow(1);
            assertEquals("John Doe", dataRow.getCell(5).getStringCellValue());
        }

        verify(invoiceRepository).findAll();
    }

    @Test
    void exportInvoicesToExcel_shouldHandleLegalEntityClient() throws IOException {
        rental.setClient(legalEntityClient);
        List<Invoice> invoices = Arrays.asList(invoice);
        when(invoiceRepository.findAll()).thenReturn(invoices);

        byte[] result = invoiceService.exportInvoicesToExcel();

        assertNotNull(result);
        assertTrue(result.length > 0);

        try (Workbook workbook = new XSSFWorkbook(new ByteArrayInputStream(result))) {
            Sheet sheet = workbook.getSheet("Factures");
            Row dataRow = sheet.getRow(1);
            assertEquals("Acme Corp", dataRow.getCell(5).getStringCellValue());
        }

        verify(invoiceRepository).findAll();
    }

    @Test
    void exportInvoicesToExcel_shouldHandleNullDates() throws IOException {
        invoice.setDueDate(null);
        invoice.setCancelledAt(null);
        invoice.setCancellationReason(null);

        List<Invoice> invoices = Arrays.asList(invoice);
        when(invoiceRepository.findAll()).thenReturn(invoices);

        byte[] result = invoiceService.exportInvoicesToExcel();

        assertNotNull(result);
        assertTrue(result.length > 0);

        try (Workbook workbook = new XSSFWorkbook(new ByteArrayInputStream(result))) {
            Sheet sheet = workbook.getSheet("Factures");
            Row dataRow = sheet.getRow(1);
            assertEquals("", dataRow.getCell(7).getStringCellValue());
            assertEquals("", dataRow.getCell(8).getStringCellValue());
            assertEquals("", dataRow.getCell(9).getStringCellValue());
        }

        verify(invoiceRepository).findAll();
    }

    @Test
    void exportInvoicesToExcel_shouldReturnEmptyExcelFile_whenNoInvoices() throws IOException {
        when(invoiceRepository.findAll()).thenReturn(Collections.emptyList());

        byte[] result = invoiceService.exportInvoicesToExcel();

        assertNotNull(result);
        assertTrue(result.length > 0);

        try (Workbook workbook = new XSSFWorkbook(new ByteArrayInputStream(result))) {
            Sheet sheet = workbook.getSheet("Factures");
            assertNotNull(sheet);
            assertEquals(0, sheet.getLastRowNum());
        }

        verify(invoiceRepository).findAll();
    }

    @Test
    void exportInvoicesToExcel_shouldFormatDatesCorrectly() throws IOException {
        LocalDateTime testDate = LocalDateTime.of(2025, 1, 15, 14, 30);
        invoice.setCreatedAt(testDate);
        invoice.setDueDate(testDate.plusDays(30));

        List<Invoice> invoices = Arrays.asList(invoice);
        when(invoiceRepository.findAll()).thenReturn(invoices);

        byte[] result = invoiceService.exportInvoicesToExcel();

        assertNotNull(result);

        try (Workbook workbook = new XSSFWorkbook(new ByteArrayInputStream(result))) {
            Sheet sheet = workbook.getSheet("Factures");
            Row dataRow = sheet.getRow(1);
            assertEquals("15/01/2025 14:30", dataRow.getCell(2).getStringCellValue());
            assertEquals("14/02/2025 14:30", dataRow.getCell(7).getStringCellValue());
        }

        verify(invoiceRepository).findAll();
    }

    @Test
    void exportInvoicesToExcel_shouldHandleMultipleInvoicesWithDifferentClients() throws IOException {
        Rental rental2 = new Rental();
        rental2.setClient(legalEntityClient);
        rental2.setVehicle(vehicle);

        Invoice invoice2 = Invoice.builder()
                .id(2L)
                .invoiceReference("INV-20250101-0002")
                .version(1)
                .status(InvoiceStatus.PAID)
                .rental(rental2)
                .totalAmount(new BigDecimal("600.00"))
                .createdAt(LocalDateTime.now())
                .build();

        List<Invoice> invoices = Arrays.asList(invoice, invoice2);
        when(invoiceRepository.findAll()).thenReturn(invoices);

        byte[] result = invoiceService.exportInvoicesToExcel();

        assertNotNull(result);

        try (Workbook workbook = new XSSFWorkbook(new ByteArrayInputStream(result))) {
            Sheet sheet = workbook.getSheet("Factures");

            Row firstDataRow = sheet.getRow(1);
            assertEquals("John Doe", firstDataRow.getCell(5).getStringCellValue());

            Row secondDataRow = sheet.getRow(2);
            assertEquals("Acme Corp", secondDataRow.getCell(5).getStringCellValue());
        }

        verify(invoiceRepository).findAll();
    }

    @Test
    void getAllActiveInvoices_shouldReturnOnlyActiveInvoices() {
        Invoice archivedInvoice = Invoice.builder()
                .id(2L)
                .invoiceReference("INV-20250101-0002")
                .status(InvoiceStatus.ARCHIVED)
                .rental(rental)
                .build();

        Invoice activeInvoice = Invoice.builder()
                .id(3L)
                .invoiceReference("INV-20250101-0003")
                .status(InvoiceStatus.GENERATED)
                .rental(rental)
                .build();

        List<Invoice> allInvoices = Arrays.asList(invoice, archivedInvoice, activeInvoice);
        when(invoiceRepository.findAll()).thenReturn(allInvoices);

        List<InvoiceDto> result = invoiceService.getAllActiveInvoices();

        assertNotNull(result);
        assertEquals(2, result.size());
        assertTrue(result.stream().noneMatch(inv -> inv.getStatus() == InvoiceStatus.ARCHIVED));
        verify(invoiceRepository).findAll();
    }

    @Test
    void getAllActiveInvoices_shouldReturnEmptyList_whenOnlyArchivedInvoicesExist() {
        Invoice archivedInvoice = Invoice.builder()
                .id(2L)
                .status(InvoiceStatus.ARCHIVED)
                .rental(rental)
                .build();

        when(invoiceRepository.findAll()).thenReturn(Arrays.asList(archivedInvoice));

        List<InvoiceDto> result = invoiceService.getAllActiveInvoices();

        assertNotNull(result);
        assertTrue(result.isEmpty());
        verify(invoiceRepository).findAll();
    }

    @Test
    void getAllArchivedInvoices_shouldReturnOnlyArchivedInvoices() {
        Invoice archivedInvoice1 = Invoice.builder()
                .id(2L)
                .invoiceReference("INV-20250101-0002")
                .status(InvoiceStatus.ARCHIVED)
                .rental(rental)
                .build();

        Invoice archivedInvoice2 = Invoice.builder()
                .id(3L)
                .invoiceReference("INV-20250101-0003")
                .status(InvoiceStatus.ARCHIVED)
                .rental(rental)
                .build();

        List<Invoice> allInvoices = Arrays.asList(invoice, archivedInvoice1, archivedInvoice2);
        when(invoiceRepository.findAll()).thenReturn(allInvoices);

        List<InvoiceDto> result = invoiceService.getAllArchivedInvoices();

        assertNotNull(result);
        assertEquals(2, result.size());
        assertTrue(result.stream().allMatch(inv -> inv.getStatus() == InvoiceStatus.ARCHIVED));
        verify(invoiceRepository).findAll();
    }

    @Test
    void getAllArchivedInvoices_shouldReturnEmptyList_whenNoArchivedInvoicesExist() {
        when(invoiceRepository.findAll()).thenReturn(Arrays.asList(invoice));

        List<InvoiceDto> result = invoiceService.getAllArchivedInvoices();

        assertNotNull(result);
        assertTrue(result.isEmpty());
        verify(invoiceRepository).findAll();
    }

    @Test
    void archiveInvoice_shouldReturnArchivedInvoice_whenInvoiceIsPaid() {
        invoice.setStatus(InvoiceStatus.PAID);
        when(invoiceRepository.findById(1L)).thenReturn(Optional.of(invoice));
        when(invoiceRepository.save(any(Invoice.class))).thenAnswer(invocation -> {
            Invoice archivedInvoice = invocation.getArgument(0);
            archivedInvoice.setStatus(InvoiceStatus.ARCHIVED);
            archivedInvoice.setUpdatedAt(LocalDateTime.now());
            return archivedInvoice;
        });

        InvoiceDto result = invoiceService.archiveInvoice(1L, user);

        assertNotNull(result);
        assertEquals(InvoiceStatus.ARCHIVED, result.getStatus());
        verify(invoiceRepository).findById(1L);
        verify(invoiceRepository).save(any(Invoice.class));
    }

    @Test
    void archiveInvoice_shouldReturnArchivedInvoice_whenInvoiceIsCancelled() {
        invoice.setStatus(InvoiceStatus.CANCELLED);
        when(invoiceRepository.findById(1L)).thenReturn(Optional.of(invoice));
        when(invoiceRepository.save(any(Invoice.class))).thenAnswer(invocation -> {
            Invoice archivedInvoice = invocation.getArgument(0);
            archivedInvoice.setStatus(InvoiceStatus.ARCHIVED);
            archivedInvoice.setUpdatedAt(LocalDateTime.now());
            return archivedInvoice;
        });

        InvoiceDto result = invoiceService.archiveInvoice(1L, user);

        assertNotNull(result);
        assertEquals(InvoiceStatus.ARCHIVED, result.getStatus());
        verify(invoiceRepository).findById(1L);
        verify(invoiceRepository).save(any(Invoice.class));
    }

    @Test
    void archiveInvoice_shouldThrowException_whenInvoiceNotFound() {
        when(invoiceRepository.findById(999L)).thenReturn(Optional.empty());

        InvoiceNotFoundException exception = assertThrows(InvoiceNotFoundException.class, () -> {
            invoiceService.archiveInvoice(999L, user);
        });

        assertTrue(exception.getMessage().contains("Invoice not found with ID: 999"));
        verify(invoiceRepository).findById(999L);
        verify(invoiceRepository, never()).save(any(Invoice.class));
    }

    @Test
    void archiveInvoice_shouldReturnSameInvoice_whenAlreadyArchived() {
        invoice.setStatus(InvoiceStatus.ARCHIVED);
        when(invoiceRepository.findById(1L)).thenReturn(Optional.of(invoice));

        InvoiceDto result = invoiceService.archiveInvoice(1L, user);

        assertNotNull(result);
        assertEquals(InvoiceStatus.ARCHIVED, result.getStatus());
        verify(invoiceRepository).findById(1L);
        verify(invoiceRepository, never()).save(any(Invoice.class));
    }

    @Test
    void archiveInvoice_shouldThrowException_whenInvoiceIsGenerated() {
        invoice.setStatus(InvoiceStatus.GENERATED);
        when(invoiceRepository.findById(1L)).thenReturn(Optional.of(invoice));

        InvoiceGenerationException exception = assertThrows(InvoiceGenerationException.class, () -> {
            invoiceService.archiveInvoice(1L, user);
        });

        assertTrue(exception.getMessage().contains("Cannot archive invoice with status: GENERATED"));
        verify(invoiceRepository).findById(1L);
        verify(invoiceRepository, never()).save(any(Invoice.class));
    }

    @Test
    void archiveInvoice_shouldThrowException_whenInvoiceIsSent() {
        invoice.setStatus(InvoiceStatus.SENT);
        when(invoiceRepository.findById(1L)).thenReturn(Optional.of(invoice));

        InvoiceGenerationException exception = assertThrows(InvoiceGenerationException.class, () -> {
            invoiceService.archiveInvoice(1L, user);
        });

        assertTrue(exception.getMessage().contains("Cannot archive invoice with status: SENT"));
        verify(invoiceRepository).findById(1L);
        verify(invoiceRepository, never()).save(any(Invoice.class));
    }

    @Test
    void restoreInvoice_shouldRestoreToCancelled_whenInvoiceWasCancelled() {
        invoice.setStatus(InvoiceStatus.ARCHIVED);
        invoice.setCancelledAt(LocalDateTime.now());
        when(invoiceRepository.findById(1L)).thenReturn(Optional.of(invoice));
        when(invoiceRepository.save(any(Invoice.class))).thenAnswer(invocation -> {
            Invoice restoredInvoice = invocation.getArgument(0);
            restoredInvoice.setStatus(InvoiceStatus.CANCELLED);
            restoredInvoice.setUpdatedAt(LocalDateTime.now());
            return restoredInvoice;
        });

        InvoiceDto result = invoiceService.restoreInvoice(1L, user);

        assertNotNull(result);
        assertEquals(InvoiceStatus.CANCELLED, result.getStatus());
        verify(invoiceRepository).findById(1L);
        verify(invoiceRepository).save(any(Invoice.class));
    }

    @Test
    void restoreInvoice_shouldRestoreToPaid_whenInvoiceWasNotCancelled() {
        invoice.setStatus(InvoiceStatus.ARCHIVED);
        invoice.setCancelledAt(null);
        when(invoiceRepository.findById(1L)).thenReturn(Optional.of(invoice));
        when(invoiceRepository.save(any(Invoice.class))).thenAnswer(invocation -> {
            Invoice restoredInvoice = invocation.getArgument(0);
            restoredInvoice.setStatus(InvoiceStatus.PAID);
            restoredInvoice.setUpdatedAt(LocalDateTime.now());
            return restoredInvoice;
        });

        InvoiceDto result = invoiceService.restoreInvoice(1L, user);

        assertNotNull(result);
        assertEquals(InvoiceStatus.PAID, result.getStatus());
        verify(invoiceRepository).findById(1L);
        verify(invoiceRepository).save(any(Invoice.class));
    }

    @Test
    void restoreInvoice_shouldThrowException_whenInvoiceNotFound() {
        when(invoiceRepository.findById(999L)).thenReturn(Optional.empty());

        InvoiceNotFoundException exception = assertThrows(InvoiceNotFoundException.class, () -> {
            invoiceService.restoreInvoice(999L, user);
        });

        assertTrue(exception.getMessage().contains("Invoice not found with ID: 999"));
        verify(invoiceRepository).findById(999L);
        verify(invoiceRepository, never()).save(any(Invoice.class));
    }

    @Test
    void restoreInvoice_shouldThrowException_whenInvoiceIsNotArchived() {
        invoice.setStatus(InvoiceStatus.GENERATED);
        when(invoiceRepository.findById(1L)).thenReturn(Optional.of(invoice));

        InvoiceGenerationException exception = assertThrows(InvoiceGenerationException.class, () -> {
            invoiceService.restoreInvoice(1L, user);
        });

        assertTrue(exception.getMessage().contains("Cannot restore invoice with status: GENERATED"));
        verify(invoiceRepository).findById(1L);
        verify(invoiceRepository, never()).save(any(Invoice.class));
    }

    @Test
    void deleteInvoice_shouldDeleteInvoice_whenInvoiceIsCancelled() throws IOException {
        Path tempFile = Files.createTempFile("test-invoice", ".pdf");
        Files.write(tempFile, samplePdfBytes);

        invoice.setStatus(InvoiceStatus.CANCELLED);
        invoice.setFilePath(tempFile.toString());
        when(invoiceRepository.findById(1L)).thenReturn(Optional.of(invoice));

        invoiceService.deleteInvoice(1L, user);

        verify(invoiceRepository).findById(1L);
        verify(invoiceRepository).delete(invoice);
        assertFalse(Files.exists(tempFile));
    }

    @Test
    void deleteInvoice_shouldDeleteInvoice_whenInvoiceIsArchived() {
        invoice.setStatus(InvoiceStatus.ARCHIVED);
        when(invoiceRepository.findById(1L)).thenReturn(Optional.of(invoice));

        invoiceService.deleteInvoice(1L, user);

        verify(invoiceRepository).findById(1L);
        verify(invoiceRepository).delete(invoice);
    }

    @Test
    void deleteInvoice_shouldThrowException_whenInvoiceNotFound() {
        when(invoiceRepository.findById(999L)).thenReturn(Optional.empty());

        InvoiceNotFoundException exception = assertThrows(InvoiceNotFoundException.class, () -> {
            invoiceService.deleteInvoice(999L, user);
        });

        assertTrue(exception.getMessage().contains("Invoice not found with ID: 999"));
        verify(invoiceRepository).findById(999L);
        verify(invoiceRepository, never()).delete(any(Invoice.class));
    }

    @Test
    void deleteInvoice_shouldThrowException_whenInvoiceIsGenerated() {
        invoice.setStatus(InvoiceStatus.GENERATED);
        when(invoiceRepository.findById(1L)).thenReturn(Optional.of(invoice));

        InvoiceGenerationException exception = assertThrows(InvoiceGenerationException.class, () -> {
            invoiceService.deleteInvoice(1L, user);
        });

        assertTrue(exception.getMessage().contains("Cannot delete invoice with status: GENERATED"));
        verify(invoiceRepository).findById(1L);
        verify(invoiceRepository, never()).delete(any(Invoice.class));
    }

    @Test
    void deleteInvoice_shouldThrowException_whenInvoiceIsPaid() {
        invoice.setStatus(InvoiceStatus.PAID);
        when(invoiceRepository.findById(1L)).thenReturn(Optional.of(invoice));

        InvoiceGenerationException exception = assertThrows(InvoiceGenerationException.class, () -> {
            invoiceService.deleteInvoice(1L, user);
        });

        assertTrue(exception.getMessage().contains("Cannot delete invoice with status: PAID"));
        verify(invoiceRepository).findById(1L);
        verify(invoiceRepository, never()).delete(any(Invoice.class));
    }

    @Test
    void deleteInvoice_shouldHandleNullFilePath() {
        invoice.setStatus(InvoiceStatus.CANCELLED);
        invoice.setFilePath(null);
        when(invoiceRepository.findById(1L)).thenReturn(Optional.of(invoice));

        invoiceService.deleteInvoice(1L, user);

        verify(invoiceRepository).findById(1L);
        verify(invoiceRepository).delete(invoice);
    }

    @Test
    void deleteInvoice_shouldHandleNonExistentFile() {
        invoice.setStatus(InvoiceStatus.CANCELLED);
        invoice.setFilePath("non-existent-file.pdf");
        when(invoiceRepository.findById(1L)).thenReturn(Optional.of(invoice));

        invoiceService.deleteInvoice(1L, user);

        verify(invoiceRepository).findById(1L);
        verify(invoiceRepository).delete(invoice);
    }

    @Test
    void deleteInvoice_shouldContinueWhenFileDeleteFails() throws IOException {
        Path tempDir = Files.createTempDirectory("test");
        Path tempFile = tempDir.resolve("readonly.pdf");
        Files.write(tempFile, samplePdfBytes);
        tempFile.toFile().setReadOnly();

        invoice.setStatus(InvoiceStatus.CANCELLED);
        invoice.setFilePath(tempFile.toString());
        when(invoiceRepository.findById(1L)).thenReturn(Optional.of(invoice));

        invoiceService.deleteInvoice(1L, user);

        verify(invoiceRepository).findById(1L);
        verify(invoiceRepository).delete(invoice);
        tempFile.toFile().setWritable(true);
        Files.deleteIfExists(tempFile);
        Files.deleteIfExists(tempDir);
    }
}