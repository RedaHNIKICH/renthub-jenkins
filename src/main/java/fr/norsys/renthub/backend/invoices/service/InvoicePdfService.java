package fr.norsys.renthub.backend.invoices.service;

import fr.norsys.renthub.backend.invoices.model.Invoice;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import lombok.extern.slf4j.Slf4j;
import com.itextpdf.html2pdf.HtmlConverter;
import java.io.ByteArrayOutputStream;
import java.io.IOException;

@Service
@Slf4j
public class InvoicePdfService {

    @Autowired
    private InvoiceTemplateService invoiceTemplateService;

    public byte[] generateInvoicePdf(Invoice invoice) {
        log.info("Generating PDF for invoice: {}", invoice.getInvoiceReference());

        try {
            String htmlContent = invoiceTemplateService.generateInvoiceHtml(invoice);
            return convertHtmlToPdf(htmlContent);
        } catch (Exception e) {
            throw new RuntimeException("Failed to generate PDF: " + e.getMessage(), e);
        }
    }

    private byte[] convertHtmlToPdf(String htmlContent) throws IOException {
        ByteArrayOutputStream outputStream = new ByteArrayOutputStream();

        try {
            HtmlConverter.convertToPdf(htmlContent, outputStream);
            return outputStream.toByteArray();
        } finally {
            outputStream.close();
        }
    }
}