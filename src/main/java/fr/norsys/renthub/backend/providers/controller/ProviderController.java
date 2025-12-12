package fr.norsys.renthub.backend.providers.controller;

import fr.norsys.renthub.backend.providers.dto.ProviderDto;
import fr.norsys.renthub.backend.providers.service.ProviderService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestBody;
import java.util.List;
import java.util.Map;
import fr.norsys.renthub.backend.providers.exceptions.ProviderNotFoundException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ContentDisposition;
import org.springframework.http.MediaType;
import java.io.IOException;

@RestController
@RequestMapping("/v1/api/provider")
@RequiredArgsConstructor
public class ProviderController {

    private final ProviderService providerService;

    @PostMapping("/save")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ProviderDto> saveProvider(@Valid @RequestBody ProviderDto providerDto) {
        ProviderDto savedProvider = providerService.saveProvider(providerDto);
        return ResponseEntity.status(HttpStatus.CREATED).body(savedProvider);
    }

    @GetMapping("/list")
    @PreAuthorize("hasAnyRole('ADMIN', 'USER')")
    public ResponseEntity<List<ProviderDto>> getAllProviders() {
        List<ProviderDto> providers = providerService.getAllProviders();
        return ResponseEntity.ok(providers);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'USER')")
    public ResponseEntity<ProviderDto> getProviderById(@PathVariable Long id) {
        ProviderDto provider = providerService.getProviderById(id);
        return ResponseEntity.ok(provider);
    }

    @GetMapping("/check-email")
    @PreAuthorize("hasRole('USER') or hasRole('ADMIN')")
    public ResponseEntity<Boolean> checkEmailExists(@RequestParam String email) {
        boolean exists = providerService.existsByEmail(email);
        return ResponseEntity.ok(exists);
    }

    @GetMapping("/check-phone")
    @PreAuthorize("hasRole('USER') or hasRole('ADMIN')")
    public ResponseEntity<Boolean> checkPhoneExists(@RequestParam String phone) {
        boolean exists = providerService.existsByPhone(phone);
        return ResponseEntity.ok(exists);
    }

    @PutMapping("/{id}/archive")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> archiveProvider(@PathVariable Long id) {
        try {
            ProviderDto archivedProvider = providerService.archiveProvider(id);
            return ResponseEntity.ok().body(Map.of(
                "message", "Provider archived successfully", 
                "success", true,
                "provider", archivedProvider
            ));
        } catch (ProviderNotFoundException e) {
            return ResponseEntity.notFound().build();
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("message", "Error while archiving: " + e.getMessage(), "success", false));
        }
    }

    @PutMapping("/update/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ProviderDto> updateProvider(@PathVariable Long id, @Valid @RequestBody ProviderDto providerDto) {
        ProviderDto updatedProvider = providerService.updateProvider(id, providerDto);
        return ResponseEntity.ok(updatedProvider);
    }

    @DeleteMapping("/{id}/delete")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> deleteProvider(@PathVariable Long id) {
        try {
            providerService.deleteProvider(id);
            return ResponseEntity.ok().body(Map.of("message", "Provider deleted successfully", "success", true));
        } catch (ProviderNotFoundException e) {
            return ResponseEntity.notFound().build();
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("message", "Error while deleting: " + e.getMessage(), "success", false));
        }
    }

    @PutMapping("/{id}/restore")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> restoreProvider(@PathVariable Long id) {
        try {
            ProviderDto restoredProvider = providerService.restoreProvider(id);
            return ResponseEntity.ok().body(Map.of(
                "message", "Provider restored successfully", 
                "success", true,
                "provider", restoredProvider
            ));
        } catch (ProviderNotFoundException e) {
            return ResponseEntity.notFound().build();
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("message", "Error while restoring: " + e.getMessage(), "success", false));
        }
    }

    @GetMapping("/list-with-archived")
    @PreAuthorize("hasAnyRole('ADMIN', 'USER')")
    public ResponseEntity<List<ProviderDto>> getAllProvidersWithArchived() {
        List<ProviderDto> providers = providerService.getAllProvidersWithArchived();
        return ResponseEntity.ok(providers);
    }

    @GetMapping("/export/excel")
    @PreAuthorize("hasAnyRole('ADMIN', 'USER')")
    public ResponseEntity<byte[]> exportProvidersToExcel() {
        try {
            byte[] excelBytes = providerService.exportProvidersToExcel();
            
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_OCTET_STREAM);
            headers.setContentDisposition(ContentDisposition.attachment()
                    .filename("providers.xlsx")
                    .build());
            headers.setContentLength(excelBytes.length);
            
            return new ResponseEntity<>(excelBytes, headers, HttpStatus.OK);
        } catch (IOException e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }
}