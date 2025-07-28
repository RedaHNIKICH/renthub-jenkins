package fr.norsys.renthub.backend.vehicles.controller;

import fr.norsys.renthub.backend.vehicles.dto.FleetStatisticsDto;
import fr.norsys.renthub.backend.vehicles.dto.VehicleDto;
import fr.norsys.renthub.backend.vehicles.enums.VehicleStatus;
import fr.norsys.renthub.backend.vehicles.service.VehicleService;
import lombok.RequiredArgsConstructor;
import org.apache.poi.ss.usermodel.HorizontalAlignment;
import org.apache.poi.ss.util.CellRangeAddress;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.security.access.prepost.PreAuthorize;
import java.util.List;
import org.apache.poi.ss.usermodel.BorderStyle;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.IndexedColors;
import fr.norsys.renthub.backend.vehicles.dto.FleetStatisticsDto;
import fr.norsys.renthub.backend.vehicles.exceptions.VehicleNotFoundException;


@RestController
@RequestMapping("/v1/api/vehicle")
@RequiredArgsConstructor
public class VehicleController {

    private final VehicleService vehicleService;

    @PostMapping("/save")
    public ResponseEntity<VehicleDto> saveVehicle(@RequestBody VehicleDto vehicleDto) {
        VehicleDto savedVehicle = vehicleService.saveVehicle(vehicleDto);
        return ResponseEntity.status(HttpStatus.CREATED).body(savedVehicle);
    }

    @GetMapping("/vehicles")
    public ResponseEntity<List<VehicleDto>> getAllVehicles() {
        List<VehicleDto> vehicles = vehicleService.getAllVehicles();
        return ResponseEntity.ok(vehicles);
    }

    @GetMapping("/plate/{plateNumber}")
    @PreAuthorize("hasRole('USER') or hasRole('ADMIN')")
    public ResponseEntity<VehicleDto> getVehicleByPlateNumber(@PathVariable String plateNumber) {
        VehicleDto vehicleDto = vehicleService.getVehicleByPlateNumber(plateNumber);
        return ResponseEntity.ok(vehicleDto);
    }

    @GetMapping("/{id}")
    public ResponseEntity<VehicleDto> getVehicleById(@PathVariable Long id) {
        VehicleDto vehicle = vehicleService.getVehicleById(id);
        return ResponseEntity.ok(vehicle);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteVehicle(@PathVariable Long id) {
        vehicleService.deleteVehicleById(id);
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/{id}/restore")
    public ResponseEntity<VehicleDto> restoreVehicle(@PathVariable Long id) {
        try {
            VehicleDto restoredVehicle = vehicleService.restoreVehicle(id);
            return ResponseEntity.ok(restoredVehicle);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
        }
    }

    @PutMapping("/{id}")
    public ResponseEntity<VehicleDto> updateVehicle(@PathVariable Long id, @RequestBody VehicleDto vehicleDto) {
        VehicleDto updatedVehicle = vehicleService.updateVehicle(id, vehicleDto);
        return ResponseEntity.ok(updatedVehicle);
    }

    @PostMapping("/{id}/images")
    @PreAuthorize("hasRole('USER') or hasRole('ADMIN')")
    public ResponseEntity<String> uploadVehicleImages(@PathVariable Long id, @RequestParam("images") List<MultipartFile> images) {
        try {
            vehicleService.addImagesToVehicle(id, images, null);
            return ResponseEntity.ok("Images uploaded successfully");
        } catch (VehicleNotFoundException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body("Vehicle not found with ID: " + id);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Error uploading images: " + e.getMessage());
        }
    }
    @PostMapping("/vehicles/archive")
    public ResponseEntity<String> archiveVehicle(@RequestBody VehicleDto vehicleDto) {
        vehicleService.archiveVehicle(vehicleDto.getId());
        return ResponseEntity.ok("Vehicle archived successfully");
    }

    @GetMapping("/check-plate-number")
    public ResponseEntity<Boolean> checkPlateNumberExists(@RequestParam String plateNumber) {
        boolean exists = vehicleService.isPlateNumberExists(plateNumber);
        return ResponseEntity.ok(exists);
    }

    @GetMapping("/archived")
    public ResponseEntity<List<VehicleDto>> getArchivedVehicles() {
        return ResponseEntity.ok(vehicleService.getArchivedVehicles());
    }

    @GetMapping("/check-plate-number/{vehicleId}")
    public ResponseEntity<Boolean> checkPlateNumberExistsForOtherVehicle(
            @RequestParam String plateNumber,
            @PathVariable Long vehicleId) {
        boolean exists = vehicleService.isPlateNumberExistsForOtherVehicle(plateNumber, vehicleId);
        return ResponseEntity.ok(exists);
    }
    @GetMapping("/current")
    @PreAuthorize("hasRole('USER') or hasRole('ADMIN')")
    public ResponseEntity<List<VehicleDto>> getCurrentVehicles() {
        List<VehicleDto> currentVehicles = vehicleService.getCurrentVehicles();
        return ResponseEntity.ok(currentVehicles);
    }
    @GetMapping("/export")
    @PreAuthorize("hasRole('USER') or hasRole('ADMIN')")
    public ResponseEntity<byte[]> exportVehiclesToExcel() throws IOException {
        List<VehicleDto> vehicles = vehicleService.getCurrentVehicles();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Workbook workbook = new XSSFWorkbook();
        Sheet sheet = workbook.createSheet("Vehicles");

        CellStyle headerStyle = workbook.createCellStyle();
        Font headerFont = workbook.createFont();
        headerFont.setBold(true);
        headerStyle.setFont(headerFont);

        CellStyle dataStyle = workbook.createCellStyle();
        dataStyle.setBorderTop(BorderStyle.THIN);
        dataStyle.setBorderBottom(BorderStyle.THIN);
        dataStyle.setBorderLeft(BorderStyle.THIN);
        dataStyle.setBorderRight(BorderStyle.THIN);

        CellStyle availableStyle = workbook.createCellStyle();
        availableStyle.cloneStyleFrom(dataStyle);
        availableStyle.setFillForegroundColor(IndexedColors.GREEN.getIndex());
        availableStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);

        CellStyle rentedStyle = workbook.createCellStyle();
        rentedStyle.cloneStyleFrom(dataStyle);
        rentedStyle.setFillForegroundColor(IndexedColors.ORANGE.getIndex());
        rentedStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);

        CellStyle maintenanceStyle = workbook.createCellStyle();
        maintenanceStyle.cloneStyleFrom(dataStyle);
        maintenanceStyle.setFillForegroundColor(IndexedColors.YELLOW.getIndex());
        maintenanceStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);

