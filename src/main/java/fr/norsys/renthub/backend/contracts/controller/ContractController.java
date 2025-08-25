package fr.norsys.renthub.backend.contracts.controller;

import fr.norsys.renthub.backend.contracts.dto.ContractListDto;
import fr.norsys.renthub.backend.contracts.dto.ContractDto;
import fr.norsys.renthub.backend.contracts.dto.ContractDetailDto;
import fr.norsys.renthub.backend.contracts.service.ContractService;
import lombok.RequiredArgsConstructor;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.BorderStyle;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;


import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.List;


@RestController
@RequestMapping("/v1/api/contract")
@RequiredArgsConstructor
public class ContractController {

    private final ContractService contractService;

    @GetMapping("/{id}")
    @PreAuthorize("hasRole('USER') or hasRole('ADMIN')")
    public ResponseEntity<ContractDto> getById(@PathVariable Long id) {
        return ResponseEntity.ok(contractService.getById(id));
    }

    @GetMapping("/{id}/detail")
    @PreAuthorize("hasRole('USER') or hasRole('ADMIN')")
    public ResponseEntity<ContractDetailDto> getContractDetailById(@PathVariable Long id) {
        return ResponseEntity.ok(contractService.getContractDetailById(id));
    }

    @PostMapping("/generate/{rentalId}")
    @PreAuthorize("hasRole('USER') or hasRole('ADMIN')")
    public ResponseEntity<ContractDto> generate(@PathVariable Long rentalId) {
        return ResponseEntity.status(HttpStatus.CREATED).body(contractService.generateForRental(rentalId));
    }

    @GetMapping("/current")
    @PreAuthorize("hasRole('USER') or hasRole('ADMIN')")
    public ResponseEntity<List<ContractListDto>> getCurrentContracts() {
        return ResponseEntity.ok(contractService.getCurrentContracts());
    }

    @GetMapping("/archived")
    @PreAuthorize("hasRole('USER') or hasRole('ADMIN')")
    public ResponseEntity<List<ContractListDto>> getArchivedContracts() {
        return ResponseEntity.ok(contractService.getArchivedContracts());
    }

    @GetMapping("/export")
    @PreAuthorize("hasRole('USER') or hasRole('ADMIN')")
    public ResponseEntity<byte[]> exportToExcel() throws IOException {
        List<ContractListDto> contracts = contractService.getCurrentContracts();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Workbook workbook = new XSSFWorkbook();
        Sheet sheet = workbook.createSheet("Contracts");

        CellStyle headerStyle = workbook.createCellStyle();
        Font headerFont = workbook.createFont();
        headerFont.setBold(true);
        headerStyle.setFont(headerFont);

        Row headerRow = sheet.createRow(0);
        String[] headers = {"Reference", "Created At", "Version", "Author"};
        for (int i = 0; i < headers.length; i++) {
            Cell cell = headerRow.createCell(i);
            cell.setCellValue(headers[i]);
            cell.setCellStyle(headerStyle);
        }

        int rowNum = 1;
        CellStyle dataStyle = workbook.createCellStyle();
        dataStyle.setBorderTop(BorderStyle.THIN);
        dataStyle.setBorderBottom(BorderStyle.THIN);
        dataStyle.setBorderLeft(BorderStyle.THIN);
        dataStyle.setBorderRight(BorderStyle.THIN);

        for (ContractListDto c : contracts) {
            Row row = sheet.createRow(rowNum++);
            row.createCell(0).setCellValue(c.getReference() != null ? c.getReference() : "");
            row.createCell(1).setCellValue(c.getCreatedAt() != null ? c.getCreatedAt().toString() : "");
            row.createCell(2).setCellValue(c.getVersion() != null ? c.getVersion() : 0);
            row.createCell(3).setCellValue(c.getAuthorName() != null ? c.getAuthorName() : "");
            for (int i = 0; i < headers.length; i++) {
                row.getCell(i).setCellStyle(dataStyle);
            }
        }

        for (int i = 0; i < headers.length; i++) {
            sheet.autoSizeColumn(i);
        }

        workbook.write(out);
        workbook.close();

        byte[] bytes = out.toByteArray();
        HttpHeaders headersHttp = new HttpHeaders();
        headersHttp.setContentType(MediaType.APPLICATION_OCTET_STREAM);
        headersHttp.setContentDispositionFormData("attachment", "contracts.xlsx");
        headersHttp.setContentLength(bytes.length);
        return new ResponseEntity<>(bytes, headersHttp, HttpStatus.OK);
    }

    @GetMapping("/download/{id}")
    @PreAuthorize("hasRole('USER') or hasRole('ADMIN')")
    public ResponseEntity<byte[]> download(@PathVariable Long id) throws IOException {
        return contractService.downloadContractFile(id);
    }

    @PostMapping("/archive/{id}")
    @PreAuthorize("hasRole('USER') or hasRole('ADMIN')")
    public ResponseEntity<Void> archive(@PathVariable Long id) {
        contractService.archiveContract(id);
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/restore/{id}")
    @PreAuthorize("hasRole('USER') or hasRole('ADMIN')")
    public ResponseEntity<Void> restoreContract(@PathVariable Long id) {
        contractService.restoreContract(id);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('USER') or hasRole('ADMIN')")
    public ResponseEntity<Void> deleteContract(@PathVariable Long id) {
        contractService.deleteContract(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/count")
    @PreAuthorize("hasRole('USER') or hasRole('ADMIN')")
    public ResponseEntity<Long> countContracts() {
        return ResponseEntity.ok(contractService.countContracts());
    }

    @GetMapping("/count/archived")
    @PreAuthorize("hasRole('USER') or hasRole('ADMIN')")
    public ResponseEntity<Long> countArchivedContracts() {
        return ResponseEntity.ok(contractService.countArchivedContracts());
    }

      @GetMapping("/by-rental/{rentalId}")
    @PreAuthorize("hasRole('USER') or hasRole('ADMIN')")
    public ResponseEntity<List<ContractListDto>> getContractsByRentalId(@PathVariable Long rentalId) {
        return ResponseEntity.ok(contractService.getContractsByRentalId(rentalId));
    }
}
