package fr.norsys.renthub.backend.vehicles.controller;

import fr.norsys.renthub.backend.maintenances.dto.MaintenanceDto;
import fr.norsys.renthub.backend.maintenances.exceptions.VehicleInMaintenanceException;
import fr.norsys.renthub.backend.maintenances.service.MaintenanceService;
import fr.norsys.renthub.backend.rentals.exceptions.VehicleNotAvailableException;
import fr.norsys.renthub.backend.rentals.service.VehicleRentalSyncService;
import fr.norsys.renthub.backend.vehicles.dto.FleetStatisticsDto;
import fr.norsys.renthub.backend.vehicles.dto.VehicleDto;
import fr.norsys.renthub.backend.vehicles.enums.VehicleStatus;
import fr.norsys.renthub.backend.vehicles.exceptions.VehicleNotFoundException;
import fr.norsys.renthub.backend.vehicles.service.VehicleService;
import lombok.RequiredArgsConstructor;
import org.apache.poi.ss.usermodel.BorderStyle;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.HorizontalAlignment;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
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

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/v1/api/vehicle")
@RequiredArgsConstructor
public class VehicleController {

    private final VehicleService vehicleService;
    private final VehicleRentalSyncService vehicleRentalSyncService;
    private final MaintenanceService maintenanceService;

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

