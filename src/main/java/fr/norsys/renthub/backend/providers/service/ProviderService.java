package fr.norsys.renthub.backend.providers.service;

import fr.norsys.renthub.backend.providers.dto.ProviderDto;
import fr.norsys.renthub.backend.providers.exceptions.ProviderEmailConflictException;
import fr.norsys.renthub.backend.providers.exceptions.ProviderPhoneConflictException;
import fr.norsys.renthub.backend.providers.exceptions.ProviderNotFoundException;
import fr.norsys.renthub.backend.providers.model.Provider;
import fr.norsys.renthub.backend.providers.repository.ProviderRepository;
import lombok.RequiredArgsConstructor;
import org.modelmapper.ModelMapper;
import org.springframework.stereotype.Service;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ProviderService {

    private final ProviderRepository providerRepository;
    private final ModelMapper modelMapper;

    public ProviderDto saveProvider(ProviderDto providerDto) {
        if (providerRepository.existsByEmail(providerDto.getEmail())) {
            throw new ProviderEmailConflictException("A provider with this email already exists");
        }
        if (providerRepository.existsByPhone(providerDto.getPhone())) {
            throw new ProviderPhoneConflictException("A provider with this phone number already exists");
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
}