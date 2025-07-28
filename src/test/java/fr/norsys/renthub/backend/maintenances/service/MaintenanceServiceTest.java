package fr.norsys.renthub.backend.maintenances.service;

import fr.norsys.renthub.backend.maintenances.dto.MaintenanceDto;
import fr.norsys.renthub.backend.maintenances.enums.MaintenanceStatus;
import fr.norsys.renthub.backend.maintenances.model.Maintenance;
import fr.norsys.renthub.backend.maintenances.repository.MaintenanceRepository;
import fr.norsys.renthub.backend.providers.exceptions.ProviderNotFoundException;
import fr.norsys.renthub.backend.providers.model.Provider;
import fr.norsys.renthub.backend.providers.repository.ProviderRepository;
import fr.norsys.renthub.backend.vehicles.exceptions.VehicleNotFoundException;
import fr.norsys.renthub.backend.vehicles.model.Vehicle;
import fr.norsys.renthub.backend.vehicles.repository.VehicleRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.modelmapper.ModelMapper;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.argThat;


@ExtendWith(MockitoExtension.class)
@DisplayName("Maintenance Service Tests")
class MaintenanceServiceTest {

    @Mock
    private MaintenanceRepository maintenanceRepository;

    @Mock
    private VehicleRepository vehicleRepository;

    @Mock
    private ProviderRepository providerRepository;

    @Mock
    private ModelMapper modelMapper;

    @InjectMocks
    private MaintenanceService maintenanceService;

    private Maintenance maintenance;
    private MaintenanceDto maintenanceDto;
    private Vehicle vehicle1, vehicle2;
    private Provider provider1, provider2;

    @BeforeEach
    void setUp() {
        vehicle1 = Vehicle.builder()
                .id(1L)
                .plateNumber("A-123-B")
                .brand("Toyota")
                .build();

        vehicle2 = Vehicle.builder()
                .id(2L)
                .plateNumber("C-456-D")
                .brand("Honda")
                .build();

        provider1 = Provider.builder()
                .id(1L)
                .name("Atlas Garage")
                .email("contact@atlasgarage.ma")
                .phone("+212661234567")
                .build();

        provider2 = Provider.builder()
                .id(2L)
                .name("Auto Service")
                .email("info@autoservice.ma")
                .phone("+212662345678")
                .build();

        maintenance = Maintenance.builder()
                .id(1L)
                .name("Annual revision")
                .description("Complete vehicle revision")
                .totalAmount(new BigDecimal("2500.50"))
                .status(MaintenanceStatus.SCHEDULED)
                .scheduledDate(LocalDateTime.of(2025, 2, 15, 9, 0))
                .estimatedEndDate(LocalDateTime.of(2025, 2, 16, 17, 0))
                .vehicles(Arrays.asList(vehicle1, vehicle2))
                .providers(Arrays.asList(provider1, provider2))
                .build();

        maintenanceDto = MaintenanceDto.builder()
                .id(1L)
                .name("Annual revision")
                .description("Complete vehicle revision")
                .totalAmount(new BigDecimal("2500.50"))
                .status(MaintenanceStatus.SCHEDULED)
                .scheduledDate(LocalDateTime.of(2025, 2, 15, 9, 0))
                .estimatedEndDate(LocalDateTime.of(2025, 2, 16, 17, 0))
                .vehicleIds(Arrays.asList(1L, 2L))
                .providerIds(Arrays.asList(1L, 2L))
                .build();
    }

    @Test
    @DisplayName("Should create maintenance without vehicles and providers")
    void shouldCreateMaintenanceWithoutVehiclesAndProviders() {
        MaintenanceDto simpleDto = MaintenanceDto.builder()
                .name("Simple maintenance")
                .description("Test maintenance")
                .totalAmount(new BigDecimal("1000.00"))
                .build();

        Maintenance simpleMaintenance = Maintenance.builder()
                .name("Simple maintenance")
                .description("Test maintenance")
                .totalAmount(new BigDecimal("1000.00"))
                .build();

        when(modelMapper.map(simpleDto, Maintenance.class)).thenReturn(simpleMaintenance);
        when(maintenanceRepository.save(simpleMaintenance)).thenReturn(simpleMaintenance);
        when(modelMapper.map(simpleMaintenance, MaintenanceDto.class)).thenReturn(simpleDto);

        MaintenanceDto result = maintenanceService.saveMaintenance(simpleDto);

        assertThat(result).isNotNull();
        assertThat(result.getName()).isEqualTo("Simple maintenance");
        verify(maintenanceRepository, times(1)).save(simpleMaintenance);
        verify(vehicleRepository, never()).findAllById(any());
        verify(providerRepository, never()).findAllById(any());
    }

