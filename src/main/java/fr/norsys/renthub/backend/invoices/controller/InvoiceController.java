package fr.norsys.renthub.backend.invoices.controller;

import fr.norsys.renthub.backend.invoices.dto.InvoiceDto;
import fr.norsys.renthub.backend.invoices.service.InvoiceService;
import fr.norsys.renthub.backend.invoices.exceptions.InvoiceNotFoundException;
import fr.norsys.renthub.backend.invoices.exceptions.InvoiceGenerationException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.RequestParam;
import lombok.extern.slf4j.Slf4j;
import java.util.Map;
import java.util.HashMap;
import java.util.List;
import java.io.IOException;

@RestController
@RequestMapping("/v1/api/invoice")
@CrossOrigin(origins = "*")
@Slf4j
public class InvoiceController {

    @Autowired
    private InvoiceService invoiceService;

    @GetMapping
    public ResponseEntity<List<InvoiceDto>> getAllInvoices() {
        try {
            List<InvoiceDto> invoices = invoiceService.getAllInvoices();
            return ResponseEntity.ok(invoices);
        } catch (Exception e) {
            log.error("Error fetching all invoices: {}", e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @GetMapping("/active")
    public ResponseEntity<List<InvoiceDto>> getAllActiveInvoices() {
        try {
            List<InvoiceDto> invoices = invoiceService.getAllActiveInvoices();
            return ResponseEntity.ok(invoices);
        } catch (Exception e) {
            log.error("Error fetching active invoices: {}", e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @GetMapping("/archived")
    public ResponseEntity<List<InvoiceDto>> getAllArchivedInvoices() {
        try {
            List<InvoiceDto> invoices = invoiceService.getAllArchivedInvoices();
            return ResponseEntity.ok(invoices);
        } catch (Exception e) {
            log.error("Error fetching archived invoices: {}", e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @GetMapping("/{id}")
    public ResponseEntity<InvoiceDto> getInvoiceById(@PathVariable Long id) {
        try {
            InvoiceDto invoice = invoiceService.getInvoiceById(id);
            return ResponseEntity.ok(invoice);
        } catch (InvoiceNotFoundException e) {
            return ResponseEntity.notFound().build();
        } catch (Exception e) {
            log.error("Error fetching invoice {}: {}", id, e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @GetMapping("/rental/{rentalId}")
    public ResponseEntity<List<InvoiceDto>> getInvoicesByRentalId(@PathVariable Long rentalId) {
        try {
            List<InvoiceDto> invoices = invoiceService.getInvoicesByRentalId(rentalId);
            return ResponseEntity.ok(invoices);
        } catch (Exception e) {
            log.error("Error fetching invoices for rental {}: {}", rentalId, e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @PostMapping("/rental/{rentalId}/generate")
    public ResponseEntity<InvoiceDto> generateInvoiceForRental(@PathVariable Long rentalId) {
        try {
            InvoiceDto invoice = invoiceService.generateInvoiceForRental(rentalId, null);
            return ResponseEntity.status(HttpStatus.CREATED).body(invoice);
        } catch (InvoiceGenerationException e) {
            return ResponseEntity.badRequest().build();
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @GetMapping("/{id}/pdf")
    public ResponseEntity<byte[]> downloadInvoicePdf(@PathVariable Long id) {
        try {
            InvoiceDto invoice = invoiceService.getInvoiceById(id);
            byte[] pdfBytes = invoiceService.getInvoicePdfContent(id);

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_PDF);
            headers.setContentDispositionFormData("attachment", invoice.getFileName());
            headers.setContentLength(pdfBytes.length);

            return new ResponseEntity<>(pdfBytes, headers, HttpStatus.OK);
        } catch (InvoiceNotFoundException e) {
            log.warn("Invoice not found for PDF download: {}", id);
            return ResponseEntity.notFound().build();
        } catch (IOException e) {
            log.error("Error reading PDF file for invoice {}: {}", id, e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        } catch (Exception e) {
            log.error("Unexpected error downloading PDF for invoice {}: {}", id, e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @GetMapping("/{id}/pdf/preview")
    public ResponseEntity<byte[]> previewInvoicePdf(@PathVariable Long id) {
        try {
            InvoiceDto invoice = invoiceService.getInvoiceById(id);
            byte[] pdfBytes = invoiceService.getInvoicePdfContent(id);

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_PDF);
            headers.setContentDisposition(org.springframework.http.ContentDisposition
                    .inline()
                    .filename(invoice.getFileName())
                    .build());
            headers.setContentLength(pdfBytes.length);

            return new ResponseEntity<>(pdfBytes, headers, HttpStatus.OK);
        } catch (InvoiceNotFoundException e) {
            log.warn("Invoice not found for PDF preview: {}", id);
            return ResponseEntity.notFound().build();
        } catch (IOException e) {
            log.error("Error reading PDF file for invoice {}: {}", id, e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        } catch (Exception e) {
            log.error("Unexpected error previewing PDF for invoice {}: {}", id, e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @PutMapping("/{id}/cancel")
    public ResponseEntity<InvoiceDto> cancelInvoice(
            @PathVariable Long id,
            @RequestParam String cancellationReason) {
        try {
            if (cancellationReason == null || cancellationReason.trim().isEmpty()) {
                return ResponseEntity.badRequest().build();
            }

            InvoiceDto invoice = invoiceService.cancelInvoice(id, cancellationReason, null);
            return ResponseEntity.ok(invoice);
        } catch (InvoiceNotFoundException e) {
            return ResponseEntity.notFound().build();
        } catch (InvoiceGenerationException e) {
            return ResponseEntity.badRequest().build();
        } catch (Exception e) {
            log.error("Unexpected error cancelling invoice {}: {}", id, e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @PutMapping("/{id}/archive")
    public ResponseEntity<InvoiceDto> archiveInvoice(@PathVariable Long id) {
        try {
            InvoiceDto invoice = invoiceService.archiveInvoice(id, null);
            return ResponseEntity.ok(invoice);
        } catch (InvoiceNotFoundException e) {
            return ResponseEntity.notFound().build();
        } catch (InvoiceGenerationException e) {
            return ResponseEntity.badRequest().build();
        } catch (Exception e) {
            log.error("Unexpected error archiving invoice {}: {}", id, e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @PutMapping("/{id}/restore")
    public ResponseEntity<InvoiceDto> restoreInvoice(@PathVariable Long id) {
        try {
            InvoiceDto invoice = invoiceService.restoreInvoice(id, null);
            return ResponseEntity.ok(invoice);
        } catch (InvoiceNotFoundException e) {
            return ResponseEntity.notFound().build();
        } catch (InvoiceGenerationException e) {
            return ResponseEntity.badRequest().build();
        } catch (Exception e) {
            log.error("Unexpected error restoring invoice {}: {}", id, e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, String>> deleteInvoice(@PathVariable Long id) {
        try {
            invoiceService.deleteInvoice(id, null);

            Map<String, String> response = new HashMap<>();
            response.put("message", "Invoice deleted successfully");
            response.put("invoiceId", id.toString());

            return ResponseEntity.ok(response);
        } catch (InvoiceNotFoundException e) {
            return ResponseEntity.notFound().build();
        } catch (InvoiceGenerationException e) {
            Map<String, String> errorResponse = new HashMap<>();
            errorResponse.put("error", e.getMessage());
            return ResponseEntity.badRequest().body(errorResponse);
        } catch (Exception e) {
            log.error("Unexpected error deleting invoice {}: {}", id, e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @GetMapping("/{id}/info")
    public ResponseEntity<Map<String, Object>> getInvoiceFileInfo(@PathVariable Long id) {
        try {
            InvoiceDto invoice = invoiceService.getInvoiceById(id);

            Map<String, Object> fileInfo = new HashMap<>();
            fileInfo.put("fileName", invoice.getFileName());
            fileInfo.put("filePath", invoice.getFilePath());
            fileInfo.put("invoiceReference", invoice.getInvoiceReference());
            fileInfo.put("version", invoice.getVersion());
            fileInfo.put("status", invoice.getStatus());
            fileInfo.put("createdAt", invoice.getCreatedAt());

            return ResponseEntity.ok(fileInfo);
        } catch (InvoiceNotFoundException e) {
            return ResponseEntity.notFound().build();
        }
    }

    @GetMapping("/export/excel")
    public ResponseEntity<byte[]> exportInvoicesToExcel() {
        try {
            byte[] excelBytes = invoiceService.exportInvoicesToExcel();

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_OCTET_STREAM);
            headers.setContentDispositionFormData("attachment", "factures.xlsx");
            headers.setContentLength(excelBytes.length);

            return new ResponseEntity<>(excelBytes, headers, HttpStatus.OK);
        } catch (Exception e) {
            log.error("Error exporting invoices to Excel: {}", e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }
}