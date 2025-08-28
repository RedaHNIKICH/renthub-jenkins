package fr.norsys.renthub.backend.providers.service;

import fr.norsys.renthub.backend.providers.dto.ProviderDto;
import fr.norsys.renthub.backend.providers.exceptions.ProviderEmailExistsException;
import fr.norsys.renthub.backend.providers.exceptions.ProviderPhoneExistsException;
import fr.norsys.renthub.backend.providers.exceptions.ProviderNotFoundException;
import fr.norsys.renthub.backend.providers.exceptions.InvalidProviderDataException;
import fr.norsys.renthub.backend.providers.model.Provider;
import fr.norsys.renthub.backend.providers.repository.ProviderRepository;
import lombok.RequiredArgsConstructor;
import org.modelmapper.ModelMapper;
import org.springframework.stereotype.Service;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import java.io.ByteArrayOutputStream;
import java.io.IOException;

@Service
@RequiredArgsConstructor
public class ProviderService {

    private final ProviderRepository providerRepository;
    private final ModelMapper modelMapper;

    public ProviderDto saveProvider(ProviderDto providerDto) {
        validateProviderData(providerDto);
        
        if (providerRepository.existsByEmail(providerDto.getEmail())) {
            throw new ProviderEmailExistsException("A provider with this email already exists");
        }
        if (providerRepository.existsByPhone(providerDto.getPhone())) {
            throw new ProviderPhoneExistsException("A provider with this phone number already exists");
        }
        Provider provider = modelMapper.map(providerDto, Provider.class);
        Provider savedProvider = providerRepository.save(provider);
        return modelMapper.map(savedProvider, ProviderDto.class);
    }

    public boolean existsByEmail(String email) {
        return providerRepository.existsByEmail(email);
    }

    public boolean existsByPhone(String phone) {
        return providerRepository.existsByPhone(phone);
    }

    public List<ProviderDto> getAllProviders() {
        List<Provider> providers = providerRepository.findByIsArchivedFalse();
        return providers.stream()
                .map(provider -> modelMapper.map(provider, ProviderDto.class))
                .collect(Collectors.toList());
    }

    public List<ProviderDto> getAllProvidersWithArchived() {
        List<Provider> providers = providerRepository.findAll();
        return providers.stream()
                .map(provider -> modelMapper.map(provider, ProviderDto.class))
                .collect(Collectors.toList());
    }

    public ProviderDto getProviderById(Long id) {
        Provider provider = providerRepository.findById(id)
                .orElseThrow(() -> new ProviderNotFoundException("Provider with ID " + id + " not found"));
        return modelMapper.map(provider, ProviderDto.class);
    }

    public ProviderDto archiveProvider(Long providerId) {
        Provider provider = providerRepository.findById(providerId)
                .orElseThrow(() -> new ProviderNotFoundException("Provider not found with ID " + providerId));
        provider.setIsArchived(true);
        Provider savedProvider = providerRepository.save(provider);
        return modelMapper.map(savedProvider, ProviderDto.class);
    }

    public ProviderDto updateProvider(Long id, ProviderDto providerDto) {
        validateProviderData(providerDto);
        
        Provider existingProvider = providerRepository.findById(id)
                .orElseThrow(() -> new ProviderNotFoundException("Provider with ID " + id + " not found"));

        if (!existingProvider.getEmail().equals(providerDto.getEmail()) && 
            providerRepository.existsByEmail(providerDto.getEmail())) {
            throw new ProviderEmailExistsException("A provider with this email already exists");
        }

        if (!existingProvider.getPhone().equals(providerDto.getPhone()) && 
            providerRepository.existsByPhone(providerDto.getPhone())) {
            throw new ProviderPhoneExistsException("A provider with this phone number already exists");
        }

        existingProvider.setName(providerDto.getName());
        existingProvider.setEmail(providerDto.getEmail());
        existingProvider.setPhone(providerDto.getPhone());
        existingProvider.setAddress(providerDto.getAddress());

        Provider updatedProvider = providerRepository.save(existingProvider);
        return modelMapper.map(updatedProvider, ProviderDto.class);
    }

    private void validateProviderData(ProviderDto providerDto) {
        if (providerDto == null) {
            throw new InvalidProviderDataException("Provider data cannot be null");
        }
        if (providerDto.getName() == null || providerDto.getName().trim().isEmpty()) {
            throw new InvalidProviderDataException("Provider name is required");
        }
        if (providerDto.getEmail() == null || providerDto.getEmail().trim().isEmpty()) {
            throw new InvalidProviderDataException("Provider email is required");
        }
        if (providerDto.getPhone() == null || providerDto.getPhone().trim().isEmpty()) {
            throw new InvalidProviderDataException("Provider phone is required");
        }
        if (providerDto.getAddress() == null || providerDto.getAddress().trim().isEmpty()) {
            throw new InvalidProviderDataException("Provider address is required");
        }
    }

    public void deleteProvider(Long providerId) {
        Provider provider = providerRepository.findById(providerId)
                .orElseThrow(() -> new ProviderNotFoundException("Provider not found with ID " + providerId));
        providerRepository.delete(provider);
    }

    public ProviderDto restoreProvider(Long providerId) {
        Provider provider = providerRepository.findById(providerId)
                .orElseThrow(() -> new ProviderNotFoundException("Provider not found with ID " + providerId));
        provider.setIsArchived(false);
        Provider savedProvider = providerRepository.save(provider);
        return modelMapper.map(savedProvider, ProviderDto.class);
    }

    public byte[] exportProvidersToExcel() throws IOException {
        List<ProviderDto> providers = getAllProvidersWithArchived();
        
        try (Workbook workbook = new XSSFWorkbook()) {
            Sheet sheet = workbook.createSheet("Providers");
            
            Row headerRow = sheet.createRow(0);
            String[] headers = {"ID", "Name", "Email", "Phone", "Address", "Status", "Created At", "Updated At"};
            
            for (int i = 0; i < headers.length; i++) {
                Cell cell = headerRow.createCell(i);
                cell.setCellValue(headers[i]);
            }
            
            int rowNum = 1;
            for (ProviderDto provider : providers) {
                Row row = sheet.createRow(rowNum++);
                
                row.createCell(0).setCellValue(provider.getId() != null ? provider.getId() : 0L);
                row.createCell(1).setCellValue(provider.getName() != null ? provider.getName() : "");
                row.createCell(2).setCellValue(provider.getEmail() != null ? provider.getEmail() : "");
                row.createCell(3).setCellValue(provider.getPhone() != null ? provider.getPhone() : "");
                row.createCell(4).setCellValue(provider.getAddress() != null ? provider.getAddress() : "");
                row.createCell(5).setCellValue(provider.getIsArchived() != null && provider.getIsArchived() ? "Archived" : "Active");
                row.createCell(6).setCellValue(provider.getCreatedAt() != null ? provider.getCreatedAt().toString() : "");
                row.createCell(7).setCellValue(provider.getUpdatedAt() != null ? provider.getUpdatedAt().toString() : "");
            }
            
            for (int i = 0; i < headers.length; i++) {
                sheet.autoSizeColumn(i);
            }
            
            try (ByteArrayOutputStream outputStream = new ByteArrayOutputStream()) {
                workbook.write(outputStream);
                return outputStream.toByteArray();
            }
        }
    }
}