    @Test
    @DisplayName("Should create maintenance with vehicles and providers")
    void shouldCreateMaintenanceWithVehiclesAndProviders() {
        when(modelMapper.map(maintenanceDto, Maintenance.class)).thenReturn(maintenance);
        when(vehicleRepository.findAllById(Arrays.asList(1L, 2L))).thenReturn(Arrays.asList(vehicle1, vehicle2));
        when(providerRepository.findAllById(Arrays.asList(1L, 2L))).thenReturn(Arrays.asList(provider1, provider2));
        when(maintenanceRepository.save(any(Maintenance.class))).thenReturn(maintenance);

        MaintenanceDto resultDto = MaintenanceDto.builder()
                .id(1L)
                .name("Annual revision")
                .description("Complete vehicle revision")
                .totalAmount(new BigDecimal("2500.50"))
                .status(MaintenanceStatus.SCHEDULED)
                .vehicleIds(Arrays.asList(1L, 2L))
                .providerIds(Arrays.asList(1L, 2L))
                .build();

        when(modelMapper.map(maintenance, MaintenanceDto.class)).thenReturn(resultDto);

        MaintenanceDto result = maintenanceService.saveMaintenance(maintenanceDto);

        assertThat(result).isNotNull();
        assertThat(result.getName()).isEqualTo("Annual revision");
        assertThat(result.getVehicleIds()).hasSize(2);
        assertThat(result.getProviderIds()).hasSize(2);

        verify(vehicleRepository, times(1)).findAllById(Arrays.asList(1L, 2L));
        verify(providerRepository, times(1)).findAllById(Arrays.asList(1L, 2L));
        verify(maintenanceRepository, times(1)).save(any(Maintenance.class));
    }

    @Test
    @DisplayName("Should throw exception when vehicle not found")
    void shouldThrowExceptionWhenVehicleNotFound() {
        when(modelMapper.map(maintenanceDto, Maintenance.class)).thenReturn(maintenance);
        when(vehicleRepository.findAllById(Arrays.asList(1L, 2L))).thenReturn(Collections.singletonList(vehicle1));

        assertThatThrownBy(() -> maintenanceService.saveMaintenance(maintenanceDto))
                .isInstanceOf(VehicleNotFoundException.class)
                .hasMessage("One or more specified vehicles do not exist");

        verify(vehicleRepository, times(1)).findAllById(Arrays.asList(1L, 2L));
        verify(maintenanceRepository, never()).save(any());
    }

    @Test
    @DisplayName("Should throw exception when provider not found")
    void shouldThrowExceptionWhenProviderNotFound() {
        when(modelMapper.map(maintenanceDto, Maintenance.class)).thenReturn(maintenance);
        when(vehicleRepository.findAllById(Arrays.asList(1L, 2L))).thenReturn(Arrays.asList(vehicle1, vehicle2));
        when(providerRepository.findAllById(Arrays.asList(1L, 2L))).thenReturn(Collections.singletonList(provider1));

        assertThatThrownBy(() -> maintenanceService.saveMaintenance(maintenanceDto))
                .isInstanceOf(ProviderNotFoundException.class)
                .hasMessage("One or more specified providers do not exist");

        verify(vehicleRepository, times(1)).findAllById(Arrays.asList(1L, 2L));
        verify(providerRepository, times(1)).findAllById(Arrays.asList(1L, 2L));
        verify(maintenanceRepository, never()).save(any());
    }

