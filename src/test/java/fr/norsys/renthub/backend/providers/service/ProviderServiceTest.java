package fr.norsys.renthub.backend.providers.service;

import fr.norsys.renthub.backend.providers.dto.ProviderDto;
import fr.norsys.renthub.backend.providers.exceptions.ProviderEmailExistsException;
import fr.norsys.renthub.backend.providers.exceptions.ProviderPhoneExistsException;
import fr.norsys.renthub.backend.providers.exceptions.ProviderNotFoundException;
import fr.norsys.renthub.backend.providers.exceptions.InvalidProviderDataException;
import fr.norsys.renthub.backend.providers.model.Provider;
import fr.norsys.renthub.backend.providers.repository.ProviderRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.modelmapper.ModelMapper;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.anyString;
import static org.mockito.Mockito.anyLong;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

@ExtendWith(MockitoExtension.class)
@DisplayName("Provider Service Tests")
class ProviderServiceTest {

    @Mock
    private ProviderRepository providerRepository;

    @Mock
    private ModelMapper modelMapper;

    @InjectMocks
    private ProviderService providerService;

    private Provider provider;
    private ProviderDto providerDto;

    @BeforeEach
    void setUp() {
        provider = Provider.builder()
                .id(1L)
                .name("Atlas Garage")
                .address("Sidi Ghanem Industrial Zone")
                .email("contact@atlasgarage.ma")
                .phone("+212661234567")
                .isArchived(false)
                .build();

        providerDto = ProviderDto.builder()
                .id(1L)
                .name("Atlas Garage")
                .address("Sidi Ghanem Industrial Zone")
                .email("contact@atlasgarage.ma")
                .phone("+212661234567")
                .isArchived(false)
                .build();
    }

    @Test
    @DisplayName("Should save provider successfully")
    void shouldSaveProviderSuccessfully() {
        when(providerRepository.existsByEmail(providerDto.getEmail())).thenReturn(false);
        when(providerRepository.existsByPhone(providerDto.getPhone())).thenReturn(false);
        when(modelMapper.map(providerDto, Provider.class)).thenReturn(provider);
        when(providerRepository.save(provider)).thenReturn(provider);
        when(modelMapper.map(provider, ProviderDto.class)).thenReturn(providerDto);

        ProviderDto result = providerService.saveProvider(providerDto);

        assertThat(result).isNotNull();
        assertThat(result.getName()).isEqualTo("Atlas Garage");
        assertThat(result.getEmail()).isEqualTo("contact@atlasgarage.ma");
        assertThat(result.getPhone()).isEqualTo("+212661234567");

        verify(providerRepository, times(1)).existsByEmail(providerDto.getEmail());
        verify(providerRepository, times(1)).existsByPhone(providerDto.getPhone());
        verify(providerRepository, times(1)).save(provider);
    }

    @Test
    @DisplayName("Should throw exception when email already exists")
    void shouldThrowExceptionWhenEmailAlreadyExists() {
        when(providerRepository.existsByEmail(providerDto.getEmail())).thenReturn(true);

        assertThatThrownBy(() -> providerService.saveProvider(providerDto))
                .isInstanceOf(ProviderEmailExistsException.class)
                .hasMessage("A provider with this email already exists");

        verify(providerRepository, times(1)).existsByEmail(providerDto.getEmail());
        verify(providerRepository, never()).existsByPhone(anyString());
        verify(providerRepository, never()).save(any());
    }

    @Test
    @DisplayName("Should throw exception when phone already exists")
    void shouldThrowExceptionWhenPhoneAlreadyExists() {
        when(providerRepository.existsByEmail(providerDto.getEmail())).thenReturn(false);
        when(providerRepository.existsByPhone(providerDto.getPhone())).thenReturn(true);

        assertThatThrownBy(() -> providerService.saveProvider(providerDto))
                .isInstanceOf(ProviderPhoneExistsException.class)
                .hasMessage("A provider with this phone number already exists");

        verify(providerRepository, times(1)).existsByEmail(providerDto.getEmail());
        verify(providerRepository, times(1)).existsByPhone(providerDto.getPhone());
        verify(providerRepository, never()).save(any());
    }

    @Test
    @DisplayName("Should get provider by ID successfully")
    void shouldGetProviderByIdSuccessfully() {
        Long providerId = 1L;
        when(providerRepository.findById(providerId)).thenReturn(Optional.of(provider));
        when(modelMapper.map(provider, ProviderDto.class)).thenReturn(providerDto);

        ProviderDto result = providerService.getProviderById(providerId);

        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo(providerId);
        assertThat(result.getName()).isEqualTo("Atlas Garage");
        assertThat(result.getEmail()).isEqualTo("contact@atlasgarage.ma");
        assertThat(result.getPhone()).isEqualTo("+212661234567");

        verify(providerRepository, times(1)).findById(providerId);
        verify(modelMapper, times(1)).map(provider, ProviderDto.class);
    }

