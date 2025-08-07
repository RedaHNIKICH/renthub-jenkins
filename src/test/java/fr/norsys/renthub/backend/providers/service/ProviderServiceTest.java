package fr.norsys.renthub.backend.providers.service;

import fr.norsys.renthub.backend.providers.dto.ProviderDto;
import fr.norsys.renthub.backend.providers.exceptions.ProviderEmailConflictException;
import fr.norsys.renthub.backend.providers.exceptions.ProviderPhoneConflictException;
import fr.norsys.renthub.backend.providers.exceptions.ProviderNotFoundException;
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

import java.util.Arrays;
import java.util.List;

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
                .build();

        providerDto = ProviderDto.builder()
                .id(1L)
                .name("Atlas Garage")
                .address("Sidi Ghanem Industrial Zone")
                .email("contact@atlasgarage.ma")
                .phone("+212661234567")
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
                .isInstanceOf(ProviderEmailConflictException.class)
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
                .isInstanceOf(ProviderPhoneConflictException.class)
                .hasMessage("A provider with this phone number already exists");

        verify(providerRepository, times(1)).existsByEmail(providerDto.getEmail());
        verify(providerRepository, times(1)).existsByPhone(providerDto.getPhone());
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
    @DisplayName("Should return false when email does not exist")
    void shouldReturnFalseWhenEmailDoesNotExist() {
        String email = "nonexistent@test.com";
        when(providerRepository.existsByEmail(email)).thenReturn(false);

        boolean result = providerService.existsByEmail(email);

        assertThat(result).isFalse();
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
    @DisplayName("Should return false when phone does not exist")
    void shouldReturnFalseWhenPhoneDoesNotExist() {
        String phone = "+212699999999";
        when(providerRepository.existsByPhone(phone)).thenReturn(false);

        boolean result = providerService.existsByPhone(phone);

        assertThat(result).isFalse();
        verify(providerRepository, times(1)).existsByPhone(phone);
    }

    @Test
    @DisplayName("Should handle null or empty email")
    void shouldHandleNullOrEmptyEmail() {
        when(providerRepository.existsByEmail(null)).thenReturn(false);
        when(providerRepository.existsByEmail("")).thenReturn(false);

        assertThat(providerService.existsByEmail(null)).isFalse();
        assertThat(providerService.existsByEmail("")).isFalse();

        verify(providerRepository, times(1)).existsByEmail(null);
        verify(providerRepository, times(1)).existsByEmail("");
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
        assertThat(result.get(0).getEmail()).isEqualTo("contact@atlasgarage.ma");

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
        when(providerRepository.findById(1L)).thenReturn(java.util.Optional.of(provider));

        providerService.archiveProvider(1L);

        assertThat(provider.getIsArchived()).isTrue();
        verify(providerRepository, times(1)).findById(1L);
        verify(providerRepository, times(1)).save(provider);
    }

    @Test
    @DisplayName("Should throw exception when archiving non-existent provider")
    void shouldThrowExceptionWhenArchivingNonExistentProvider() {
        when(providerRepository.findById(999L)).thenReturn(java.util.Optional.empty());

        assertThatThrownBy(() -> providerService.archiveProvider(999L))
                .isInstanceOf(ProviderNotFoundException.class)
                .hasMessage("Provider not found with ID 999");

        verify(providerRepository, times(1)).findById(999L);
        verify(providerRepository, never()).save(any());
    }
}