    @Test
    @DisplayName("Should handle empty vehicle and provider lists")
    void shouldHandleEmptyVehicleAndProviderLists() {
        MaintenanceDto dtoWithEmptyLists = MaintenanceDto.builder()
                .name("Test Maintenance")
                .totalAmount(new BigDecimal("1000.00"))
                .vehicleIds(Collections.emptyList())
                .providerIds(Collections.emptyList())
                .build();

        Maintenance maintenanceWithEmptyLists = Maintenance.builder()
                .name("Test Maintenance")
                .totalAmount(new BigDecimal("1000.00"))
                .build();

        when(modelMapper.map(dtoWithEmptyLists, Maintenance.class)).thenReturn(maintenanceWithEmptyLists);
        when(maintenanceRepository.save(maintenanceWithEmptyLists)).thenReturn(maintenanceWithEmptyLists);
        when(modelMapper.map(maintenanceWithEmptyLists, MaintenanceDto.class)).thenReturn(dtoWithEmptyLists);

        MaintenanceDto result = maintenanceService.saveMaintenance(dtoWithEmptyLists);

        assertThat(result).isNotNull();
        verify(vehicleRepository, never()).findAllById(any());
        verify(providerRepository, never()).findAllById(any());
        verify(maintenanceRepository, times(1)).save(maintenanceWithEmptyLists);
    }

    @Test
    @DisplayName("Should handle null vehicle and provider lists")
    void shouldHandleNullVehicleAndProviderLists() {
        MaintenanceDto dtoWithNullLists = MaintenanceDto.builder()
                .name("Test Maintenance")
                .totalAmount(new BigDecimal("1000.00"))
                .vehicleIds(null)
                .providerIds(null)
                .build();

        Maintenance maintenanceWithNullLists = Maintenance.builder()
                .name("Test Maintenance")
                .totalAmount(new BigDecimal("1000.00"))
                .build();

        when(modelMapper.map(dtoWithNullLists, Maintenance.class)).thenReturn(maintenanceWithNullLists);
        when(maintenanceRepository.save(maintenanceWithNullLists)).thenReturn(maintenanceWithNullLists);
        when(modelMapper.map(maintenanceWithNullLists, MaintenanceDto.class)).thenReturn(dtoWithNullLists);

        MaintenanceDto result = maintenanceService.saveMaintenance(dtoWithNullLists);

        assertThat(result).isNotNull();
        verify(vehicleRepository, never()).findAllById(any());
        verify(providerRepository, never()).findAllById(any());
        verify(maintenanceRepository, times(1)).save(maintenanceWithNullLists);
    }


    @Test
    @DisplayName("Should process vehicles with valid IDs")
    void shouldProcessVehiclesWithValidIds() {
        List<Long> vehicleIds = Arrays.asList(1L, 2L);
        when(modelMapper.map(maintenanceDto, Maintenance.class)).thenReturn(maintenance);
        when(vehicleRepository.findAllById(vehicleIds)).thenReturn(Arrays.asList(vehicle1, vehicle2));
        when(providerRepository.findAllById(Arrays.asList(1L, 2L))).thenReturn(Arrays.asList(provider1, provider2));
        when(maintenanceRepository.save(any(Maintenance.class))).thenReturn(maintenance);
        when(modelMapper.map(maintenance, MaintenanceDto.class)).thenReturn(maintenanceDto);

        MaintenanceDto result = maintenanceService.saveMaintenance(maintenanceDto);

        assertThat(result).isNotNull();
        verify(vehicleRepository, times(1)).findAllById(vehicleIds);

        verify(maintenanceRepository, times(1)).save(argThat(m ->
                m.getVehicles() != null && m.getVehicles().size() == 2
        ));
    }

    @Test
    @DisplayName("Should process providers with valid IDs")
    void shouldProcessProvidersWithValidIds() {
        List<Long> providerIds = Arrays.asList(1L, 2L);
        when(modelMapper.map(maintenanceDto, Maintenance.class)).thenReturn(maintenance);
        when(vehicleRepository.findAllById(Arrays.asList(1L, 2L))).thenReturn(Arrays.asList(vehicle1, vehicle2));
        when(providerRepository.findAllById(providerIds)).thenReturn(Arrays.asList(provider1, provider2));
        when(maintenanceRepository.save(any(Maintenance.class))).thenReturn(maintenance);
        when(modelMapper.map(maintenance, MaintenanceDto.class)).thenReturn(maintenanceDto);

        MaintenanceDto result = maintenanceService.saveMaintenance(maintenanceDto);

        assertThat(result).isNotNull();
        verify(providerRepository, times(1)).findAllById(providerIds);

        verify(maintenanceRepository, times(1)).save(argThat(m ->
                m.getProviders() != null && m.getProviders().size() == 2
        ));
    }
}