        CellStyle archivedStyle = workbook.createCellStyle();
        archivedStyle.cloneStyleFrom(dataStyle);
        archivedStyle.setFillForegroundColor(IndexedColors.GREY_25_PERCENT.getIndex());
        archivedStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);

        Row headerRow = sheet.createRow(0);
        String[] excelHeaders = {"ID", "Plate Number", "Brand", "Model", "Type", "Daily Rental Price", "Status"};
        for (int i = 0; i < excelHeaders.length; i++) {
            Cell cell = headerRow.createCell(i);
            cell.setCellValue(excelHeaders[i]);
            cell.setCellStyle(headerStyle);
        }
        sheet.addMergedRegion(new CellRangeAddress(0, 0, 6, 7));

        for (int i = 0; i < excelHeaders.length; i++) {
            sheet.autoSizeColumn(i);
        }

        int rowNum = 1;
        for (VehicleDto vehicle : vehicles) {
            Row row = sheet.createRow(rowNum++);
            row.createCell(0).setCellValue(vehicle.getId() != null ? vehicle.getId() : 0L);
            row.createCell(1).setCellValue(vehicle.getPlateNumber() != null ? vehicle.getPlateNumber() : "");
            row.createCell(2).setCellValue(vehicle.getBrand() != null ? vehicle.getBrand() : "");
            row.createCell(3).setCellValue(vehicle.getModel() != null ? vehicle.getModel().toString() : "");
            row.createCell(4).setCellValue(vehicle.getType() != null ? vehicle.getType() : "");
            row.createCell(5).setCellValue(vehicle.getDailyRentalPrice() != null ? vehicle.getDailyRentalPrice() : 0L);

            Cell statusCell = row.createCell(6);
            VehicleStatus vehicleStatus = (vehicle.getStatus() != null) ? vehicle.getStatus() : VehicleStatus.AVAILABLE;
            switch (vehicleStatus) {
                case AVAILABLE:
                    statusCell.setCellValue("Available");
                    statusCell.setCellStyle(availableStyle);
                    break;
                case RENTED:
                    statusCell.setCellValue("Rented");
                    statusCell.setCellStyle(rentedStyle);
                    break;
                case MAINTENANCE:
                    statusCell.setCellValue("Maintenance");
                    statusCell.setCellStyle(maintenanceStyle);
                    break;
                case ARCHIVED:
                    statusCell.setCellValue("Archived");
                    statusCell.setCellStyle(archivedStyle);
                    break;
            }
            sheet.addMergedRegion(new CellRangeAddress(rowNum - 1, rowNum - 1, 6, 7));
            statusCell.getCellStyle().setAlignment(HorizontalAlignment.CENTER);

            for (int i = 0; i < excelHeaders.length - 1; i++) {
                row.getCell(i).setCellStyle(dataStyle);
            }
        }

        workbook.write(out);
        workbook.close();

        byte[] excelBytes = out.toByteArray();
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_OCTET_STREAM);
        headers.setContentDispositionFormData("attachment", "vehicles.xlsx");
        headers.setContentLength(excelBytes.length);

        return new ResponseEntity<>(excelBytes, headers, HttpStatus.OK);
    }
    @GetMapping("/fleet/count")
    @PreAuthorize("hasRole('USER') or hasRole('ADMIN')")
    public ResponseEntity<Long> getFleetVehicleCount() {
        Long count = vehicleService.getFleetVehicleCount();
        return ResponseEntity.ok(count);
    }
    @GetMapping("/fleet/count/status/{status}")
    @PreAuthorize("hasRole('USER') or hasRole('ADMIN')")
    public ResponseEntity<Long> getVehicleCountByStatus(@PathVariable VehicleStatus status) {
        Long count = vehicleService.getVehicleCountByStatus(status);
        return ResponseEntity.ok(count);
    }
    @GetMapping("/fleet/statistics")
    @PreAuthorize("hasRole('USER') or hasRole('ADMIN')")
    public ResponseEntity<FleetStatisticsDto> getFleetStatistics() {
        FleetStatisticsDto statistics = vehicleService.getFleetStatistics();
        return ResponseEntity.ok(statistics);
    }


}

