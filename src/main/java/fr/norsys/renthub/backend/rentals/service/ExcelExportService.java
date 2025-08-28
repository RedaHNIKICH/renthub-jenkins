package fr.norsys.renthub.backend.rentals.service;

import fr.norsys.renthub.backend.rentals.dto.RentalDto;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
public class ExcelExportService {

    public byte[] exportRentalsToExcel(List<RentalDto> rentals) {
        try (Workbook workbook = new XSSFWorkbook()) {
            Sheet sheet = workbook.createSheet("Rentals");

            createHeaderRow(sheet);
            createDataRows(sheet, rentals);
            autoSizeColumns(sheet);

            ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
            workbook.write(outputStream);
            return outputStream.toByteArray();
        } catch (IOException e) {
            throw new RuntimeException("Error creating Excel file", e);
        }
    }

    private void createHeaderRow(Sheet sheet) {
        Row headerRow = sheet.createRow(0);
        CellStyle headerStyle = createHeaderStyle(sheet.getWorkbook());

        String[] headers = {
                "Vehicle", "Client", "Responsible", "Start Date", "End Date",
                "Total Price", "Status", "Payment Status", "Created At"
        };

        for (int i = 0; i < headers.length; i++) {
            Cell cell = headerRow.createCell(i);
            cell.setCellValue(headers[i]);
            cell.setCellStyle(headerStyle);
        }
    }

    private void createDataRows(Sheet sheet, List<RentalDto> rentals) {
        DateTimeFormatter dateFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy");
        DateTimeFormatter dateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

        int rowNum = 1;
        for (RentalDto rental : rentals) {
            Row row = sheet.createRow(rowNum++);

            row.createCell(0).setCellValue(rental.getVehicleBrand() + " " + rental.getVehicleModel());
            row.createCell(1).setCellValue(rental.getClientName());
            row.createCell(2).setCellValue(rental.getResponsibleName() != null ? rental.getResponsibleName() : "-");
            row.createCell(3).setCellValue(rental.getStartDate() != null ? rental.getStartDate().format(dateFormatter) : "");
            row.createCell(4).setCellValue(rental.getEndDate() != null ? rental.getEndDate().format(dateFormatter) : "");
            row.createCell(5).setCellValue(rental.getTotalAmount() != null ? rental.getTotalAmount().toString() + " MAD" : "");
            row.createCell(6).setCellValue(rental.getRentalStatus());
            row.createCell(7).setCellValue(rental.getPaymentStatus());
            row.createCell(8).setCellValue(rental.getCreatedAt() != null ? rental.getCreatedAt().format(dateTimeFormatter) : "");
        }
    }

    private CellStyle createHeaderStyle(Workbook workbook) {
        CellStyle style = workbook.createCellStyle();
        Font font = workbook.createFont();
        font.setBold(true);
        style.setFont(font);
        style.setFillForegroundColor(IndexedColors.GREY_25_PERCENT.getIndex());
        style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        return style;
    }

    private void autoSizeColumns(Sheet sheet) {
        for (int i = 0; i < 9; i++) {
            sheet.autoSizeColumn(i);
        }
    }
}