    @Test
    @DisplayName("Should throw ProviderNotFoundException when provider not found by ID")
    void shouldThrowProviderNotFoundExceptionWhenProviderNotFoundById() {
        Long providerId = 999L;
        when(providerRepository.findById(providerId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> providerService.getProviderById(providerId))
                .isInstanceOf(ProviderNotFoundException.class)
                .hasMessage("Provider with ID " + providerId + " not found");

        verify(providerRepository, times(1)).findById(providerId);
        verify(modelMapper, never()).map(any(), any());
    }

    @Test
    @DisplayName("Should update provider successfully when no conflicts")
    void shouldUpdateProviderSuccessfullyWhenNoConflicts() {
        Long providerId = 1L;
        ProviderDto updateDto = ProviderDto.builder()
                .id(providerId)
                .name("Updated Atlas Garage")
                .address("Updated Address")
                .email("contact@atlasgarage.ma")
                .phone("+212661234567")
                .build();

        when(providerRepository.findById(providerId)).thenReturn(Optional.of(provider));
        when(providerRepository.save(any(Provider.class))).thenReturn(provider);
        when(modelMapper.map(provider, ProviderDto.class)).thenReturn(updateDto);

        ProviderDto result = providerService.updateProvider(providerId, updateDto);

        assertThat(result).isNotNull();
        assertThat(result.getName()).isEqualTo("Updated Atlas Garage");
        assertThat(result.getAddress()).isEqualTo("Updated Address");

        verify(providerRepository, times(1)).findById(providerId);
        verify(providerRepository, times(1)).save(any(Provider.class));
        verify(providerRepository, never()).existsByEmail(anyString());
        verify(providerRepository, never()).existsByPhone(anyString());
    }

    @Test
    @DisplayName("Should throw InvalidProviderDataException when provider data is null")
    void shouldThrowInvalidProviderDataExceptionWhenProviderDataIsNull() {
        assertThatThrownBy(() -> providerService.saveProvider(null))
                .isInstanceOf(InvalidProviderDataException.class)
                .hasMessage("Provider data cannot be null");

        verify(providerRepository, never()).existsByEmail(anyString());
        verify(providerRepository, never()).existsByPhone(anyString());
        verify(providerRepository, never()).save(any());
    }

    @Test
    @DisplayName("Should return true when email exists")
    void shouldReturnTrueWhenEmailExists() {
        String email = "contact@atlasgarage.ma";
        when(providerRepository.existsByEmail(email)).thenReturn(true);

        boolean result = providerService.existsByEmail(email);

        assertThat(result).isTrue();
        verify(providerRepository, times(1)).existsByEmail(email);
    }

    @Test
    @DisplayName("Should return true when phone exists")
    void shouldReturnTrueWhenPhoneExists() {
        String phone = "+212661234567";
        when(providerRepository.existsByPhone(phone)).thenReturn(true);

        boolean result = providerService.existsByPhone(phone);

        assertThat(result).isTrue();
        verify(providerRepository, times(1)).existsByPhone(phone);
    }

    @Test
    @DisplayName("Should get all providers successfully")
    void shouldGetAllProvidersSuccessfully() {
        List<Provider> providers = Arrays.asList(provider);
        when(providerRepository.findByIsArchivedFalse()).thenReturn(providers);
        when(modelMapper.map(provider, ProviderDto.class)).thenReturn(providerDto);

        List<ProviderDto> result = providerService.getAllProviders();

        assertThat(result).isNotNull();
        assertThat(result).hasSize(1);
        assertThat(result.get(0).getName()).isEqualTo("Atlas Garage");

        verify(providerRepository, times(1)).findByIsArchivedFalse();
        verify(modelMapper, times(1)).map(provider, ProviderDto.class);
    }


    @Test
    @DisplayName("Should return empty list when no providers exist")
    void shouldReturnEmptyListWhenNoProvidersExist() {
        when(providerRepository.findByIsArchivedFalse()).thenReturn(Arrays.asList());

        List<ProviderDto> result = providerService.getAllProviders();

        assertThat(result).isNotNull();
        assertThat(result).isEmpty();

        verify(providerRepository, times(1)).findByIsArchivedFalse();
        verify(modelMapper, never()).map(any(), any());
    }

    @Test
    @DisplayName("Should handle null or empty phone")
    void shouldHandleNullOrEmptyPhone() {
        when(providerRepository.existsByPhone(null)).thenReturn(false);
        when(providerRepository.existsByPhone("")).thenReturn(false);

        assertThat(providerService.existsByPhone(null)).isFalse();
        assertThat(providerService.existsByPhone("")).isFalse();

        verify(providerRepository, times(1)).existsByPhone(null);
        verify(providerRepository, times(1)).existsByPhone("");
    }

    @Test
    @DisplayName("Should archive provider successfully")
    void shouldArchiveProviderSuccessfully() {
        when(providerRepository.findById(1L)).thenReturn(Optional.of(provider));

        providerService.archiveProvider(1L);

        assertThat(provider.getIsArchived()).isTrue();
        verify(providerRepository, times(1)).findById(1L);
        verify(providerRepository, times(1)).save(provider);
    }

    @Test
    @DisplayName("Should throw exception when archiving non-existent provider")
    void shouldThrowExceptionWhenArchivingNonExistentProvider() {
        when(providerRepository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> providerService.archiveProvider(999L))
                .isInstanceOf(ProviderNotFoundException.class)
                .hasMessage("Provider not found with ID 999");

        verify(providerRepository, times(1)).findById(999L);
        verify(providerRepository, never()).save(any());
    }

    @Test
    @DisplayName("Should restore provider successfully")
    void shouldRestoreProviderSuccessfully() {
        Provider archivedProvider = Provider.builder()
                .id(1L)
                .name("Atlas Garage")
                .address("Sidi Ghanem Industrial Zone")
                .email("contact@atlasgarage.ma")
                .phone("+212661234567")
                .isArchived(true)
                .build();

        when(providerRepository.findByIdAndIsArchivedTrue(1L)).thenReturn(Optional.of(archivedProvider));
        when(providerRepository.save(archivedProvider)).thenReturn(archivedProvider);
        when(modelMapper.map(archivedProvider, ProviderDto.class)).thenReturn(providerDto);

        ProviderDto result = providerService.restoreProvider(1L);

        assertThat(result).isNotNull();
        assertThat(archivedProvider.getIsArchived()).isFalse();
        verify(providerRepository, times(1)).findByIdAndIsArchivedTrue(1L);
        verify(providerRepository, times(1)).save(archivedProvider);
    }

    @Test
    @DisplayName("Should get archived providers successfully")
    void shouldGetArchivedProvidersSuccessfully() {
        Provider archivedProvider = Provider.builder()
                .id(1L)
                .name("Atlas Garage")
                .address("Sidi Ghanem Industrial Zone")
                .email("contact@atlasgarage.ma")
                .phone("+212661234567")
                .isArchived(true)
                .build();

        List<Provider> archivedProviders = Arrays.asList(archivedProvider);
        when(providerRepository.findByIsArchivedTrue()).thenReturn(archivedProviders);
        when(modelMapper.map(archivedProvider, ProviderDto.class)).thenReturn(providerDto);

        List<ProviderDto> result = providerService.getArchivedProviders();

        assertThat(result).isNotNull();
        assertThat(result).hasSize(1);
        assertThat(result.get(0).getName()).isEqualTo("Atlas Garage");
        verify(providerRepository, times(1)).findByIsArchivedTrue();
    }

    @Test
    @DisplayName("Should get current providers successfully")
    void shouldGetCurrentProvidersSuccessfully() {
        List<Provider> currentProviders = Arrays.asList(provider);
        when(providerRepository.findByIsArchivedFalse()).thenReturn(currentProviders);
        when(modelMapper.map(provider, ProviderDto.class)).thenReturn(providerDto);

        List<ProviderDto> result = providerService.getCurrentProviders();

        assertThat(result).isNotNull();
        assertThat(result).hasSize(1);
        assertThat(result.get(0).getName()).isEqualTo("Atlas Garage");
        verify(providerRepository, times(1)).findByIsArchivedFalse();
    }

    @Test
    @DisplayName("Should get archived providers count")
    void shouldGetArchivedProvidersCount() {
        when(providerRepository.countByIsArchivedTrue()).thenReturn(5L);

        Long result = providerService.getArchivedProvidersCount();

        assertThat(result).isEqualTo(5L);
        verify(providerRepository, times(1)).countByIsArchivedTrue();
    }

    @Test
    @DisplayName("Should get current providers count")
    void shouldGetCurrentProvidersCount() {
        when(providerRepository.countByIsArchivedFalse()).thenReturn(10L);

        Long result = providerService.getCurrentProvidersCount();

        assertThat(result).isEqualTo(10L);
        verify(providerRepository, times(1)).countByIsArchivedFalse();
    }

}