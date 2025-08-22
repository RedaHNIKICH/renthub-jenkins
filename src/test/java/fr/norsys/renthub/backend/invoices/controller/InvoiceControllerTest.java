package fr.norsys.renthub.backend.invoices.controller;

import fr.norsys.renthub.backend.invoices.dto.InvoiceDto;
import fr.norsys.renthub.backend.invoices.service.InvoiceService;
import fr.norsys.renthub.backend.invoices.exceptions.InvoiceNotFoundException;
import fr.norsys.renthub.backend.invoices.exceptions.InvoiceGenerationException;
import fr.norsys.renthub.backend.invoices.enums.InvoiceStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.isNull;
import static org.mockito.Mockito.anyString;
import static org.mockito.Mockito.anyLong;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.doThrow;

@ExtendWith(MockitoExtension.class)
class InvoiceControllerTest {

    @Mock
    private InvoiceService invoiceService;

    @InjectMocks
    private InvoiceController invoiceController;

    private InvoiceDto invoiceDto;
    private byte[] samplePdfBytes;

    @BeforeEach
    void setUp() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));

        invoiceDto = InvoiceDto.builder()
                .id(1L)
                .invoiceReference("INV-20250101-0001")
                .version(1)
                .fileName("invoice-INV-20250101-0001.pdf")
                .filePath("/uploads/invoices/invoice-INV-20250101-0001.pdf")
                .status(InvoiceStatus.GENERATED)
                .rentalId(1L)
                .totalAmount(new BigDecimal("400.00"))
                .taxAmount(new BigDecimal("80.00"))
                .subtotalAmount(new BigDecimal("320.00"))
                .issueDate(LocalDateTime.now())
                .dueDate(LocalDateTime.now().plusDays(30))
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .clientName("John Doe")
                .vehicleBrand("Toyota")
                .vehicleModel("Camry")
                .build();

        samplePdfBytes = "Sample PDF content".getBytes();
    }

    @Test
    void generateInvoiceForRental_shouldReturnCreatedInvoice_whenValidRentalId() {
        when(invoiceService.generateInvoiceForRental(eq(1L), isNull())).thenReturn(invoiceDto);

        ResponseEntity<InvoiceDto> response = invoiceController.generateInvoiceForRental(1L);

        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals("INV-20250101-0001", response.getBody().getInvoiceReference());
        assertEquals(InvoiceStatus.GENERATED, response.getBody().getStatus());
        verify(invoiceService).generateInvoiceForRental(1L, null);
    }

    @Test
    void generateInvoiceForRental_shouldReturnBadRequest_whenInvoiceGenerationException() {
        when(invoiceService.generateInvoiceForRental(eq(1L), isNull()))
                .thenThrow(new InvoiceGenerationException("An active invoice already exists for this rental"));

        ResponseEntity<InvoiceDto> response = invoiceController.generateInvoiceForRental(1L);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertNull(response.getBody());
        verify(invoiceService).generateInvoiceForRental(1L, null);
    }

    @Test
    void generateInvoiceForRental_shouldReturnInternalServerError_whenUnexpectedException() {
        when(invoiceService.generateInvoiceForRental(eq(1L), isNull()))
                .thenThrow(new RuntimeException("Database connection failed"));

        ResponseEntity<InvoiceDto> response = invoiceController.generateInvoiceForRental(1L);

        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, response.getStatusCode());
        assertNull(response.getBody());
        verify(invoiceService).generateInvoiceForRental(1L, null);
    }

    @Test
    void downloadInvoicePdf_shouldReturnNotFound_whenInvoiceNotExists() throws IOException {
        when(invoiceService.getInvoiceById(999L))
                .thenThrow(new InvoiceNotFoundException("Invoice not found with ID: 999"));

        ResponseEntity<byte[]> response = invoiceController.downloadInvoicePdf(999L);

        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
        assertNull(response.getBody());
        verify(invoiceService).getInvoiceById(999L);
        verify(invoiceService, never()).getInvoicePdfContent(anyLong());
    }

    @Test
    void downloadInvoicePdf_shouldReturnInternalServerError_whenIOException() throws IOException {
        when(invoiceService.getInvoiceById(1L)).thenReturn(invoiceDto);
        when(invoiceService.getInvoicePdfContent(1L))
                .thenThrow(new IOException("File not found on disk"));

        ResponseEntity<byte[]> response = invoiceController.downloadInvoicePdf(1L);

        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, response.getStatusCode());
        assertNull(response.getBody());
        verify(invoiceService).getInvoiceById(1L);
        verify(invoiceService).getInvoicePdfContent(1L);
    }

    @Test
    void downloadInvoicePdf_shouldReturnInternalServerError_whenUnexpectedException() throws IOException {
        when(invoiceService.getInvoiceById(1L)).thenReturn(invoiceDto);
        when(invoiceService.getInvoicePdfContent(1L))
                .thenThrow(new RuntimeException("Unexpected error"));

        ResponseEntity<byte[]> response = invoiceController.downloadInvoicePdf(1L);

        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, response.getStatusCode());
        assertNull(response.getBody());
        verify(invoiceService).getInvoiceById(1L);
        verify(invoiceService).getInvoicePdfContent(1L);
    }

    @Test
    void previewInvoicePdf_shouldReturnPdfBytes_whenInvoiceExists() throws IOException {
        when(invoiceService.getInvoiceById(1L)).thenReturn(invoiceDto);
        when(invoiceService.getInvoicePdfContent(1L)).thenReturn(samplePdfBytes);

        ResponseEntity<byte[]> response = invoiceController.previewInvoicePdf(1L);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertArrayEquals(samplePdfBytes, response.getBody());
        assertEquals(MediaType.APPLICATION_PDF, response.getHeaders().getContentType());
        assertEquals("inline", response.getHeaders().getContentDisposition().getType());
        assertEquals("invoice-INV-20250101-0001.pdf", response.getHeaders().getContentDisposition().getFilename());
        assertEquals(samplePdfBytes.length, response.getHeaders().getContentLength());
        verify(invoiceService).getInvoiceById(1L);
        verify(invoiceService).getInvoicePdfContent(1L);
    }

    @Test
    void previewInvoicePdf_shouldReturnNotFound_whenInvoiceNotExists() throws IOException {
        when(invoiceService.getInvoiceById(999L))
                .thenThrow(new InvoiceNotFoundException("Invoice not found with ID: 999"));

        ResponseEntity<byte[]> response = invoiceController.previewInvoicePdf(999L);

        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
        assertNull(response.getBody());
        verify(invoiceService).getInvoiceById(999L);
        verify(invoiceService, never()).getInvoicePdfContent(anyLong());
    }

    @Test
    void previewInvoicePdf_shouldReturnInternalServerError_whenIOException() throws IOException {
        when(invoiceService.getInvoiceById(1L)).thenReturn(invoiceDto);
        when(invoiceService.getInvoicePdfContent(1L))
                .thenThrow(new IOException("PDF file corrupted"));

        ResponseEntity<byte[]> response = invoiceController.previewInvoicePdf(1L);

        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, response.getStatusCode());
        assertNull(response.getBody());
        verify(invoiceService).getInvoiceById(1L);
        verify(invoiceService).getInvoicePdfContent(1L);
    }

    @Test
    void previewInvoicePdf_shouldReturnInternalServerError_whenUnexpectedException() throws IOException {
        when(invoiceService.getInvoiceById(1L)).thenReturn(invoiceDto);
        when(invoiceService.getInvoicePdfContent(1L))
                .thenThrow(new RuntimeException("Unexpected error"));

        ResponseEntity<byte[]> response = invoiceController.previewInvoicePdf(1L);

        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, response.getStatusCode());
        assertNull(response.getBody());
        verify(invoiceService).getInvoiceById(1L);
        verify(invoiceService).getInvoicePdfContent(1L);
    }

    @Test
    void cancelInvoice_shouldReturnCancelledInvoice_whenValidRequest() {
        InvoiceDto cancelledInvoice = InvoiceDto.builder()
                .id(1L)
                .invoiceReference("INV-20250101-0001")
                .status(InvoiceStatus.CANCELLED)
                .cancellationReason("Customer request")
                .cancelledAt(LocalDateTime.now())
                .build();

        when(invoiceService.cancelInvoice(eq(1L), eq("Customer request"), isNull()))
                .thenReturn(cancelledInvoice);

        ResponseEntity<InvoiceDto> response = invoiceController.cancelInvoice(1L, "Customer request");

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(InvoiceStatus.CANCELLED, response.getBody().getStatus());
        assertEquals("Customer request", response.getBody().getCancellationReason());
        assertNotNull(response.getBody().getCancelledAt());
        verify(invoiceService).cancelInvoice(1L, "Customer request", null);
    }

    @Test
    void cancelInvoice_shouldReturnBadRequest_whenCancellationReasonIsNull() {
        ResponseEntity<InvoiceDto> response = invoiceController.cancelInvoice(1L, null);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertNull(response.getBody());
        verify(invoiceService, never()).cancelInvoice(anyLong(), anyString(), any());
    }

    @Test
    void cancelInvoice_shouldReturnBadRequest_whenCancellationReasonIsEmpty() {
        ResponseEntity<InvoiceDto> response = invoiceController.cancelInvoice(1L, "");

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertNull(response.getBody());
        verify(invoiceService, never()).cancelInvoice(anyLong(), anyString(), any());
    }

    @Test
    void cancelInvoice_shouldReturnBadRequest_whenCancellationReasonIsWhitespace() {
        ResponseEntity<InvoiceDto> response = invoiceController.cancelInvoice(1L, "   ");

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertNull(response.getBody());
        verify(invoiceService, never()).cancelInvoice(anyLong(), anyString(), any());
    }

    @Test
    void cancelInvoice_shouldReturnNotFound_whenInvoiceNotExists() {
        when(invoiceService.cancelInvoice(eq(999L), eq("Customer request"), isNull()))
                .thenThrow(new InvoiceNotFoundException("Invoice not found with ID: 999"));

        ResponseEntity<InvoiceDto> response = invoiceController.cancelInvoice(999L, "Customer request");

        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
        assertNull(response.getBody());
        verify(invoiceService).cancelInvoice(999L, "Customer request", null);
    }

    @Test
    void cancelInvoice_shouldReturnBadRequest_whenInvoiceGenerationException() {
        when(invoiceService.cancelInvoice(eq(1L), eq("Customer request"), isNull()))
                .thenThrow(new InvoiceGenerationException("Cannot cancel a paid invoice"));

        ResponseEntity<InvoiceDto> response = invoiceController.cancelInvoice(1L, "Customer request");

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertNull(response.getBody());
        verify(invoiceService).cancelInvoice(1L, "Customer request", null);
    }

    @Test
    void cancelInvoice_shouldReturnInternalServerError_whenUnexpectedException() {
        when(invoiceService.cancelInvoice(eq(1L), eq("Customer request"), isNull()))
                .thenThrow(new RuntimeException("Database connection failed"));

        ResponseEntity<InvoiceDto> response = invoiceController.cancelInvoice(1L, "Customer request");

        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, response.getStatusCode());
        assertNull(response.getBody());
        verify(invoiceService).cancelInvoice(1L, "Customer request", null);
    }

    @Test
    void getInvoiceFileInfo_shouldReturnFileInfo_whenInvoiceExists() {
        when(invoiceService.getInvoiceById(1L)).thenReturn(invoiceDto);

        ResponseEntity<Map<String, Object>> response = invoiceController.getInvoiceFileInfo(1L);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());

        Map<String, Object> fileInfo = response.getBody();
        assertEquals("invoice-INV-20250101-0001.pdf", fileInfo.get("fileName"));
        assertEquals("/uploads/invoices/invoice-INV-20250101-0001.pdf", fileInfo.get("filePath"));
        assertEquals("INV-20250101-0001", fileInfo.get("invoiceReference"));
        assertEquals(1, fileInfo.get("version"));
        assertEquals(InvoiceStatus.GENERATED, fileInfo.get("status"));
        assertNotNull(fileInfo.get("createdAt"));

        verify(invoiceService).getInvoiceById(1L);
    }

    @Test
    void getInvoiceFileInfo_shouldReturnNotFound_whenInvoiceNotExists() {
        when(invoiceService.getInvoiceById(999L))
                .thenThrow(new InvoiceNotFoundException("Invoice not found with ID: 999"));

        ResponseEntity<Map<String, Object>> response = invoiceController.getInvoiceFileInfo(999L);

        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
        assertNull(response.getBody());
        verify(invoiceService).getInvoiceById(999L);
    }

    @Test
    void getInvoiceFileInfo_shouldIncludeAllExpectedFields() {
        when(invoiceService.getInvoiceById(1L)).thenReturn(invoiceDto);

        ResponseEntity<Map<String, Object>> response = invoiceController.getInvoiceFileInfo(1L);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        Map<String, Object> fileInfo = response.getBody();

        assertTrue(fileInfo.containsKey("fileName"));
        assertTrue(fileInfo.containsKey("filePath"));
        assertTrue(fileInfo.containsKey("invoiceReference"));
        assertTrue(fileInfo.containsKey("version"));
        assertTrue(fileInfo.containsKey("status"));
        assertTrue(fileInfo.containsKey("createdAt"));

        verify(invoiceService).getInvoiceById(1L);
    }

    @Test
    void getInvoiceFileInfo_shouldHandleNullFileInfo() {
        InvoiceDto invoiceWithNulls = InvoiceDto.builder()
                .id(1L)
                .invoiceReference("INV-20250101-0001")
                .version(1)
                .status(InvoiceStatus.GENERATED)
                .fileName(null)
                .filePath(null)
                .createdAt(LocalDateTime.now())
                .build();

        when(invoiceService.getInvoiceById(1L)).thenReturn(invoiceWithNulls);

        ResponseEntity<Map<String, Object>> response = invoiceController.getInvoiceFileInfo(1L);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        Map<String, Object> fileInfo = response.getBody();

        assertNull(fileInfo.get("fileName"));
        assertNull(fileInfo.get("filePath"));
        assertEquals("INV-20250101-0001", fileInfo.get("invoiceReference"));

        verify(invoiceService).getInvoiceById(1L);
    }

    @Test
    void getAllInvoices_shouldReturnListOfInvoices_whenInvoicesExist() {
        InvoiceDto invoice2 = InvoiceDto.builder()
                .id(2L)
                .invoiceReference("INV-20250101-0002")
                .status(InvoiceStatus.SENT)
                .totalAmount(new BigDecimal("300.00"))
                .build();

        List<InvoiceDto> invoices = Arrays.asList(invoiceDto, invoice2);
        when(invoiceService.getAllInvoices()).thenReturn(invoices);

        ResponseEntity<List<InvoiceDto>> response = invoiceController.getAllInvoices();

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(2, response.getBody().size());
        assertEquals("INV-20250101-0001", response.getBody().get(0).getInvoiceReference());
        assertEquals("INV-20250101-0002", response.getBody().get(1).getInvoiceReference());
        verify(invoiceService).getAllInvoices();
    }

    @Test
    void getAllInvoices_shouldReturnEmptyList_whenNoInvoicesExist() {
        when(invoiceService.getAllInvoices()).thenReturn(Collections.emptyList());

        ResponseEntity<List<InvoiceDto>> response = invoiceController.getAllInvoices();

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertTrue(response.getBody().isEmpty());
        verify(invoiceService).getAllInvoices();
    }

    @Test
    void getAllInvoices_shouldReturnInternalServerError_whenServiceThrowsException() {
        when(invoiceService.getAllInvoices()).thenThrow(new RuntimeException("Database connection failed"));

        ResponseEntity<List<InvoiceDto>> response = invoiceController.getAllInvoices();

        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, response.getStatusCode());
        assertNull(response.getBody());
        verify(invoiceService).getAllInvoices();
    }

    @Test
    void getInvoiceById_shouldReturnInvoice_whenInvoiceExists() {
        when(invoiceService.getInvoiceById(1L)).thenReturn(invoiceDto);

        ResponseEntity<InvoiceDto> response = invoiceController.getInvoiceById(1L);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals("INV-20250101-0001", response.getBody().getInvoiceReference());
        assertEquals(InvoiceStatus.GENERATED, response.getBody().getStatus());
        verify(invoiceService).getInvoiceById(1L);
    }

    @Test
    void getInvoiceById_shouldReturnNotFound_whenInvoiceNotExists() {
        when(invoiceService.getInvoiceById(999L))
                .thenThrow(new InvoiceNotFoundException("Invoice not found with ID: 999"));

        ResponseEntity<InvoiceDto> response = invoiceController.getInvoiceById(999L);

        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
        assertNull(response.getBody());
        verify(invoiceService).getInvoiceById(999L);
    }

    @Test
    void getInvoiceById_shouldReturnInternalServerError_whenServiceThrowsException() {
        when(invoiceService.getInvoiceById(1L))
                .thenThrow(new RuntimeException("Database connection failed"));

        ResponseEntity<InvoiceDto> response = invoiceController.getInvoiceById(1L);

        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, response.getStatusCode());
        assertNull(response.getBody());
        verify(invoiceService).getInvoiceById(1L);
    }

    @Test
    void getInvoicesByRentalId_shouldReturnListOfInvoices_whenInvoicesExist() {
        InvoiceDto invoice2 = InvoiceDto.builder()
                .id(2L)
                .invoiceReference("INV-20250101-0002")
                .version(2)
                .status(InvoiceStatus.CANCELLED)
                .rentalId(1L)
                .build();

        List<InvoiceDto> invoices = Arrays.asList(invoiceDto, invoice2);
        when(invoiceService.getInvoicesByRentalId(1L)).thenReturn(invoices);

        ResponseEntity<List<InvoiceDto>> response = invoiceController.getInvoicesByRentalId(1L);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(2, response.getBody().size());
        assertEquals(1L, response.getBody().get(0).getRentalId());
        assertEquals(1L, response.getBody().get(1).getRentalId());
        assertEquals(1, response.getBody().get(0).getVersion());
        assertEquals(2, response.getBody().get(1).getVersion());
        verify(invoiceService).getInvoicesByRentalId(1L);
    }

    @Test
    void getInvoicesByRentalId_shouldReturnEmptyList_whenNoInvoicesForRental() {
        when(invoiceService.getInvoicesByRentalId(1L)).thenReturn(Collections.emptyList());

        ResponseEntity<List<InvoiceDto>> response = invoiceController.getInvoicesByRentalId(1L);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertTrue(response.getBody().isEmpty());
        verify(invoiceService).getInvoicesByRentalId(1L);
    }

    @Test
    void getInvoicesByRentalId_shouldReturnInternalServerError_whenServiceThrowsException() {
        when(invoiceService.getInvoicesByRentalId(1L))
                .thenThrow(new RuntimeException("Database connection failed"));

        ResponseEntity<List<InvoiceDto>> response = invoiceController.getInvoicesByRentalId(1L);

        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, response.getStatusCode());
        assertNull(response.getBody());
        verify(invoiceService).getInvoicesByRentalId(1L);
    }

    @Test
    void exportInvoicesToExcel_shouldReturnInternalServerError_whenServiceThrowsIOException() throws IOException {
        when(invoiceService.exportInvoicesToExcel())
                .thenThrow(new IOException("Error writing Excel file"));

        ResponseEntity<byte[]> response = invoiceController.exportInvoicesToExcel();

        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, response.getStatusCode());
        assertNull(response.getBody());
        verify(invoiceService).exportInvoicesToExcel();
    }

    @Test
    void exportInvoicesToExcel_shouldReturnInternalServerError_whenServiceThrowsException() throws IOException {
        when(invoiceService.exportInvoicesToExcel())
                .thenThrow(new RuntimeException("Database connection failed"));

        ResponseEntity<byte[]> response = invoiceController.exportInvoicesToExcel();

        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, response.getStatusCode());
        assertNull(response.getBody());
        verify(invoiceService).exportInvoicesToExcel();
    }

    @Test
    void exportInvoicesToExcel_shouldReturnValidHeaders_whenSuccessful() throws IOException {
        byte[] excelBytes = "Sample Excel content".getBytes();
        when(invoiceService.exportInvoicesToExcel()).thenReturn(excelBytes);

        ResponseEntity<byte[]> response = invoiceController.exportInvoicesToExcel();

        assertEquals(HttpStatus.OK, response.getStatusCode());

        HttpHeaders headers = response.getHeaders();
        assertNotNull(headers);
        assertEquals(MediaType.APPLICATION_OCTET_STREAM, headers.getContentType());
        assertEquals(excelBytes.length, headers.getContentLength());

        String contentDisposition = headers.getFirst("Content-Disposition");
        assertNotNull(contentDisposition);
        assertTrue(contentDisposition.contains("attachment"));
        assertTrue(contentDisposition.contains("factures.xlsx"));

        verify(invoiceService).exportInvoicesToExcel();
    }

    @Test
    void getAllActiveInvoices_shouldReturnListOfActiveInvoices_whenInvoicesExist() {
        InvoiceDto invoice2 = InvoiceDto.builder()
                .id(2L)
                .invoiceReference("INV-20250101-0002")
                .status(InvoiceStatus.SENT)
                .totalAmount(new BigDecimal("300.00"))
                .build();

        List<InvoiceDto> activeInvoices = Arrays.asList(invoiceDto, invoice2);
        when(invoiceService.getAllActiveInvoices()).thenReturn(activeInvoices);

        ResponseEntity<List<InvoiceDto>> response = invoiceController.getAllActiveInvoices();

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(2, response.getBody().size());
        assertEquals("INV-20250101-0001", response.getBody().get(0).getInvoiceReference());
        assertEquals("INV-20250101-0002", response.getBody().get(1).getInvoiceReference());
        verify(invoiceService).getAllActiveInvoices();
    }

    @Test
    void getAllActiveInvoices_shouldReturnEmptyList_whenNoActiveInvoicesExist() {
        when(invoiceService.getAllActiveInvoices()).thenReturn(Collections.emptyList());

        ResponseEntity<List<InvoiceDto>> response = invoiceController.getAllActiveInvoices();

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertTrue(response.getBody().isEmpty());
        verify(invoiceService).getAllActiveInvoices();
    }

    @Test
    void getAllActiveInvoices_shouldReturnInternalServerError_whenServiceThrowsException() {
        when(invoiceService.getAllActiveInvoices()).thenThrow(new RuntimeException("Database connection failed"));

        ResponseEntity<List<InvoiceDto>> response = invoiceController.getAllActiveInvoices();

        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, response.getStatusCode());
        assertNull(response.getBody());
        verify(invoiceService).getAllActiveInvoices();
    }

    @Test
    void getAllArchivedInvoices_shouldReturnListOfArchivedInvoices_whenInvoicesExist() {
        InvoiceDto archivedInvoice1 = InvoiceDto.builder()
                .id(2L)
                .invoiceReference("INV-20250101-0002")
                .status(InvoiceStatus.ARCHIVED)
                .totalAmount(new BigDecimal("300.00"))
                .build();

        InvoiceDto archivedInvoice2 = InvoiceDto.builder()
                .id(3L)
                .invoiceReference("INV-20250101-0003")
                .status(InvoiceStatus.ARCHIVED)
                .totalAmount(new BigDecimal("500.00"))
                .build();

        List<InvoiceDto> archivedInvoices = Arrays.asList(archivedInvoice1, archivedInvoice2);
        when(invoiceService.getAllArchivedInvoices()).thenReturn(archivedInvoices);

        ResponseEntity<List<InvoiceDto>> response = invoiceController.getAllArchivedInvoices();

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(2, response.getBody().size());
        assertEquals(InvoiceStatus.ARCHIVED, response.getBody().get(0).getStatus());
        assertEquals(InvoiceStatus.ARCHIVED, response.getBody().get(1).getStatus());
        verify(invoiceService).getAllArchivedInvoices();
    }

    @Test
    void getAllArchivedInvoices_shouldReturnEmptyList_whenNoArchivedInvoicesExist() {
        when(invoiceService.getAllArchivedInvoices()).thenReturn(Collections.emptyList());

        ResponseEntity<List<InvoiceDto>> response = invoiceController.getAllArchivedInvoices();

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertTrue(response.getBody().isEmpty());
        verify(invoiceService).getAllArchivedInvoices();
    }

    @Test
    void getAllArchivedInvoices_shouldReturnInternalServerError_whenServiceThrowsException() {
        when(invoiceService.getAllArchivedInvoices()).thenThrow(new RuntimeException("Database connection failed"));

        ResponseEntity<List<InvoiceDto>> response = invoiceController.getAllArchivedInvoices();

        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, response.getStatusCode());
        assertNull(response.getBody());
        verify(invoiceService).getAllArchivedInvoices();
    }

    @Test
    void archiveInvoice_shouldReturnArchivedInvoice_whenValidRequest() {
        InvoiceDto archivedInvoice = InvoiceDto.builder()
                .id(1L)
                .invoiceReference("INV-20250101-0001")
                .status(InvoiceStatus.ARCHIVED)
                .updatedAt(LocalDateTime.now())
                .build();

        when(invoiceService.archiveInvoice(eq(1L), isNull())).thenReturn(archivedInvoice);

        ResponseEntity<InvoiceDto> response = invoiceController.archiveInvoice(1L);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(InvoiceStatus.ARCHIVED, response.getBody().getStatus());
        assertNotNull(response.getBody().getUpdatedAt());
        verify(invoiceService).archiveInvoice(1L, null);
    }

    @Test
    void archiveInvoice_shouldReturnNotFound_whenInvoiceNotExists() {
        when(invoiceService.archiveInvoice(eq(999L), isNull()))
                .thenThrow(new InvoiceNotFoundException("Invoice not found with ID: 999"));

        ResponseEntity<InvoiceDto> response = invoiceController.archiveInvoice(999L);

        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
        assertNull(response.getBody());
        verify(invoiceService).archiveInvoice(999L, null);
    }

    @Test
    void archiveInvoice_shouldReturnBadRequest_whenInvoiceGenerationException() {
        when(invoiceService.archiveInvoice(eq(1L), isNull()))
                .thenThrow(new InvoiceGenerationException("Cannot archive invoice with status: GENERATED"));

        ResponseEntity<InvoiceDto> response = invoiceController.archiveInvoice(1L);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertNull(response.getBody());
        verify(invoiceService).archiveInvoice(1L, null);
    }

    @Test
    void archiveInvoice_shouldReturnInternalServerError_whenUnexpectedException() {
        when(invoiceService.archiveInvoice(eq(1L), isNull()))
                .thenThrow(new RuntimeException("Database connection failed"));

        ResponseEntity<InvoiceDto> response = invoiceController.archiveInvoice(1L);

        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, response.getStatusCode());
        assertNull(response.getBody());
        verify(invoiceService).archiveInvoice(1L, null);
    }

    @Test
    void restoreInvoice_shouldReturnRestoredInvoice_whenValidRequest() {
        InvoiceDto restoredInvoice = InvoiceDto.builder()
                .id(1L)
                .invoiceReference("INV-20250101-0001")
                .status(InvoiceStatus.CANCELLED)
                .updatedAt(LocalDateTime.now())
                .build();

        when(invoiceService.restoreInvoice(eq(1L), isNull())).thenReturn(restoredInvoice);

        ResponseEntity<InvoiceDto> response = invoiceController.restoreInvoice(1L);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(InvoiceStatus.CANCELLED, response.getBody().getStatus());
        assertNotNull(response.getBody().getUpdatedAt());
        verify(invoiceService).restoreInvoice(1L, null);
    }

    @Test
    void restoreInvoice_shouldReturnNotFound_whenInvoiceNotExists() {
        when(invoiceService.restoreInvoice(eq(999L), isNull()))
                .thenThrow(new InvoiceNotFoundException("Invoice not found with ID: 999"));

        ResponseEntity<InvoiceDto> response = invoiceController.restoreInvoice(999L);

        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
        assertNull(response.getBody());
        verify(invoiceService).restoreInvoice(999L, null);
    }

    @Test
    void restoreInvoice_shouldReturnBadRequest_whenInvoiceGenerationException() {
        when(invoiceService.restoreInvoice(eq(1L), isNull()))
                .thenThrow(new InvoiceGenerationException("Cannot restore invoice with status: GENERATED"));

        ResponseEntity<InvoiceDto> response = invoiceController.restoreInvoice(1L);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertNull(response.getBody());
        verify(invoiceService).restoreInvoice(1L, null);
    }

    @Test
    void restoreInvoice_shouldReturnInternalServerError_whenUnexpectedException() {
        when(invoiceService.restoreInvoice(eq(1L), isNull()))
                .thenThrow(new RuntimeException("Database connection failed"));

        ResponseEntity<InvoiceDto> response = invoiceController.restoreInvoice(1L);

        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, response.getStatusCode());
        assertNull(response.getBody());
        verify(invoiceService).restoreInvoice(1L, null);
    }

    @Test
    void deleteInvoice_shouldReturnSuccessMessage_whenValidRequest() {
        ResponseEntity<Map<String, String>> response = invoiceController.deleteInvoice(1L);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals("Invoice deleted successfully", response.getBody().get("message"));
        assertEquals("1", response.getBody().get("invoiceId"));
        verify(invoiceService).deleteInvoice(1L, null);
    }

    @Test
    void deleteInvoice_shouldReturnNotFound_whenInvoiceNotExists() {
        doThrow(new InvoiceNotFoundException("Invoice not found with ID: 999"))
                .when(invoiceService).deleteInvoice(eq(999L), isNull());

        ResponseEntity<Map<String, String>> response = invoiceController.deleteInvoice(999L);

        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
        assertNull(response.getBody());
        verify(invoiceService).deleteInvoice(999L, null);
    }

    @Test
    void deleteInvoice_shouldReturnBadRequest_whenInvoiceGenerationException() {
        String errorMessage = "Cannot delete invoice with status: GENERATED";
        doThrow(new InvoiceGenerationException(errorMessage))
                .when(invoiceService).deleteInvoice(eq(1L), isNull());

        ResponseEntity<Map<String, String>> response = invoiceController.deleteInvoice(1L);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(errorMessage, response.getBody().get("error"));
        verify(invoiceService).deleteInvoice(1L, null);
    }

    @Test
    void deleteInvoice_shouldReturnInternalServerError_whenUnexpectedException() {
        doThrow(new RuntimeException("Database connection failed"))
                .when(invoiceService).deleteInvoice(eq(1L), isNull());

        ResponseEntity<Map<String, String>> response = invoiceController.deleteInvoice(1L);

        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, response.getStatusCode());
        assertNull(response.getBody());
        verify(invoiceService).deleteInvoice(1L, null);
    }

    @Test
    void exportInvoicesToExcel_shouldReturnExcelBytes_whenSuccessful() throws IOException {
        byte[] excelBytes = "Sample Excel content".getBytes();
        when(invoiceService.exportInvoicesToExcel()).thenReturn(excelBytes);

        ResponseEntity<byte[]> response = invoiceController.exportInvoicesToExcel();

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertArrayEquals(excelBytes, response.getBody());
        assertEquals(MediaType.APPLICATION_OCTET_STREAM, response.getHeaders().getContentType());
        assertEquals(excelBytes.length, response.getHeaders().getContentLength());
        verify(invoiceService).exportInvoicesToExcel();
    }
}