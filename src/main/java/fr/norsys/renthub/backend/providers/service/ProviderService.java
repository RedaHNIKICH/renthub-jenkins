package fr.norsys.renthub.backend.providers.service;

import fr.norsys.renthub.backend.providers.dto.ProviderDto;
import fr.norsys.renthub.backend.providers.exceptions.ProviderEmailConflictException;
import fr.norsys.renthub.backend.providers.exceptions.ProviderNotFoundException;
import fr.norsys.renthub.backend.providers.exceptions.ProviderPhoneConflictException;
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
        List<Provider> providers = providerRepository.findAll();
        return providers.stream()
                .map(provider -> modelMapper.map(provider, ProviderDto.class))
                .collect(Collectors.toList());
    }

    public ProviderDto getProviderById(Long id) {
        Provider provider = providerRepository.findById(id)
                .orElseThrow(() -> new ProviderNotFoundException("Provider not found with ID: " + id));
        return modelMapper.map(provider, ProviderDto.class);
    }
}