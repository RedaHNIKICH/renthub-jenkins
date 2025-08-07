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

    public ProviderDto getProviderById(Long id) {
        Provider provider = providerRepository.findById(id)
                .orElseThrow(() -> new ProviderNotFoundException("Provider with ID " + id + " not found"));
        return modelMapper.map(provider, ProviderDto.class);
    }

    public void archiveProvider(Long providerId) {
        Provider provider = providerRepository.findById(providerId)
                .orElseThrow(() -> new ProviderNotFoundException("Provider not found with ID " + providerId));
        provider.setIsArchived(true);
        providerRepository.save(provider);
    }

    public ProviderDto restoreProvider(Long providerId) {
        Provider provider = providerRepository.findByIdAndIsArchivedTrue(providerId)
                .orElseThrow(() -> new ProviderNotFoundException("Archived provider not found with ID " + providerId));
        provider.setIsArchived(false);
        Provider savedProvider = providerRepository.save(provider);
        return modelMapper.map(savedProvider, ProviderDto.class);
    }

    public List<ProviderDto> getArchivedProviders() {
        List<Provider> archivedProviders = providerRepository.findByIsArchivedTrue();
        return archivedProviders.stream()
                .map(provider -> modelMapper.map(provider, ProviderDto.class))
                .collect(Collectors.toList());
    }

    public List<ProviderDto> getCurrentProviders() {
        List<Provider> currentProviders = providerRepository.findByIsArchivedFalse();
        return currentProviders.stream()
                .map(provider -> modelMapper.map(provider, ProviderDto.class))
                .collect(Collectors.toList());
    }

    public Long getArchivedProvidersCount() {
        return providerRepository.countByIsArchivedTrue();
    }

    public Long getCurrentProvidersCount() {
        return providerRepository.countByIsArchivedFalse();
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
}