    @GetMapping("/available")
    @PreAuthorize("hasRole('USER') or hasRole('ADMIN')")
    public ResponseEntity<List<VehicleDto>> getAvailableVehicles() {
        List<VehicleDto> availableVehicles = vehicleService.getAvailableVehiclesForRental();
        return ResponseEntity.ok(availableVehicles);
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

    @GetMapping("/{id}/available-for-rental")
    @PreAuthorize("hasRole('USER') or hasRole('ADMIN')")
    public ResponseEntity<Map<String, Object>> isVehicleAvailableForRental(@PathVariable Long id) {
        Map<String, Object> response = new HashMap<>();
        try {
            vehicleRentalSyncService.validateVehicleAvailability(id);
            response.put("available", true);
            response.put("message", "Vehicle is available for rental");
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            response.put("available", false);
            response.put("message", e.getMessage());
            return ResponseEntity.ok(response);
        }
    }

    @GetMapping("/{id}/unavailability-reasons")
    @PreAuthorize("hasRole('USER') or hasRole('ADMIN')")
    public ResponseEntity<Map<String, Object>> getVehicleUnavailabilityReasons(@PathVariable Long id) {
        Map<String, Object> response = new HashMap<>();
        try {
            VehicleDto vehicle = vehicleService.getVehicleById(id);
            if (vehicle.getStatus() == VehicleStatus.AVAILABLE) {
                response.put("available", true);
                response.put("reasons", List.of());
            } else {
                response.put("available", false);
                List<String> reasons = List.of(
                        "Vehicle status is: " + vehicle.getStatus().toString()
                );
                response.put("reasons", reasons);
            }
            return ResponseEntity.ok(response);
        } catch (VehicleNotFoundException e) {
            response.put("available", false);
            response.put("reasons", List.of("Vehicle not found"));
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
        }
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
    public ResponseEntity<?> updateVehicle(@PathVariable Long id, @RequestBody VehicleDto vehicleDto) {
        try {
            if (vehicleDto.getStatus() != null) {
                VehicleDto currentVehicle = vehicleService.getVehicleById(id);

                if (currentVehicle.getStatus() == VehicleStatus.RENTED &&
                        vehicleDto.getStatus() == VehicleStatus.AVAILABLE) {

                    vehicleRentalSyncService.validateNoActiveRentals(id);
                }
                if (vehicleDto.getStatus() == VehicleStatus.RENTED &&
                        currentVehicle.getStatus() != VehicleStatus.RENTED) {
                    vehicleRentalSyncService.validateHasActiveRentals(id);
                }
            }

            VehicleDto updatedVehicle = vehicleService.updateVehicle(id, vehicleDto);

            if (vehicleRentalSyncService != null) {
                vehicleRentalSyncService.forceSyncVehicleStatus(id);
            }

            return ResponseEntity.ok(updatedVehicle);

        } catch (VehicleNotAvailableException e) {
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("success", false);
            errorResponse.put("message", e.getMessage());
            errorResponse.put("code", "VEHICLE_HAS_ACTIVE_RENTALS");
            errorResponse.put("timestamp", System.currentTimeMillis());
            return ResponseEntity.status(HttpStatus.CONFLICT).body(errorResponse);

        } catch (Exception e) {
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("success", false);
            errorResponse.put("message", e.getMessage());
            errorResponse.put("timestamp", System.currentTimeMillis());
            return ResponseEntity.badRequest().body(errorResponse);
        }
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

        if (vehicleRentalSyncService != null) {
            vehicleRentalSyncService.forceSyncVehicleStatus(vehicleDto.getId());
        }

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

    @PostMapping("/sync-statuses")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, Object>> syncVehicleStatuses() {
        try {
            if (vehicleRentalSyncService != null) {
                vehicleRentalSyncService.validateStatusConsistency();
            }
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "Vehicle statuses synchronized successfully");
            response.put("timestamp", System.currentTimeMillis());
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            Map<String, Object> response = new HashMap<>();
            response.put("success", false);
            response.put("message", "Error synchronizing vehicle statuses: " + e.getMessage());
            response.put("timestamp", System.currentTimeMillis());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    @PostMapping("/{id}/sync-status")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, Object>> syncVehicleStatus(@PathVariable Long id) {
        try {
            if (vehicleRentalSyncService != null) {
                vehicleRentalSyncService.forceSyncVehicleStatus(id);
            }
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("message", "Vehicle status synchronized successfully");
            response.put("timestamp", System.currentTimeMillis());
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            Map<String, Object> response = new HashMap<>();
            response.put("success", false);
            response.put("message", "Error synchronizing vehicle status: " + e.getMessage());
            response.put("timestamp", System.currentTimeMillis());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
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

    @GetMapping("/total")
    @PreAuthorize("hasRole('USER') or hasRole('ADMIN')")
    public ResponseEntity<Long> getTotalVehiclesCount() {
        Long count = vehicleService.getTotalVehiclesCount();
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

    @PostMapping("/sync-rental-vehicle-change")
    @PreAuthorize("hasRole('USER') or hasRole('ADMIN')")
    public ResponseEntity<Map<String, Object>> syncRentalVehicleChange(@RequestBody Map<String, Object> request) {
        Map<String, Object> response = new HashMap<>();
        try {
            Long oldVehicleId = Long.valueOf(request.get("oldVehicleId").toString());
            Long newVehicleId = Long.valueOf(request.get("newVehicleId").toString());
            String rentalStatus = request.get("rentalStatus").toString();

            if (vehicleRentalSyncService != null) {
                vehicleRentalSyncService.syncVehicleStatusAfterRentalChange(
                        oldVehicleId,
                        newVehicleId,
                        rentalStatus
                );
            }

            response.put("success", true);
            response.put("message", "Vehicle statuses synchronized after rental change");
            response.put("timestamp", System.currentTimeMillis());

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            response.put("success", false);
            response.put("message", "Error synchronizing vehicle statuses: " + e.getMessage());
            response.put("timestamp", System.currentTimeMillis());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    @GetMapping("/{vehicleId}/validate-for-rental")
    @PreAuthorize("hasAnyRole('ADMIN', 'USER')")
    public ResponseEntity<Map<String, Object>> validateVehicleForRental(@PathVariable Long vehicleId) {
        Map<String, Object> response = new HashMap<>();

        try {
            maintenanceService.validateVehicleAvailableForRental(vehicleId);

            response.put("available", true);
            response.put("message", "Vehicle is available for rental");
            response.put("blocked_by_maintenance", false);

            return ResponseEntity.ok(response);

        } catch (VehicleInMaintenanceException e) {
            List<MaintenanceDto> activeMaintenances = maintenanceService.getActiveMaintenancesForVehicle(vehicleId);

            response.put("available", false);
            response.put("message", e.getMessage());
            response.put("blocked_by_maintenance", true);
            response.put("active_maintenances", activeMaintenances);
            response.put("maintenance_count", activeMaintenances.size());

            return ResponseEntity.status(HttpStatus.CONFLICT).body(response);

        } catch (VehicleNotFoundException e) {
            response.put("available", false);
            response.put("message", "Vehicle not found");
            response.put("blocked_by_maintenance", false);

            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);

        } catch (Exception e) {
            response.put("available", false);
            response.put("message", "Error validating vehicle: " + e.getMessage());
            response.put("blocked_by_maintenance", false);

            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    @PostMapping("/{vehicleId}/sync-maintenance-status")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, Object>> syncVehicleMaintenanceStatus(@PathVariable Long vehicleId) {
        Map<String, Object> response = new HashMap<>();

        try {
            VehicleDto vehicleBefore = vehicleService.getVehicleById(vehicleId);

            vehicleService.recalculateVehicleStatus(vehicleId);

            VehicleDto vehicleAfter = vehicleService.getVehicleById(vehicleId);

            response.put("success", true);
            response.put("vehicle_id", vehicleId);
            response.put("status_before", vehicleBefore.getStatus());
            response.put("status_after", vehicleAfter.getStatus());
            response.put("status_changed", !vehicleBefore.getStatus().equals(vehicleAfter.getStatus()));
            response.put("timestamp", System.currentTimeMillis());

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            response.put("success", false);
            response.put("message", "Error synchronizing vehicle status: " + e.getMessage());
            response.put("timestamp", System.currentTimeMillis());

            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    @PostMapping("/sync-maintenance-statuses")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, Object>> syncVehicleMaintenanceStatuses() {
        Map<String, Object> response = new HashMap<>();

        try {
            Map<String, Object> syncResult = vehicleService.syncAllVehicleStatuses();

            response.put("success", true);
            response.put("message", "Vehicle maintenance statuses synchronized successfully");
            response.put("sync_details", syncResult);
            response.put("timestamp", System.currentTimeMillis());

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            response.put("success", false);
            response.put("message", "Error during maintenance status synchronization: " + e.getMessage());
            response.put("timestamp", System.currentTimeMillis());

            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }
}