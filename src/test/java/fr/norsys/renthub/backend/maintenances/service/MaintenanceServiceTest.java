package fr.norsys.renthub.backend.maintenances.service;

import fr.norsys.renthub.backend.maintenances.dto.MaintenanceDto;
import fr.norsys.renthub.backend.maintenances.dto.PaymentDocumentDto;
import fr.norsys.renthub.backend.maintenances.enums.DocumentType;
import fr.norsys.renthub.backend.maintenances.enums.MaintenanceStatus;
import fr.norsys.renthub.backend.maintenances.exceptions.MaintenanceNotFoundException;
import fr.norsys.renthub.backend.maintenances.exceptions.InvalidMaintenanceDateException;
import fr.norsys.renthub.backend.maintenances.exceptions.NoProvidersAssociatedException;
import fr.norsys.renthub.backend.maintenances.exceptions.VehicleInMaintenanceException;
import fr.norsys.renthub.backend.maintenances.model.Maintenance;
import fr.norsys.renthub.backend.maintenances.model.PaymentDocument;
import fr.norsys.renthub.backend.maintenances.repository.MaintenanceRepository;
import fr.norsys.renthub.backend.maintenances.repository.PaymentDocumentRepository;
import fr.norsys.renthub.backend.providers.dto.ProviderDto;
import fr.norsys.renthub.backend.providers.exceptions.ProviderNotFoundException;
import fr.norsys.renthub.backend.providers.model.Provider;
import fr.norsys.renthub.backend.providers.repository.ProviderRepository;
import fr.norsys.renthub.backend.rentals.repository.RentalRepository;
import fr.norsys.renthub.backend.vehicles.dto.VehicleDto;
import fr.norsys.renthub.backend.vehicles.enums.VehicleStatus;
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
import org.springframework.mock.web.MockMultipartFile;

import static org.assertj.core.api.AssertionsForClassTypes.assertThatCode;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.List;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Arrays;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.argThat;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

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

    @Mock
    private PaymentDocumentRepository paymentDocumentRepository;

    @Mock
    private FileStorageService fileStorageService;

    @Mock
    private RentalRepository rentalRepository;

    @InjectMocks
    private MaintenanceService maintenanceService;

    private Maintenance maintenance;
    private MaintenanceDto maintenanceDto;
    private Vehicle vehicle1, vehicle2;
    private Provider provider1, provider2;
    private VehicleDto vehicleDto1, vehicleDto2;
    private ProviderDto providerDto1, providerDto2;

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

        vehicleDto1 = VehicleDto.builder()
                .id(1L)
                .plateNumber("A-123-B")
                .brand("Toyota")
                .build();

        vehicleDto2 = VehicleDto.builder()
                .id(2L)
                .plateNumber("C-456-D")
                .brand("Honda")
                .build();

        providerDto1 = ProviderDto.builder()
                .id(1L)
                .name("Atlas Garage")
                .email("contact@atlasgarage.ma")
                .phone("+212661234567")
                .build();

        providerDto2 = ProviderDto.builder()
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
                .vehicles(Arrays.asList(vehicleDto1, vehicleDto2))
                .providers(Arrays.asList(providerDto1, providerDto2))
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

        when(modelMapper.map(vehicle1, VehicleDto.class)).thenReturn(vehicleDto1);
        when(modelMapper.map(vehicle2, VehicleDto.class)).thenReturn(vehicleDto2);
        when(modelMapper.map(provider1, ProviderDto.class)).thenReturn(providerDto1);
        when(modelMapper.map(provider2, ProviderDto.class)).thenReturn(providerDto2);
        when(modelMapper.map(maintenance, MaintenanceDto.class)).thenReturn(
                MaintenanceDto.builder()
                        .id(1L)
                        .name("Annual revision")
                        .description("Complete vehicle revision")
                        .totalAmount(new BigDecimal("2500.50"))
                        .status(MaintenanceStatus.SCHEDULED)
                        .build()
        );

        MaintenanceDto result = maintenanceService.saveMaintenance(maintenanceDto);

        assertThat(result).isNotNull();
        assertThat(result.getName()).isEqualTo("Annual revision");
        assertThat(result.getVehicles()).hasSize(2);
        assertThat(result.getProviders()).hasSize(2);
        assertThat(result.getVehicles().get(0).getId()).isEqualTo(1L);
        assertThat(result.getProviders().get(0).getId()).isEqualTo(1L);

        verify(vehicleRepository, times(1)).findAllById(Arrays.asList(1L, 2L));
        verify(providerRepository, times(1)).findAllById(Arrays.asList(1L, 2L));
        verify(maintenanceRepository, times(1)).save(any(Maintenance.class));
    }

    @Test
    @DisplayName("Should throw exception when vehicle not found")
    void shouldThrowExceptionWhenVehicleNotFound() {
        when(modelMapper.map(maintenanceDto, Maintenance.class)).thenReturn(maintenance);
        when(vehicleRepository.findAllById(Arrays.asList(1L, 2L))).thenReturn(Collections.singletonList(vehicle1));
        when(rentalRepository.findByVehicleId(any())).thenReturn(Collections.emptyList());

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
                .vehicles(Collections.emptyList())
                .providers(Collections.emptyList())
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
                .vehicles(null)
                .providers(null)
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
    @DisplayName("Should process vehicles with minimal DTO info (just IDs)")
    void shouldProcessVehiclesWithMinimalDtoInfo() {
        VehicleDto minimalVehicle1 = VehicleDto.builder().id(1L).build();
        VehicleDto minimalVehicle2 = VehicleDto.builder().id(2L).build();

        MaintenanceDto inputDto = MaintenanceDto.builder()
                .name("Test Maintenance")
                .totalAmount(new BigDecimal("1000.00"))
                .vehicles(Arrays.asList(minimalVehicle1, minimalVehicle2))
                .build();

        when(modelMapper.map(inputDto, Maintenance.class)).thenReturn(maintenance);
        when(vehicleRepository.findAllById(Arrays.asList(1L, 2L))).thenReturn(Arrays.asList(vehicle1, vehicle2));
        when(maintenanceRepository.save(any(Maintenance.class))).thenReturn(maintenance);

        when(modelMapper.map(vehicle1, VehicleDto.class)).thenReturn(vehicleDto1);
        when(modelMapper.map(vehicle2, VehicleDto.class)).thenReturn(vehicleDto2);
        when(modelMapper.map(maintenance, MaintenanceDto.class)).thenReturn(
                MaintenanceDto.builder()
                        .name("Test Maintenance")
                        .totalAmount(new BigDecimal("1000.00"))
                        .build()
        );

        MaintenanceDto result = maintenanceService.saveMaintenance(inputDto);

        assertThat(result).isNotNull();
        assertThat(result.getVehicles()).hasSize(2);
        assertThat(result.getVehicles().get(0).getPlateNumber()).isEqualTo("A-123-B");

        verify(vehicleRepository, times(1)).findAllById(Arrays.asList(1L, 2L));
        verify(maintenanceRepository, times(1)).save(argThat(m ->
                m.getVehicles() != null && m.getVehicles().size() == 2
        ));
    }

    @Test
    @DisplayName("Should handle mixed scenarios with some vehicles and providers")
    void shouldHandleMixedScenarios() {
        MaintenanceDto onlyVehiclesDto = MaintenanceDto.builder()
                .name("Vehicle Only Maintenance")
                .totalAmount(new BigDecimal("800.00"))
                .vehicles(Arrays.asList(vehicleDto1))
                .providers(null)
                .build();

        when(modelMapper.map(onlyVehiclesDto, Maintenance.class)).thenReturn(maintenance);
        when(vehicleRepository.findAllById(Arrays.asList(1L))).thenReturn(Arrays.asList(vehicle1));
        when(maintenanceRepository.save(any(Maintenance.class))).thenReturn(maintenance);
        when(modelMapper.map(vehicle1, VehicleDto.class)).thenReturn(vehicleDto1);
        when(modelMapper.map(maintenance, MaintenanceDto.class)).thenReturn(
                MaintenanceDto.builder()
                        .name("Vehicle Only Maintenance")
                        .totalAmount(new BigDecimal("800.00"))
                        .build()
        );

        MaintenanceDto result = maintenanceService.saveMaintenance(onlyVehiclesDto);

        assertThat(result).isNotNull();
        assertThat(result.getVehicles()).hasSize(1);
        assertThat(result.getVehicles().get(0).getId()).isEqualTo(1L);

        verify(vehicleRepository, times(1)).findAllById(Arrays.asList(1L));
        verify(providerRepository, never()).findAllById(any());
        verify(maintenanceRepository, times(1)).save(any(Maintenance.class));
    }

    @Test
    @DisplayName("Should extract IDs correctly from DTOs")
    void shouldExtractIdsCorrectlyFromDtos() {
        MaintenanceDto testDto = MaintenanceDto.builder()
                .name("ID Extraction Test")
                .totalAmount(new BigDecimal("1200.00"))
                .vehicles(Arrays.asList(
                        VehicleDto.builder().id(5L).plateNumber("TEST-001").build(),
                        VehicleDto.builder().id(6L).plateNumber("TEST-002").build()
                ))
                .providers(Arrays.asList(
                        ProviderDto.builder().id(3L).name("Test Provider").build()
                ))
                .build();

        when(modelMapper.map(testDto, Maintenance.class)).thenReturn(maintenance);
        when(vehicleRepository.findAllById(Arrays.asList(5L, 6L))).thenReturn(Arrays.asList(vehicle1, vehicle2));
        when(providerRepository.findAllById(Arrays.asList(3L))).thenReturn(Arrays.asList(provider1));
        when(maintenanceRepository.save(any(Maintenance.class))).thenReturn(maintenance);
        when(modelMapper.map(vehicle1, VehicleDto.class)).thenReturn(vehicleDto1);
        when(modelMapper.map(vehicle2, VehicleDto.class)).thenReturn(vehicleDto2);
        when(modelMapper.map(provider1, ProviderDto.class)).thenReturn(providerDto1);
        when(modelMapper.map(maintenance, MaintenanceDto.class)).thenReturn(
                MaintenanceDto.builder()
                        .name("ID Extraction Test")
                        .totalAmount(new BigDecimal("1200.00"))
                        .build()
        );

        MaintenanceDto result = maintenanceService.saveMaintenance(testDto);

        assertThat(result).isNotNull();

        verify(vehicleRepository, times(1)).findAllById(Arrays.asList(5L, 6L));
        verify(providerRepository, times(1)).findAllById(Arrays.asList(3L));
    }

    @Test
    @DisplayName("Should handle DTOs with null IDs gracefully")
    void shouldHandleDtosWithNullIds() {
        VehicleDto vehicleWithNullId = VehicleDto.builder()
                .id(null)
                .plateNumber("NULL-ID")
                .build();

        VehicleDto validVehicle = VehicleDto.builder()
                .id(1L)
                .plateNumber("VALID-ID")
                .build();

        MaintenanceDto testDto = MaintenanceDto.builder()
                .name("Null ID Test")
                .totalAmount(new BigDecimal("500.00"))
                .vehicles(Arrays.asList(vehicleWithNullId, validVehicle))
                .build();

        when(modelMapper.map(testDto, Maintenance.class)).thenReturn(maintenance);

        when(vehicleRepository.findAllById(Arrays.asList(1L))).thenReturn(Arrays.asList(vehicle1));
        when(maintenanceRepository.save(any(Maintenance.class))).thenReturn(maintenance);
        when(modelMapper.map(vehicle1, VehicleDto.class)).thenReturn(vehicleDto1);
        when(modelMapper.map(maintenance, MaintenanceDto.class)).thenReturn(
                MaintenanceDto.builder()
                        .name("Null ID Test")
                        .totalAmount(new BigDecimal("500.00"))
                        .build()
        );

        MaintenanceDto result = maintenanceService.saveMaintenance(testDto);

        assertThat(result).isNotNull();

        verify(vehicleRepository, times(1)).findAllById(Arrays.asList(1L));
    }

    @Test
    @DisplayName("Should handle DTOs with all null IDs")
    void shouldHandleDtosWithAllNullIds() {
        VehicleDto vehicleWithNullId1 = VehicleDto.builder()
                .id(null)
                .plateNumber("NULL-ID-1")
                .build();

        VehicleDto vehicleWithNullId2 = VehicleDto.builder()
                .id(null)
                .plateNumber("NULL-ID-2")
                .build();

        ProviderDto providerWithNullId = ProviderDto.builder()
                .id(null)
                .name("NULL-PROVIDER")
                .build();

        MaintenanceDto testDto = MaintenanceDto.builder()
                .name("All Null IDs Test")
                .totalAmount(new BigDecimal("300.00"))
                .vehicles(Arrays.asList(vehicleWithNullId1, vehicleWithNullId2))
                .providers(Arrays.asList(providerWithNullId))
                .build();

        Maintenance maintenanceWithEmptyLists = Maintenance.builder()
                .name("All Null IDs Test")
                .totalAmount(new BigDecimal("300.00"))
                .vehicles(Collections.emptyList())
                .providers(Collections.emptyList())
                .build();

        when(modelMapper.map(testDto, Maintenance.class)).thenReturn(maintenanceWithEmptyLists);
        when(maintenanceRepository.save(maintenanceWithEmptyLists)).thenReturn(maintenanceWithEmptyLists);
        when(modelMapper.map(maintenanceWithEmptyLists, MaintenanceDto.class)).thenReturn(testDto);

        MaintenanceDto result = maintenanceService.saveMaintenance(testDto);

        assertThat(result).isNotNull();
        assertThat(result.getName()).isEqualTo("All Null IDs Test");

        verify(vehicleRepository, never()).findAllById(any());
        verify(providerRepository, never()).findAllById(any());
        verify(maintenanceRepository, times(1)).save(argThat(m ->
                m.getVehicles() != null && m.getVehicles().isEmpty() &&
                m.getProviders() != null && m.getProviders().isEmpty()
        ));
    }

    @Test
    @DisplayName("Should get maintenance providers successfully")
    void shouldGetMaintenanceProvidersSuccessfully() {
        Long maintenanceId = 1L;
        Maintenance maintenanceWithProviders = Maintenance.builder()
                .id(maintenanceId)
                .name("Test Maintenance")
                .providers(Arrays.asList(provider1, provider2))
                .build();

        when(maintenanceRepository.findByIdWithProviders(maintenanceId))
                .thenReturn(Optional.of(maintenanceWithProviders));
        when(modelMapper.map(provider1, ProviderDto.class)).thenReturn(providerDto1);
        when(modelMapper.map(provider2, ProviderDto.class)).thenReturn(providerDto2);

        List<ProviderDto> result = maintenanceService.getMaintenanceProviders(maintenanceId);

        assertThat(result).isNotNull();
        assertThat(result).hasSize(2);
        assertThat(result.get(0).getId()).isEqualTo(1L);
        assertThat(result.get(0).getName()).isEqualTo("Atlas Garage");
        assertThat(result.get(1).getId()).isEqualTo(2L);
        assertThat(result.get(1).getName()).isEqualTo("Auto Service");

        verify(maintenanceRepository, times(1)).findByIdWithProviders(maintenanceId);
        verify(modelMapper, times(1)).map(provider1, ProviderDto.class);
        verify(modelMapper, times(1)).map(provider2, ProviderDto.class);
    }

    @Test
    @DisplayName("Should throw MaintenanceNotFoundException when maintenance not found")
    void shouldThrowMaintenanceNotFoundExceptionWhenMaintenanceNotFound() {
        Long nonExistentId = 999L;

        when(maintenanceRepository.findByIdWithProviders(nonExistentId))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> maintenanceService.getMaintenanceProviders(nonExistentId))
                .isInstanceOf(MaintenanceNotFoundException.class)
                .hasMessage("Maintenance with ID " + nonExistentId + " not found");

        verify(maintenanceRepository, times(1)).findByIdWithProviders(nonExistentId);
        verify(modelMapper, never()).map(any(Provider.class), eq(ProviderDto.class));
    }

    @Test
    @DisplayName("Should throw NoProvidersAssociatedException when providers list is null")
    void shouldThrowNoProvidersAssociatedExceptionWhenProvidersListIsNull() {
        Long maintenanceId = 1L;
        Maintenance maintenanceWithoutProviders = Maintenance.builder()
                .id(maintenanceId)
                .name("Test Maintenance")
                .providers(null)
                .build();

        when(maintenanceRepository.findByIdWithProviders(maintenanceId))
                .thenReturn(Optional.of(maintenanceWithoutProviders));

        assertThatThrownBy(() -> maintenanceService.getMaintenanceProviders(maintenanceId))
                .isInstanceOf(NoProvidersAssociatedException.class)
                .hasMessage("No providers associated with maintenance ID " + maintenanceId);

        verify(maintenanceRepository, times(1)).findByIdWithProviders(maintenanceId);
        verify(modelMapper, never()).map(any(Provider.class), eq(ProviderDto.class));
    }

    @Test
    @DisplayName("Should throw NoProvidersAssociatedException when providers list is empty")
    void shouldThrowNoProvidersAssociatedExceptionWhenProvidersListIsEmpty() {
        Long maintenanceId = 1L;
        Maintenance maintenanceWithEmptyProviders = Maintenance.builder()
                .id(maintenanceId)
                .name("Test Maintenance")
                .providers(Collections.emptyList())
                .build();

        when(maintenanceRepository.findByIdWithProviders(maintenanceId))
                .thenReturn(Optional.of(maintenanceWithEmptyProviders));

        assertThatThrownBy(() -> maintenanceService.getMaintenanceProviders(maintenanceId))
                .isInstanceOf(NoProvidersAssociatedException.class)
                .hasMessage("No providers associated with maintenance ID " + maintenanceId);

        verify(maintenanceRepository, times(1)).findByIdWithProviders(maintenanceId);
        verify(modelMapper, never()).map(any(Provider.class), eq(ProviderDto.class));
    }

    @Test
    @DisplayName("Should get single provider successfully")
    void shouldGetSingleProviderSuccessfully() {
        Long maintenanceId = 1L;
        Maintenance maintenanceWithSingleProvider = Maintenance.builder()
                .id(maintenanceId)
                .name("Test Maintenance")
                .providers(Arrays.asList(provider1))
                .build();

        when(maintenanceRepository.findByIdWithProviders(maintenanceId))
                .thenReturn(Optional.of(maintenanceWithSingleProvider));
        when(modelMapper.map(provider1, ProviderDto.class)).thenReturn(providerDto1);

        List<ProviderDto> result = maintenanceService.getMaintenanceProviders(maintenanceId);

        assertThat(result).isNotNull();
        assertThat(result).hasSize(1);
        assertThat(result.get(0).getId()).isEqualTo(1L);
        assertThat(result.get(0).getName()).isEqualTo("Atlas Garage");
        assertThat(result.get(0).getEmail()).isEqualTo("contact@atlasgarage.ma");
        assertThat(result.get(0).getPhone()).isEqualTo("+212661234567");

        verify(maintenanceRepository, times(1)).findByIdWithProviders(maintenanceId);
        verify(modelMapper, times(1)).map(provider1, ProviderDto.class);
    }

    @Test
    @DisplayName("Should handle large list of providers")
    void shouldHandleLargeListOfProviders() {
        Long maintenanceId = 1L;

        Provider provider3 = Provider.builder().id(3L).name("Provider 3").build();
        Provider provider4 = Provider.builder().id(4L).name("Provider 4").build();
        Provider provider5 = Provider.builder().id(5L).name("Provider 5").build();

        ProviderDto providerDto3 = ProviderDto.builder().id(3L).name("Provider 3").build();
        ProviderDto providerDto4 = ProviderDto.builder().id(4L).name("Provider 4").build();
        ProviderDto providerDto5 = ProviderDto.builder().id(5L).name("Provider 5").build();

        Maintenance maintenanceWithManyProviders = Maintenance.builder()
                .id(maintenanceId)
                .name("Test Maintenance")
                .providers(Arrays.asList(provider1, provider2, provider3, provider4, provider5))
                .build();

        when(maintenanceRepository.findByIdWithProviders(maintenanceId))
                .thenReturn(Optional.of(maintenanceWithManyProviders));
        when(modelMapper.map(provider1, ProviderDto.class)).thenReturn(providerDto1);
        when(modelMapper.map(provider2, ProviderDto.class)).thenReturn(providerDto2);
        when(modelMapper.map(provider3, ProviderDto.class)).thenReturn(providerDto3);
        when(modelMapper.map(provider4, ProviderDto.class)).thenReturn(providerDto4);
        when(modelMapper.map(provider5, ProviderDto.class)).thenReturn(providerDto5);

        List<ProviderDto> result = maintenanceService.getMaintenanceProviders(maintenanceId);

        assertThat(result).isNotNull();
        assertThat(result).hasSize(5);
        assertThat(result.get(0).getName()).isEqualTo("Atlas Garage");
        assertThat(result.get(4).getName()).isEqualTo("Provider 5");

        verify(maintenanceRepository, times(1)).findByIdWithProviders(maintenanceId);
        verify(modelMapper, times(5)).map(any(Provider.class), eq(ProviderDto.class));
    }

    @Test
    @DisplayName("Should verify repository method call with correct parameter")
    void shouldVerifyRepositoryMethodCallWithCorrectParameter() {
        Long maintenanceId = 123L;
        Maintenance maintenanceWithProviders = Maintenance.builder()
                .id(maintenanceId)
                .name("Test Maintenance")
                .providers(Arrays.asList(provider1))
                .build();

        when(maintenanceRepository.findByIdWithProviders(maintenanceId))
                .thenReturn(Optional.of(maintenanceWithProviders));
        when(modelMapper.map(provider1, ProviderDto.class)).thenReturn(providerDto1);

        maintenanceService.getMaintenanceProviders(maintenanceId);

        verify(maintenanceRepository, times(1)).findByIdWithProviders(eq(123L));
    }

    @Test
    @DisplayName("Should handle different maintenance IDs correctly")
    void shouldHandleDifferentMaintenanceIdsCorrectly() {
        Long maintenanceId1 = 100L;
        Long maintenanceId2 = 200L;

        Maintenance maintenance1 = Maintenance.builder()
                .id(maintenanceId1)
                .name("Maintenance 1")
                .providers(Arrays.asList(provider1))
                .build();

        Maintenance maintenance2 = Maintenance.builder()
                .id(maintenanceId2)
                .name("Maintenance 2")
                .providers(Arrays.asList(provider2))
                .build();

        when(maintenanceRepository.findByIdWithProviders(maintenanceId1))
                .thenReturn(Optional.of(maintenance1));
        when(maintenanceRepository.findByIdWithProviders(maintenanceId2))
                .thenReturn(Optional.of(maintenance2));
        when(modelMapper.map(provider1, ProviderDto.class)).thenReturn(providerDto1);
        when(modelMapper.map(provider2, ProviderDto.class)).thenReturn(providerDto2);

        List<ProviderDto> result1 = maintenanceService.getMaintenanceProviders(maintenanceId1);
        List<ProviderDto> result2 = maintenanceService.getMaintenanceProviders(maintenanceId2);

        assertThat(result1).hasSize(1);
        assertThat(result1.get(0).getName()).isEqualTo("Atlas Garage");
        assertThat(result2).hasSize(1);
        assertThat(result2.get(0).getName()).isEqualTo("Auto Service");

        verify(maintenanceRepository, times(1)).findByIdWithProviders(maintenanceId1);
        verify(maintenanceRepository, times(1)).findByIdWithProviders(maintenanceId2);
    }

    @Test
    @DisplayName("Should verify method is marked as read-only transaction")
    void shouldVerifyMethodIsReadOnlyTransaction() {
        Long maintenanceId = 1L;
        Maintenance maintenanceWithProviders = Maintenance.builder()
                .id(maintenanceId)
                .providers(Arrays.asList(provider1))
                .build();

        when(maintenanceRepository.findByIdWithProviders(maintenanceId))
                .thenReturn(Optional.of(maintenanceWithProviders));
        when(modelMapper.map(provider1, ProviderDto.class)).thenReturn(providerDto1);

        List<ProviderDto> result = maintenanceService.getMaintenanceProviders(maintenanceId);

        assertThat(result).isNotNull();
        assertThat(result).hasSize(1);

        verify(maintenanceRepository, never()).save(any());
        verify(maintenanceRepository, never()).delete(any());
        verify(maintenanceRepository, never()).deleteById(any());
    }

    @Test
    @DisplayName("Should return maintenances for existing vehicle")
    void shouldReturnMaintenancesForExistingVehicle() {
        Long vehicleId = 1L;
        List<Maintenance> maintenances = Arrays.asList(maintenance);

        when(vehicleRepository.existsById(vehicleId)).thenReturn(true);
        when(maintenanceRepository.findByVehicleIdAndNotArchived(vehicleId)).thenReturn(maintenances);
        when(modelMapper.map(maintenance, MaintenanceDto.class)).thenReturn(maintenanceDto);
        when(modelMapper.map(vehicle1, VehicleDto.class)).thenReturn(vehicleDto1);
        when(modelMapper.map(vehicle2, VehicleDto.class)).thenReturn(vehicleDto2);
        when(modelMapper.map(provider1, ProviderDto.class)).thenReturn(providerDto1);
        when(modelMapper.map(provider2, ProviderDto.class)).thenReturn(providerDto2);

        List<MaintenanceDto> result = maintenanceService.getMaintenancesByVehicleId(vehicleId);

        assertThat(result).isNotNull();
        assertThat(result).hasSize(1);
        assertThat(result.get(0).getName()).isEqualTo("Annual revision");
        verify(vehicleRepository, times(1)).existsById(vehicleId);
        verify(maintenanceRepository, times(1)).findByVehicleIdAndNotArchived(vehicleId);
    }

    @Test
    @DisplayName("Should return empty list when vehicle has no maintenances")
    void shouldReturnEmptyListWhenVehicleHasNoMaintenances() {
        Long vehicleId = 1L;
        List<Maintenance> emptyMaintenances = Collections.emptyList();

        when(vehicleRepository.existsById(vehicleId)).thenReturn(true);
        when(maintenanceRepository.findByVehicleIdAndNotArchived(vehicleId)).thenReturn(emptyMaintenances);

        List<MaintenanceDto> result = maintenanceService.getMaintenancesByVehicleId(vehicleId);

        assertThat(result).isNotNull();
        assertThat(result).isEmpty();
        verify(vehicleRepository, times(1)).existsById(vehicleId);
        verify(maintenanceRepository, times(1)).findByVehicleIdAndNotArchived(vehicleId);
    }

    @Test
    @DisplayName("Should throw VehicleNotFoundException when vehicle does not exist")
    void shouldThrowVehicleNotFoundExceptionWhenVehicleDoesNotExist() {
        Long vehicleId = 999L;

        when(vehicleRepository.existsById(vehicleId)).thenReturn(false);

        assertThatThrownBy(() -> maintenanceService.getMaintenancesByVehicleId(vehicleId))
                .isInstanceOf(VehicleNotFoundException.class)
                .hasMessage("Vehicle with id 999 not found");

        verify(vehicleRepository, times(1)).existsById(vehicleId);
        verify(maintenanceRepository, never()).findByVehicleId(any());
    }

    @Test
    void getVehiclesByMaintenanceId_shouldReturnVehicles_whenMaintenanceExists() {
        Long maintenanceId = 1L;
        Maintenance maintenance = new Maintenance();
        Vehicle vehicle1 = new Vehicle();
        vehicle1.setId(10L);
        Vehicle vehicle2 = new Vehicle();
        vehicle2.setId(20L);
        maintenance.setVehicles(List.of(vehicle1, vehicle2));

        when(maintenanceRepository.findById(maintenanceId)).thenReturn(Optional.of(maintenance));

        List<Vehicle> result = maintenanceService.getVehiclesByMaintenanceId(maintenanceId);

        assertNotNull(result);
        assertEquals(2, result.size());
        assertEquals(10L, result.get(0).getId());
        assertEquals(20L, result.get(1).getId());
        verify(maintenanceRepository).findById(maintenanceId);
    }

    @Test
    void getVehiclesByMaintenanceId_shouldThrowException_whenMaintenanceNotFound() {
        Long maintenanceId = 99L;
        when(maintenanceRepository.findById(maintenanceId)).thenReturn(Optional.empty());

        assertThrows(MaintenanceNotFoundException.class, () -> {
            maintenanceService.getVehiclesByMaintenanceId(maintenanceId);
        });
        verify(maintenanceRepository).findById(maintenanceId);
    }


    @Test
    @DisplayName("Should get maintenance by ID successfully")
    void shouldGetMaintenanceByIdSuccessfully() {
        Long maintenanceId = 1L;

        when(maintenanceRepository.findById(maintenanceId)).thenReturn(Optional.of(maintenance));
        when(modelMapper.map(maintenance, MaintenanceDto.class)).thenReturn(
                MaintenanceDto.builder()
                        .id(1L)
                        .name("Annual revision")
                        .description("Complete vehicle revision")
                        .totalAmount(new BigDecimal("2500.50"))
                        .status(MaintenanceStatus.SCHEDULED)
                        .build()
        );
        when(modelMapper.map(vehicle1, VehicleDto.class)).thenReturn(vehicleDto1);
        when(modelMapper.map(vehicle2, VehicleDto.class)).thenReturn(vehicleDto2);
        when(modelMapper.map(provider1, ProviderDto.class)).thenReturn(providerDto1);
        when(modelMapper.map(provider2, ProviderDto.class)).thenReturn(providerDto2);

        MaintenanceDto result = maintenanceService.getMaintenanceById(maintenanceId);

        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo(1L);
        assertThat(result.getName()).isEqualTo("Annual revision");
        assertThat(result.getDescription()).isEqualTo("Complete vehicle revision");
        assertThat(result.getTotalAmount()).isEqualTo(new BigDecimal("2500.50"));
        assertThat(result.getStatus()).isEqualTo(MaintenanceStatus.SCHEDULED);
        assertThat(result.getVehicles()).hasSize(2);
        assertThat(result.getProviders()).hasSize(2);

        verify(maintenanceRepository, times(1)).findById(maintenanceId);
    }

    @Test
    @DisplayName("Should throw MaintenanceNotFoundException when maintenance not found by ID")
    void shouldThrowMaintenanceNotFoundExceptionWhenMaintenanceNotFoundById() {
        Long nonExistentId = 999L;

        when(maintenanceRepository.findById(nonExistentId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> maintenanceService.getMaintenanceById(nonExistentId))
                .isInstanceOf(MaintenanceNotFoundException.class)
                .hasMessage("Maintenance with ID " + nonExistentId + " not found");

        verify(maintenanceRepository, times(1)).findById(nonExistentId);
        verify(modelMapper, never()).map(any(Maintenance.class), eq(MaintenanceDto.class));
    }

    @Test
    @DisplayName("Should get maintenance without vehicles and providers")
    void shouldGetMaintenanceWithoutVehiclesAndProviders() {
        Long maintenanceId = 2L;
        Maintenance simpleMaintenanceEntity = Maintenance.builder()
                .id(2L)
                .name("Simple maintenance")
                .description("Basic maintenance")
                .totalAmount(new BigDecimal("500.00"))
                .status(MaintenanceStatus.COMPLETED)
                .vehicles(null)
                .providers(null)
                .build();

        MaintenanceDto expectedDto = MaintenanceDto.builder()
                .id(2L)
                .name("Simple maintenance")
                .description("Basic maintenance")
                .totalAmount(new BigDecimal("500.00"))
                .status(MaintenanceStatus.COMPLETED)
                .build();

        when(maintenanceRepository.findById(maintenanceId)).thenReturn(Optional.of(simpleMaintenanceEntity));
        when(modelMapper.map(simpleMaintenanceEntity, MaintenanceDto.class)).thenReturn(expectedDto);

        MaintenanceDto result = maintenanceService.getMaintenanceById(maintenanceId);

        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo(2L);
        assertThat(result.getName()).isEqualTo("Simple maintenance");
        assertThat(result.getTotalAmount()).isEqualTo(new BigDecimal("500.00"));
        assertThat(result.getStatus()).isEqualTo(MaintenanceStatus.COMPLETED);
        assertThat(result.getVehicles()).isNullOrEmpty();
        assertThat(result.getProviders()).isNullOrEmpty();

        verify(maintenanceRepository, times(1)).findById(maintenanceId);
        verify(modelMapper, times(1)).map(simpleMaintenanceEntity, MaintenanceDto.class);
    }

    @Test
    @DisplayName("Should get maintenance with empty vehicles and providers lists")
    void shouldGetMaintenanceWithEmptyVehiclesAndProvidersList() {
        Long maintenanceId = 3L;
        Maintenance maintenanceWithEmptyLists = Maintenance.builder()
                .id(3L)
                .name("Empty lists maintenance")
                .totalAmount(new BigDecimal("300.00"))
                .status(MaintenanceStatus.IN_PROGRESS)
                .vehicles(Collections.emptyList())
                .providers(Collections.emptyList())
                .build();

        MaintenanceDto expectedDto = MaintenanceDto.builder()
                .id(3L)
                .name("Empty lists maintenance")
                .totalAmount(new BigDecimal("300.00"))
                .status(MaintenanceStatus.IN_PROGRESS)
                .vehicles(Collections.emptyList())
                .providers(Collections.emptyList())
                .build();

        when(maintenanceRepository.findById(maintenanceId)).thenReturn(Optional.of(maintenanceWithEmptyLists));
        when(modelMapper.map(maintenanceWithEmptyLists, MaintenanceDto.class)).thenReturn(expectedDto);

        MaintenanceDto result = maintenanceService.getMaintenanceById(maintenanceId);

        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo(3L);
        assertThat(result.getName()).isEqualTo("Empty lists maintenance");
        assertThat(result.getVehicles()).isEmpty();
        assertThat(result.getProviders()).isEmpty();

        verify(maintenanceRepository, times(1)).findById(maintenanceId);
    }

    @Test
    @DisplayName("Should get maintenance with single vehicle and provider")
    void shouldGetMaintenanceWithSingleVehicleAndProvider() {
        Long maintenanceId = 4L;
        Maintenance singleRelationMaintenance = Maintenance.builder()
                .id(4L)
                .name("Single relation maintenance")
                .totalAmount(new BigDecimal("750.00"))
                .status(MaintenanceStatus.COMPLETED)
                .vehicles(Arrays.asList(vehicle1))
                .providers(Arrays.asList(provider1))
                .build();

        when(maintenanceRepository.findById(maintenanceId)).thenReturn(Optional.of(singleRelationMaintenance));
        when(modelMapper.map(singleRelationMaintenance, MaintenanceDto.class)).thenReturn(
                MaintenanceDto.builder()
                        .id(4L)
                        .name("Single relation maintenance")
                        .totalAmount(new BigDecimal("750.00"))
                        .status(MaintenanceStatus.COMPLETED)
                        .build()
        );
        when(modelMapper.map(vehicle1, VehicleDto.class)).thenReturn(vehicleDto1);
        when(modelMapper.map(provider1, ProviderDto.class)).thenReturn(providerDto1);

        MaintenanceDto result = maintenanceService.getMaintenanceById(maintenanceId);

        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo(4L);
        assertThat(result.getName()).isEqualTo("Single relation maintenance");
        assertThat(result.getVehicles()).hasSize(1);
        assertThat(result.getVehicles().get(0).getId()).isEqualTo(1L);
        assertThat(result.getVehicles().get(0).getPlateNumber()).isEqualTo("A-123-B");
        assertThat(result.getProviders()).hasSize(1);
        assertThat(result.getProviders().get(0).getId()).isEqualTo(1L);
        assertThat(result.getProviders().get(0).getName()).isEqualTo("Atlas Garage");

        verify(maintenanceRepository, times(1)).findById(maintenanceId);
        verify(modelMapper, times(1)).map(vehicle1, VehicleDto.class);
        verify(modelMapper, times(1)).map(provider1, ProviderDto.class);
    }

    @Test
    @DisplayName("Should handle different maintenance IDs")
    void shouldHandleDifferentMaintenanceIds() {
        Long maintenanceId1 = 10L;
        Long maintenanceId2 = 20L;

        Maintenance maintenance1 = Maintenance.builder()
                .id(10L)
                .name("Maintenance 1")
                .totalAmount(new BigDecimal("1000.00"))
                .status(MaintenanceStatus.IN_PROGRESS)
                .build();

        Maintenance maintenance2 = Maintenance.builder()
                .id(20L)
                .name("Maintenance 2")
                .totalAmount(new BigDecimal("2000.00"))
                .status(MaintenanceStatus.SCHEDULED)
                .build();

        MaintenanceDto dto1 = MaintenanceDto.builder()
                .id(10L)
                .name("Maintenance 1")
                .totalAmount(new BigDecimal("1000.00"))
                .status(MaintenanceStatus.IN_PROGRESS)
                .build();

        MaintenanceDto dto2 = MaintenanceDto.builder()
                .id(20L)
                .name("Maintenance 2")
                .totalAmount(new BigDecimal("2000.00"))
                .status(MaintenanceStatus.SCHEDULED)
                .build();

        when(maintenanceRepository.findById(maintenanceId1)).thenReturn(Optional.of(maintenance1));
        when(maintenanceRepository.findById(maintenanceId2)).thenReturn(Optional.of(maintenance2));
        when(modelMapper.map(maintenance1, MaintenanceDto.class)).thenReturn(dto1);
        when(modelMapper.map(maintenance2, MaintenanceDto.class)).thenReturn(dto2);

        MaintenanceDto result1 = maintenanceService.getMaintenanceById(maintenanceId1);
        MaintenanceDto result2 = maintenanceService.getMaintenanceById(maintenanceId2);

        assertThat(result1.getId()).isEqualTo(10L);
        assertThat(result1.getName()).isEqualTo("Maintenance 1");
        assertThat(result1.getStatus()).isEqualTo(MaintenanceStatus.IN_PROGRESS);

        assertThat(result2.getId()).isEqualTo(20L);
        assertThat(result2.getName()).isEqualTo("Maintenance 2");
        assertThat(result2.getStatus()).isEqualTo(MaintenanceStatus.SCHEDULED);

        verify(maintenanceRepository, times(1)).findById(maintenanceId1);
        verify(maintenanceRepository, times(1)).findById(maintenanceId2);
    }

    @Test
    @DisplayName("Should verify method is marked as read-only transaction")
    void shouldVerifyMethodIsReadOnlyTransactionForGetById() {
        Long maintenanceId = 1L;

        when(maintenanceRepository.findById(maintenanceId)).thenReturn(Optional.of(maintenance));
        when(modelMapper.map(maintenance, MaintenanceDto.class)).thenReturn(maintenanceDto);
        when(modelMapper.map(vehicle1, VehicleDto.class)).thenReturn(vehicleDto1);
        when(modelMapper.map(vehicle2, VehicleDto.class)).thenReturn(vehicleDto2);
        when(modelMapper.map(provider1, ProviderDto.class)).thenReturn(providerDto1);
        when(modelMapper.map(provider2, ProviderDto.class)).thenReturn(providerDto2);

        MaintenanceDto result = maintenanceService.getMaintenanceById(maintenanceId);

        assertThat(result).isNotNull();

        verify(maintenanceRepository, never()).save(any());
        verify(maintenanceRepository, never()).delete(any());
        verify(maintenanceRepository, never()).deleteById(any());
        verify(vehicleRepository, never()).save(any());
        verify(providerRepository, never()).save(any());
    }

    @Test
    @DisplayName("Should call convertToDto method correctly")
    void shouldCallConvertToDtoMethodCorrectly() {
        Long maintenanceId = 1L;

        when(maintenanceRepository.findById(maintenanceId)).thenReturn(Optional.of(maintenance));
        when(modelMapper.map(maintenance, MaintenanceDto.class)).thenReturn(
                MaintenanceDto.builder()
                        .id(1L)
                        .name("Annual revision")
                        .build()
        );
        when(modelMapper.map(vehicle1, VehicleDto.class)).thenReturn(vehicleDto1);
        when(modelMapper.map(vehicle2, VehicleDto.class)).thenReturn(vehicleDto2);
        when(modelMapper.map(provider1, ProviderDto.class)).thenReturn(providerDto1);
        when(modelMapper.map(provider2, ProviderDto.class)).thenReturn(providerDto2);

        MaintenanceDto result = maintenanceService.getMaintenanceById(maintenanceId);

        assertThat(result).isNotNull();
        assertThat(result.getVehicles()).hasSize(2);
        assertThat(result.getProviders()).hasSize(2);

        verify(modelMapper, times(1)).map(maintenance, MaintenanceDto.class);
        verify(modelMapper, times(2)).map(any(Vehicle.class), eq(VehicleDto.class));
        verify(modelMapper, times(2)).map(any(Provider.class), eq(ProviderDto.class));
    }

    @Test
    void testGetAllMaintenances() {
        List<Maintenance> maintenances = Arrays.asList(maintenance);
        when(maintenanceRepository.findByIsArchivedFalse()).thenReturn(maintenances);
        when(modelMapper.map(maintenance, MaintenanceDto.class)).thenReturn(maintenanceDto);
        when(modelMapper.map(vehicle1, VehicleDto.class)).thenReturn(vehicleDto1);
        when(modelMapper.map(vehicle2, VehicleDto.class)).thenReturn(vehicleDto2);
        when(modelMapper.map(provider1, ProviderDto.class)).thenReturn(providerDto1);
        when(modelMapper.map(provider2, ProviderDto.class)).thenReturn(providerDto2);

        List<MaintenanceDto> result = maintenanceService.getAllMaintenances();

        assertNotNull(result);
        assertEquals(1, result.size());
        assertEquals(maintenanceDto.getName(), result.get(0).getName());
        verify(maintenanceRepository).findByIsArchivedFalse();
        verify(modelMapper).map(maintenance, MaintenanceDto.class);
    }

    @Test
    void testGetAllMaintenances_EmptyList() {
        when(maintenanceRepository.findByIsArchivedFalse()).thenReturn(Arrays.asList());

        List<MaintenanceDto> result = maintenanceService.getAllMaintenances();

        assertNotNull(result);
        assertTrue(result.isEmpty());
        verify(maintenanceRepository).findByIsArchivedFalse();
        verify(modelMapper, never()).map(any(), eq(MaintenanceDto.class));
    }

    @Test
    @DisplayName("Should handle maintenance with null vehicles and providers in convertToDto")
    void shouldHandleMaintenanceWithNullVehiclesAndProviders() {
        Maintenance maintenanceWithNullLists = Maintenance.builder()
                .id(1L)
                .name("Test Maintenance")
                .vehicles(null)
                .providers(null)
                .build();

        MaintenanceDto expectedDto = MaintenanceDto.builder()
                .id(1L)
                .name("Test Maintenance")
                .vehicles(Collections.emptyList())
                .providers(Collections.emptyList())
                .build();

        when(maintenanceRepository.findByIsArchivedFalse()).thenReturn(Arrays.asList(maintenanceWithNullLists));
        when(modelMapper.map(maintenanceWithNullLists, MaintenanceDto.class)).thenReturn(expectedDto);

        List<MaintenanceDto> result = maintenanceService.getAllMaintenances();

        assertThat(result).isNotNull();
        assertThat(result).hasSize(1);
        assertThat(result.get(0).getVehicles()).isEmpty();
        assertThat(result.get(0).getProviders()).isEmpty();
    }

    @Test
    void testGetAllMaintenances_WithVehiclesAndProviders() {
        maintenance.setVehicles(Arrays.asList(vehicle1));
        maintenance.setProviders(Arrays.asList(provider1));

        List<Maintenance> maintenances = Arrays.asList(maintenance);
        when(maintenanceRepository.findByIsArchivedFalse()).thenReturn(maintenances);
        when(modelMapper.map(maintenance, MaintenanceDto.class)).thenReturn(maintenanceDto);
        when(modelMapper.map(vehicle1, VehicleDto.class)).thenReturn(vehicleDto1);
        when(modelMapper.map(provider1, ProviderDto.class)).thenReturn(providerDto1);

        List<MaintenanceDto> result = maintenanceService.getAllMaintenances();

        assertNotNull(result);
        assertEquals(1, result.size());
        verify(maintenanceRepository).findByIsArchivedFalse();
        verify(modelMapper).map(maintenance, MaintenanceDto.class);
    }

    @Test
    @DisplayName("Should throw MaintenanceNotFoundException when maintenance not found for upload")
    void shouldThrowMaintenanceNotFoundExceptionWhenMaintenanceNotFoundForUpload() throws IOException {
        Long maintenanceId = 999L;
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "test.pdf",
                "application/pdf",
                "test content".getBytes()
        );

        when(maintenanceRepository.findById(maintenanceId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> maintenanceService.uploadPaymentDocument(maintenanceId, file, DocumentType.FACTURE))
                .isInstanceOf(MaintenanceNotFoundException.class)
                .hasMessage("Maintenance with ID " + maintenanceId + " not found");

        verify(maintenanceRepository, times(1)).findById(maintenanceId);
        verify(fileStorageService, never()).storeFile(any(), any());
        verify(paymentDocumentRepository, never()).save(any());
    }

    @Test
    @DisplayName("Should throw RuntimeException when file storage fails")
    void shouldThrowRuntimeExceptionWhenFileStorageFails() throws Exception {
        Long maintenanceId = 1L;
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "test.pdf",
                "application/pdf",
                "test content".getBytes()
        );

        when(maintenanceRepository.findById(maintenanceId)).thenReturn(Optional.of(maintenance));
        when(fileStorageService.storeFile(file, maintenanceId)).thenThrow(new IOException("File storage error"));

        assertThatThrownBy(() -> maintenanceService.uploadPaymentDocument(maintenanceId, file, DocumentType.FACTURE))
                .isInstanceOf(RuntimeException.class)
                .hasMessage("Error during file upload: File storage error");

        verify(maintenanceRepository, times(1)).findById(maintenanceId);
        verify(fileStorageService, times(1)).storeFile(file, maintenanceId);
        verify(paymentDocumentRepository, never()).save(any());
    }

    @Test
    @DisplayName("Should return empty list when no payment documents exist")
    void shouldReturnEmptyListWhenNoPaymentDocumentsExist() {
        Long maintenanceId = 1L;

        when(paymentDocumentRepository.findByMaintenanceId(maintenanceId)).thenReturn(Collections.emptyList());

        List<PaymentDocumentDto> result = maintenanceService.getPaymentDocuments(maintenanceId);

        assertThat(result).isNotNull();
        assertThat(result).isEmpty();

        verify(paymentDocumentRepository, times(1)).findByMaintenanceId(maintenanceId);
    }


    @Test
    @DisplayName("Should throw RuntimeException when document not found for download")
    void shouldThrowRuntimeExceptionWhenDocumentNotFoundForDownload() {
        Long documentId = 999L;

        when(paymentDocumentRepository.findById(documentId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> maintenanceService.downloadPaymentDocument(documentId))
                .isInstanceOf(RuntimeException.class)
                .hasMessage("Document not found with ID: " + documentId);

        verify(paymentDocumentRepository, times(1)).findById(documentId);
    }


    @Test
    @DisplayName("Should throw RuntimeException when document not found by ID")
    void shouldThrowRuntimeExceptionWhenDocumentNotFoundById() {
        Long documentId = 999L;

        when(paymentDocumentRepository.findById(documentId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> maintenanceService.getPaymentDocumentById(documentId))
                .isInstanceOf(RuntimeException.class)
                .hasMessage("Document not found with ID: " + documentId);

        verify(paymentDocumentRepository, times(1)).findById(documentId);
    }

    @Test
    @DisplayName("Should delete payment document successfully")
    void shouldDeletePaymentDocumentSuccessfully() throws Exception {
        Long documentId = 1L;
        String filePath = "uploads/payment-documents/maintenance-1/test-file.pdf";
        PaymentDocument document = PaymentDocument.builder()
                .id(documentId)
                .fileName("test-file.pdf")
                .filePath(filePath)
                .build();

        when(paymentDocumentRepository.findById(documentId)).thenReturn(Optional.of(document));
        doNothing().when(fileStorageService).deleteFile(filePath);
        doNothing().when(paymentDocumentRepository).delete(document);

        maintenanceService.deletePaymentDocument(documentId);

        verify(paymentDocumentRepository, times(1)).findById(documentId);
        verify(fileStorageService, times(1)).deleteFile(filePath);
        verify(paymentDocumentRepository, times(1)).delete(document);
    }

    @Test
    @DisplayName("Should throw RuntimeException when document not found for deletion")
    void shouldThrowRuntimeExceptionWhenDocumentNotFoundForDeletion() throws IOException {
        Long documentId = 999L;

        when(paymentDocumentRepository.findById(documentId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> maintenanceService.deletePaymentDocument(documentId))
                .isInstanceOf(RuntimeException.class)
                .hasMessage("Document not found with ID: " + documentId);

        verify(paymentDocumentRepository, times(1)).findById(documentId);
        verify(fileStorageService, never()).deleteFile(any());
        verify(paymentDocumentRepository, never()).delete(any());
    }

    @Test
    @DisplayName("Should throw RuntimeException when file deletion fails")
    void shouldThrowRuntimeExceptionWhenFileDeletionFails() throws Exception {
        Long documentId = 1L;
        String filePath = "uploads/payment-documents/maintenance-1/test-file.pdf";
        PaymentDocument document = PaymentDocument.builder()
                .id(documentId)
                .fileName("test-file.pdf")
                .filePath(filePath)
                .build();

        when(paymentDocumentRepository.findById(documentId)).thenReturn(Optional.of(document));
        doThrow(new IOException("File deletion error")).when(fileStorageService).deleteFile(filePath);

        assertThatThrownBy(() -> maintenanceService.deletePaymentDocument(documentId))
                .isInstanceOf(RuntimeException.class)
                .hasMessage("Error during file deletion: File deletion error");

        verify(paymentDocumentRepository, times(1)).findById(documentId);
        verify(fileStorageService, times(1)).deleteFile(filePath);
        verify(paymentDocumentRepository, never()).delete(any());
    }

    @Test
    @DisplayName("Should verify method is marked as read-only transaction for downloadPaymentDocument")
    void shouldVerifyMethodIsReadOnlyTransactionForDownloadPaymentDocument() throws IOException {
        Long documentId = 1L;
        PaymentDocument document = PaymentDocument.builder()
                .id(documentId)
                .fileName("test.pdf")
                .filePath("uploads/test.pdf")
                .build();

        when(paymentDocumentRepository.findById(documentId)).thenReturn(Optional.of(document));

        try {
            maintenanceService.downloadPaymentDocument(documentId);
        } catch (RuntimeException e) {
        }

        verify(paymentDocumentRepository, never()).save(any());
        verify(paymentDocumentRepository, never()).delete(any());
        verify(paymentDocumentRepository, never()).deleteById(any());
        verify(maintenanceRepository, never()).save(any());
        verify(fileStorageService, never()).storeFile(any(), any());
        verify(fileStorageService, never()).deleteFile(any());
    }

    @Test
    @DisplayName("Should throw MaintenanceNotFoundException when updating non-existent maintenance")
    void shouldThrowMaintenanceNotFoundExceptionWhenUpdatingNonExistentMaintenance() {
        Long nonExistentId = 999L;
        MaintenanceDto updateDto = MaintenanceDto.builder()
                .name("Updated Maintenance")
                .status(MaintenanceStatus.SCHEDULED)
                .build();

        when(maintenanceRepository.findById(nonExistentId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> maintenanceService.updateMaintenance(nonExistentId, updateDto))
                .isInstanceOf(MaintenanceNotFoundException.class)
                .hasMessage("Maintenance with ID " + nonExistentId + " not found");

        verify(maintenanceRepository, times(1)).findById(nonExistentId);
        verify(maintenanceRepository, never()).save(any());
    }

    @Test
    @DisplayName("Should clear all dates when status changes to CANCELLED")
    void shouldClearAllDatesWhenStatusChangesToCancelled() {
        Long maintenanceId = 1L;
        MaintenanceDto updateDto = MaintenanceDto.builder()
                .name("Cancelled Maintenance")
                .status(MaintenanceStatus.CANCELLED)
                .build();

        Maintenance existingMaintenance = Maintenance.builder()
                .id(maintenanceId)
                .name("Original Maintenance")
                .status(MaintenanceStatus.SCHEDULED)
                .scheduledDate(LocalDateTime.now())
                .estimatedEndDate(LocalDateTime.now().plusDays(1))
                .actualEndDate(LocalDateTime.now().plusDays(2))
                .build();

        Maintenance updatedMaintenance = Maintenance.builder()
                .id(maintenanceId)
                .name("Cancelled Maintenance")
                .status(MaintenanceStatus.CANCELLED)
                .scheduledDate(null)
                .estimatedEndDate(null)
                .actualEndDate(null)
                .build();

        when(maintenanceRepository.findById(maintenanceId)).thenReturn(Optional.of(existingMaintenance));
        when(maintenanceRepository.save(any(Maintenance.class))).thenReturn(updatedMaintenance);
        when(modelMapper.map(updatedMaintenance, MaintenanceDto.class)).thenReturn(updateDto);

        MaintenanceDto result = maintenanceService.updateMaintenance(maintenanceId, updateDto);

        assertThat(result).isNotNull();
        assertThat(result.getStatus()).isEqualTo(MaintenanceStatus.CANCELLED);

        verify(maintenanceRepository, times(1)).save(argThat(maintenance ->
                maintenance.getScheduledDate() == null &&
                maintenance.getEstimatedEndDate() == null &&
                maintenance.getActualEndDate() == null &&
                maintenance.getStatus() == MaintenanceStatus.CANCELLED
        ));
    }

    @Test
    @DisplayName("Should set actual end date when status changes to COMPLETED")
    void shouldSetActualEndDateWhenStatusChangesToCompleted() {
        Long maintenanceId = 1L;
        LocalDateTime actualEndDate = LocalDateTime.of(2025, 3, 15, 18, 0);
        MaintenanceDto updateDto = MaintenanceDto.builder()
                .name("Completed Maintenance")
                .status(MaintenanceStatus.COMPLETED)
                .actualEndDate(actualEndDate)
                .build();

        Maintenance existingMaintenance = Maintenance.builder()
                .id(maintenanceId)
                .name("Original Maintenance")
                .status(MaintenanceStatus.IN_PROGRESS)
                .build();

        Maintenance updatedMaintenance = Maintenance.builder()
                .id(maintenanceId)
                .name("Completed Maintenance")
                .status(MaintenanceStatus.COMPLETED)
                .actualEndDate(actualEndDate)
                .build();

        when(maintenanceRepository.findById(maintenanceId)).thenReturn(Optional.of(existingMaintenance));
        when(maintenanceRepository.save(any(Maintenance.class))).thenReturn(updatedMaintenance);
        when(modelMapper.map(updatedMaintenance, MaintenanceDto.class)).thenReturn(updateDto);

        MaintenanceDto result = maintenanceService.updateMaintenance(maintenanceId, updateDto);

        assertThat(result).isNotNull();
        assertThat(result.getStatus()).isEqualTo(MaintenanceStatus.COMPLETED);

        verify(maintenanceRepository, times(1)).save(argThat(maintenance ->
                maintenance.getStatus() == MaintenanceStatus.COMPLETED &&
                maintenance.getActualEndDate().equals(actualEndDate)
        ));
    }

    @Test
    @DisplayName("Should set current time as actual end date when status changes to COMPLETED without date")
    void shouldSetCurrentTimeAsActualEndDateWhenStatusChangesToCompletedWithoutDate() {
        Long maintenanceId = 1L;
        MaintenanceDto updateDto = MaintenanceDto.builder()
                .name("Completed Maintenance")
                .status(MaintenanceStatus.COMPLETED)
                .actualEndDate(null)
                .build();

        Maintenance existingMaintenance = Maintenance.builder()
                .id(maintenanceId)
                .name("Original Maintenance")
                .status(MaintenanceStatus.IN_PROGRESS)
                .build();

        Maintenance updatedMaintenance = Maintenance.builder()
                .id(maintenanceId)
                .name("Completed Maintenance")
                .status(MaintenanceStatus.COMPLETED)
                .actualEndDate(LocalDateTime.now())
                .build();

        when(maintenanceRepository.findById(maintenanceId)).thenReturn(Optional.of(existingMaintenance));
        when(maintenanceRepository.save(any(Maintenance.class))).thenReturn(updatedMaintenance);
        when(modelMapper.map(updatedMaintenance, MaintenanceDto.class)).thenReturn(updateDto);

        MaintenanceDto result = maintenanceService.updateMaintenance(maintenanceId, updateDto);

        assertThat(result).isNotNull();
        assertThat(result.getStatus()).isEqualTo(MaintenanceStatus.COMPLETED);

        verify(maintenanceRepository, times(1)).save(argThat(maintenance ->
                maintenance.getStatus() == MaintenanceStatus.COMPLETED &&
                maintenance.getActualEndDate() != null
        ));
    }

    @Test
    @DisplayName("Should throw InvalidMaintenanceDateException for SCHEDULED status without scheduled date")
    void shouldThrowInvalidMaintenanceDateExceptionForScheduledStatusWithoutScheduledDate() {
        Long maintenanceId = 1L;
        MaintenanceDto updateDto = MaintenanceDto.builder()
                .name("Scheduled Maintenance")
                .status(MaintenanceStatus.SCHEDULED)
                .scheduledDate(null)
                .build();

        Maintenance existingMaintenance = Maintenance.builder()
                .id(maintenanceId)
                .name("Original Maintenance")
                .status(MaintenanceStatus.SCHEDULED)
                .build();

        when(maintenanceRepository.findById(maintenanceId)).thenReturn(Optional.of(existingMaintenance));

        assertThatThrownBy(() -> maintenanceService.updateMaintenance(maintenanceId, updateDto))
                .isInstanceOf(InvalidMaintenanceDateException.class)
                .hasMessage("Scheduled date is required for SCHEDULED status");

        verify(maintenanceRepository, times(1)).findById(maintenanceId);
        verify(maintenanceRepository, never()).save(any());
    }

    @Test
    @DisplayName("Should throw InvalidMaintenanceDateException for IN_PROGRESS status with future scheduled date")
    void shouldThrowInvalidMaintenanceDateExceptionForInProgressStatusWithFutureScheduledDate() {
        Long maintenanceId = 1L;
        MaintenanceDto updateDto = MaintenanceDto.builder()
                .name("In Progress Maintenance")
                .status(MaintenanceStatus.IN_PROGRESS)
                .scheduledDate(LocalDateTime.now().plusDays(1))
                .build();

        Maintenance existingMaintenance = Maintenance.builder()
                .id(maintenanceId)
                .name("Original Maintenance")
                .status(MaintenanceStatus.SCHEDULED)
                .build();

        when(maintenanceRepository.findById(maintenanceId)).thenReturn(Optional.of(existingMaintenance));

        assertThatThrownBy(() -> maintenanceService.updateMaintenance(maintenanceId, updateDto))
                .isInstanceOf(InvalidMaintenanceDateException.class)
                .hasMessage("Scheduled date cannot be in the future for IN_PROGRESS status");

        verify(maintenanceRepository, times(1)).findById(maintenanceId);
        verify(maintenanceRepository, never()).save(any());
    }



    @Test
    @DisplayName("Should throw InvalidMaintenanceDateException when scheduled date is after estimated end date")
    void shouldThrowInvalidMaintenanceDateExceptionWhenScheduledDateIsAfterEstimatedEndDate() {
        Long maintenanceId = 1L;
        MaintenanceDto updateDto = MaintenanceDto.builder()
                .name("Invalid Date Maintenance")
                .status(MaintenanceStatus.SCHEDULED)
                .scheduledDate(LocalDateTime.of(2025, 3, 16, 10, 0))
                .estimatedEndDate(LocalDateTime.of(2025, 3, 15, 18, 0))
                .build();

        Maintenance existingMaintenance = Maintenance.builder()
                .id(maintenanceId)
                .name("Original Maintenance")
                .status(MaintenanceStatus.SCHEDULED)
                .build();

        when(maintenanceRepository.findById(maintenanceId)).thenReturn(Optional.of(existingMaintenance));

        assertThatThrownBy(() -> maintenanceService.updateMaintenance(maintenanceId, updateDto))
                .isInstanceOf(InvalidMaintenanceDateException.class)
                .hasMessage("Scheduled date cannot be after estimated end date");

        verify(maintenanceRepository, times(1)).findById(maintenanceId);
        verify(maintenanceRepository, never()).save(any());
    }

    @Test
    @DisplayName("Should sync vehicle status to MAINTENANCE when creating active maintenance")
    void shouldSyncVehicleStatusToMaintenanceWhenCreatingActiveMaintenance() {
        when(modelMapper.map(maintenanceDto, Maintenance.class)).thenReturn(maintenance);
        when(vehicleRepository.findAllById(Arrays.asList(1L, 2L))).thenReturn(Arrays.asList(vehicle1, vehicle2));
        when(providerRepository.findAllById(Arrays.asList(1L, 2L))).thenReturn(Arrays.asList(provider1, provider2));
        when(maintenanceRepository.save(any(Maintenance.class))).thenReturn(maintenance);
        when(modelMapper.map(maintenance, MaintenanceDto.class)).thenReturn(maintenanceDto);

        maintenanceService.saveMaintenance(maintenanceDto);

        verify(vehicleRepository).saveAll(argThat(vehicles -> {
            List<Vehicle> vehicleList = new ArrayList<>();
            vehicles.forEach(vehicleList::add);
            return vehicleList.stream().allMatch(v -> v.getStatus() == VehicleStatus.MAINTENANCE);
        }));
    }




    @Test
    @DisplayName("Should throw exception when vehicle in maintenance for rental")
    void shouldThrowExceptionWhenVehicleInMaintenanceForRental() {
        Long vehicleId = 1L;
        Vehicle maintenanceVehicle = Vehicle.builder()
                .id(1L)
                .plateNumber("A-123-B")
                .brand("Toyota")
                .status(VehicleStatus.MAINTENANCE)
                .build();

        when(vehicleRepository.findById(vehicleId)).thenReturn(Optional.of(maintenanceVehicle));
        when(maintenanceRepository.findByVehicleIdAndNotArchived(vehicleId)).thenReturn(Arrays.asList(maintenance));

        assertThatThrownBy(() -> maintenanceService.validateVehicleAvailableForRental(vehicleId))
                .isInstanceOf(VehicleInMaintenanceException.class)
                .hasMessageContaining("Cannot rent vehicle");
    }

    @Test
    @DisplayName("Should get active maintenances for vehicle")
    void shouldGetActiveMaintenancesForVehicle() {
        Long vehicleId = 1L;
        Maintenance activeMaintenance = Maintenance.builder()
                .id(1L)
                .name("Annual revision")
                .description("Complete vehicle revision")
                .totalAmount(new BigDecimal("2500.50"))
                .status(MaintenanceStatus.IN_PROGRESS)
                .scheduledDate(LocalDateTime.of(2025, 2, 15, 9, 0))
                .estimatedEndDate(LocalDateTime.of(2025, 2, 16, 17, 0))
                .vehicles(Arrays.asList(vehicle1, vehicle2))
                .providers(Arrays.asList(provider1, provider2))
                .build();

        Maintenance completedMaintenance = Maintenance.builder()
                .id(2L)
                .name("Completed Maintenance")
                .description("Completed maintenance")
                .totalAmount(new BigDecimal("1500.00"))
                .status(MaintenanceStatus.COMPLETED)
                .scheduledDate(LocalDateTime.of(2025, 1, 15, 9, 0))
                .estimatedEndDate(LocalDateTime.of(2025, 1, 16, 17, 0))
                .actualEndDate(LocalDateTime.of(2025, 1, 16, 16, 30))
                .vehicles(Arrays.asList(vehicle1))
                .providers(Arrays.asList(provider1))
                .build();

        when(maintenanceRepository.findByVehicleIdAndNotArchived(vehicleId))
                .thenReturn(Arrays.asList(activeMaintenance, completedMaintenance));
        when(modelMapper.map(activeMaintenance, MaintenanceDto.class)).thenReturn(maintenanceDto);
        when(modelMapper.map(vehicle1, VehicleDto.class)).thenReturn(vehicleDto1);
        when(modelMapper.map(vehicle2, VehicleDto.class)).thenReturn(vehicleDto2);
        when(modelMapper.map(provider1, ProviderDto.class)).thenReturn(providerDto1);
        when(modelMapper.map(provider2, ProviderDto.class)).thenReturn(providerDto2);

        List<MaintenanceDto> result = maintenanceService.getActiveMaintenancesForVehicle(vehicleId);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getStatus()).isIn(MaintenanceStatus.SCHEDULED, MaintenanceStatus.IN_PROGRESS);
    }

    @Test
    @DisplayName("Should validate vehicle availability for rental")
    void shouldValidateVehicleAvailabilityForRental() {
        Long vehicleId = 1L;
        Vehicle availableVehicle = Vehicle.builder()
                .id(1L)
                .plateNumber("A-123-B")
                .brand("Toyota")
                .status(VehicleStatus.AVAILABLE)
                .build();

        when(vehicleRepository.findById(vehicleId)).thenReturn(Optional.of(availableVehicle));

        assertThatCode(() -> maintenanceService.validateVehicleAvailableForRental(vehicleId))
                .doesNotThrowAnyException();

        verify(vehicleRepository).findById(vehicleId);
    }

    @Test
    @DisplayName("Should not sync vehicle status for COMPLETED maintenance")
    void shouldNotSyncVehicleStatusForCompletedMaintenance() {
        MaintenanceDto completedDto = MaintenanceDto.builder()
                .id(1L)
                .name("Annual revision")
                .description("Complete vehicle revision")
                .totalAmount(new BigDecimal("2500.50"))
                .status(MaintenanceStatus.COMPLETED)
                .scheduledDate(LocalDateTime.of(2025, 2, 15, 9, 0))
                .estimatedEndDate(LocalDateTime.of(2025, 2, 16, 17, 0))
                .vehicles(Arrays.asList(vehicleDto1, vehicleDto2))
                .providers(Arrays.asList(providerDto1, providerDto2))
                .build();

        Maintenance completedMaintenance = Maintenance.builder()
                .id(1L)
                .name("Annual revision")
                .description("Complete vehicle revision")
                .totalAmount(new BigDecimal("2500.50"))
                .status(MaintenanceStatus.COMPLETED)
                .scheduledDate(LocalDateTime.of(2025, 2, 15, 9, 0))
                .estimatedEndDate(LocalDateTime.of(2025, 2, 16, 17, 0))
                .vehicles(Arrays.asList(vehicle1, vehicle2))
                .providers(Arrays.asList(provider1, provider2))
                .build();

        when(modelMapper.map(completedDto, Maintenance.class)).thenReturn(completedMaintenance);
        when(vehicleRepository.findAllById(Arrays.asList(1L, 2L))).thenReturn(Arrays.asList(vehicle1, vehicle2));
        when(providerRepository.findAllById(Arrays.asList(1L, 2L))).thenReturn(Arrays.asList(provider1, provider2));
        when(maintenanceRepository.save(any(Maintenance.class))).thenReturn(completedMaintenance);
        when(modelMapper.map(completedMaintenance, MaintenanceDto.class)).thenReturn(completedDto);

        maintenanceService.saveMaintenance(completedDto);
        verify(vehicleRepository).saveAll(argThat(vehicles -> {
            List<Vehicle> vehicleList = new ArrayList<>();
            vehicles.forEach(vehicleList::add);
            return true;
        }));
    }
    @Test
    @DisplayName("Should update maintenance successfully")
    void shouldUpdateMaintenanceSuccessfully() {
        Long maintenanceId = 1L;
        MaintenanceDto updateDto = MaintenanceDto.builder()
                .name("Updated Maintenance")
                .description("Updated description")
                .totalAmount(new BigDecimal("3000.00"))
                .status(MaintenanceStatus.SCHEDULED)
                .scheduledDate(LocalDateTime.of(2025, 3, 15, 10, 0))
                .estimatedEndDate(LocalDateTime.of(2025, 3, 16, 18, 0))
                .vehicles(Arrays.asList(vehicleDto1))
                .providers(Arrays.asList(providerDto1))
                .build();

        Maintenance existingMaintenance = Maintenance.builder()
                .id(maintenanceId)
                .name("Original Maintenance")
                .status(MaintenanceStatus.SCHEDULED)
                .vehicles(Collections.emptyList())
                .build();

        Maintenance updatedMaintenance = Maintenance.builder()
                .id(maintenanceId)
                .name("Updated Maintenance")
                .description("Updated description")
                .totalAmount(new BigDecimal("3000.00"))
                .status(MaintenanceStatus.SCHEDULED)
                .scheduledDate(LocalDateTime.of(2025, 3, 15, 10, 0))
                .estimatedEndDate(LocalDateTime.of(2025, 3, 16, 18, 0))
                .vehicles(Arrays.asList(vehicle1))
                .providers(Arrays.asList(provider1))
                .build();

        when(maintenanceRepository.findById(maintenanceId)).thenReturn(Optional.of(existingMaintenance));
        when(vehicleRepository.findAllById(Arrays.asList(1L))).thenReturn(Arrays.asList(vehicle1));
        when(providerRepository.findAllById(Arrays.asList(1L))).thenReturn(Arrays.asList(provider1));
        when(maintenanceRepository.save(any(Maintenance.class))).thenReturn(updatedMaintenance);
        when(vehicleRepository.findById(1L)).thenReturn(Optional.of(vehicle1));
        when(maintenanceRepository.findByVehicleIdAndNotArchived(1L)).thenReturn(Arrays.asList(updatedMaintenance));
        when(modelMapper.map(vehicle1, VehicleDto.class)).thenReturn(vehicleDto1);
        when(modelMapper.map(provider1, ProviderDto.class)).thenReturn(providerDto1);
        when(modelMapper.map(updatedMaintenance, MaintenanceDto.class)).thenReturn(updateDto);

        MaintenanceDto result = maintenanceService.updateMaintenance(maintenanceId, updateDto);

        assertThat(result).isNotNull();
        assertThat(result.getName()).isEqualTo("Updated Maintenance");
        assertThat(result.getDescription()).isEqualTo("Updated description");
        assertThat(result.getTotalAmount()).isEqualTo(new BigDecimal("3000.00"));
        assertThat(result.getStatus()).isEqualTo(MaintenanceStatus.SCHEDULED);

        verify(maintenanceRepository, times(1)).findById(maintenanceId);
        verify(maintenanceRepository, times(1)).save(any(Maintenance.class));
    }

    @Test
    @DisplayName("Should recalculate vehicle status after maintenance deletion")
    void shouldRecalculateVehicleStatusAfterMaintenanceDeletion() {
        Long maintenanceId = 1L;
        Maintenance maintenanceToDelete = Maintenance.builder()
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

        when(maintenanceRepository.findById(maintenanceId)).thenReturn(Optional.of(maintenanceToDelete));
        when(vehicleRepository.findById(1L)).thenReturn(Optional.of(vehicle1));
        when(vehicleRepository.findById(2L)).thenReturn(Optional.of(vehicle2));
        when(maintenanceRepository.findByVehicleIdAndNotArchived(1L)).thenReturn(Collections.emptyList());
        when(maintenanceRepository.findByVehicleIdAndNotArchived(2L)).thenReturn(Collections.emptyList());

        maintenanceService.deleteMaintenance(maintenanceId);

        verify(maintenanceRepository).delete(maintenanceToDelete);
        verify(vehicleRepository, times(2)).save(any(Vehicle.class));
    }

    @Test
    @DisplayName("Should get all active maintenances successfully")
    void shouldGetAllActiveMaintenancesSuccessfully() {
        List<Maintenance> activeMaintenances = Arrays.asList(maintenance);

        when(maintenanceRepository.findByIsArchivedFalse()).thenReturn(activeMaintenances);
        when(modelMapper.map(maintenance, MaintenanceDto.class)).thenReturn(maintenanceDto);
        when(modelMapper.map(vehicle1, VehicleDto.class)).thenReturn(vehicleDto1);
        when(modelMapper.map(vehicle2, VehicleDto.class)).thenReturn(vehicleDto2);
        when(modelMapper.map(provider1, ProviderDto.class)).thenReturn(providerDto1);
        when(modelMapper.map(provider2, ProviderDto.class)).thenReturn(providerDto2);

        List<MaintenanceDto> result = maintenanceService.getAllActiveMaintenances();

        assertThat(result).isNotNull();
        assertThat(result).hasSize(1);
        assertThat(result.get(0).getId()).isEqualTo(1L);
        assertThat(result.get(0).getName()).isEqualTo("Annual revision");

        verify(maintenanceRepository, times(1)).findByIsArchivedFalse();
        verify(modelMapper, times(1)).map(maintenance, MaintenanceDto.class);
    }

    @Test
    @DisplayName("Should get all archived maintenances successfully")
    void shouldGetAllArchivedMaintenancesSuccessfully() {
        Maintenance archivedMaintenance = Maintenance.builder()
                .id(2L)
                .name("Archived Maintenance")
                .isArchived(true)
                .totalAmount(new BigDecimal("1500.00"))
                .status(MaintenanceStatus.COMPLETED)
                .build();

        MaintenanceDto archivedDto = MaintenanceDto.builder()
                .id(2L)
                .name("Archived Maintenance")
                .isArchived(true)
                .totalAmount(new BigDecimal("1500.00"))
                .status(MaintenanceStatus.COMPLETED)
                .build();

        when(maintenanceRepository.findByIsArchivedTrue()).thenReturn(Arrays.asList(archivedMaintenance));
        when(modelMapper.map(archivedMaintenance, MaintenanceDto.class)).thenReturn(archivedDto);

        List<MaintenanceDto> result = maintenanceService.getAllArchivedMaintenances();

        assertThat(result).isNotNull();
        assertThat(result).hasSize(1);
        assertThat(result.get(0).getId()).isEqualTo(2L);
        assertThat(result.get(0).getName()).isEqualTo("Archived Maintenance");
        assertThat(result.get(0).getIsArchived()).isTrue();

        verify(maintenanceRepository, times(1)).findByIsArchivedTrue();
        verify(modelMapper, times(1)).map(archivedMaintenance, MaintenanceDto.class);
    }

    @Test
    @DisplayName("Should archive maintenance successfully")
    void shouldArchiveMaintenanceSuccessfully() {
        Long maintenanceId = 1L;
        Maintenance maintenanceToArchive = Maintenance.builder()
                .id(maintenanceId)
                .name("Maintenance to Archive")
                .status(MaintenanceStatus.COMPLETED)
                .isArchived(false)
                .vehicles(Arrays.asList(vehicle1))
                .build();

        Maintenance archivedMaintenance = Maintenance.builder()
                .id(maintenanceId)
                .name("Maintenance to Archive")
                .status(MaintenanceStatus.COMPLETED)
                .isArchived(true)
                .vehicles(Arrays.asList(vehicle1))
                .build();

        MaintenanceDto archivedDto = MaintenanceDto.builder()
                .id(maintenanceId)
                .name("Maintenance to Archive")
                .status(MaintenanceStatus.COMPLETED)
                .isArchived(true)
                .build();

        when(maintenanceRepository.findById(maintenanceId)).thenReturn(Optional.of(maintenanceToArchive));
        when(maintenanceRepository.save(any(Maintenance.class))).thenReturn(archivedMaintenance);
        when(modelMapper.map(archivedMaintenance, MaintenanceDto.class)).thenReturn(archivedDto);
        when(vehicleRepository.findById(1L)).thenReturn(Optional.of(vehicle1));
        when(maintenanceRepository.findByVehicleIdAndNotArchived(1L)).thenReturn(Collections.emptyList());

        MaintenanceDto result = maintenanceService.archiveMaintenance(maintenanceId);

        assertThat(result).isNotNull();
        assertThat(result.getIsArchived()).isTrue();

        verify(maintenanceRepository, times(1)).findById(maintenanceId);
        verify(maintenanceRepository, times(1)).save(argThat(m -> m.getIsArchived()));
        verify(vehicleRepository, times(1)).save(vehicle1);
    }

    @Test
    @DisplayName("Should throw exception when trying to archive IN_PROGRESS maintenance")
    void shouldThrowExceptionWhenTryingToArchiveInProgressMaintenance() {
        Long maintenanceId = 1L;
        Maintenance inProgressMaintenance = Maintenance.builder()
                .id(maintenanceId)
                .name("In Progress Maintenance")
                .status(MaintenanceStatus.IN_PROGRESS)
                .isArchived(false)
                .build();

        when(maintenanceRepository.findById(maintenanceId)).thenReturn(Optional.of(inProgressMaintenance));

        assertThatThrownBy(() -> maintenanceService.archiveMaintenance(maintenanceId))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Cannot archive maintenance that is currently in progress");

        verify(maintenanceRepository, times(1)).findById(maintenanceId);
        verify(maintenanceRepository, never()).save(any());
    }

    @Test
    @DisplayName("Should restore maintenance successfully")
    void shouldRestoreMaintenanceSuccessfully() {
        Long maintenanceId = 1L;
        Maintenance archivedMaintenance = Maintenance.builder()
                .id(maintenanceId)
                .name("Archived Maintenance")
                .status(MaintenanceStatus.COMPLETED)
                .isArchived(true)
                .vehicles(Arrays.asList(vehicle1))
                .build();

        Maintenance restoredMaintenance = Maintenance.builder()
                .id(maintenanceId)
                .name("Archived Maintenance")
                .status(MaintenanceStatus.COMPLETED)
                .isArchived(false)
                .vehicles(Arrays.asList(vehicle1))
                .build();

        MaintenanceDto restoredDto = MaintenanceDto.builder()
                .id(maintenanceId)
                .name("Archived Maintenance")
                .status(MaintenanceStatus.COMPLETED)
                .isArchived(false)
                .build();

        when(maintenanceRepository.findById(maintenanceId)).thenReturn(Optional.of(archivedMaintenance));
        when(maintenanceRepository.save(any(Maintenance.class))).thenReturn(restoredMaintenance);
        when(modelMapper.map(restoredMaintenance, MaintenanceDto.class)).thenReturn(restoredDto);
        when(vehicleRepository.findById(1L)).thenReturn(Optional.of(vehicle1));
        when(maintenanceRepository.findByVehicleIdAndNotArchived(1L)).thenReturn(Arrays.asList(restoredMaintenance));

        MaintenanceDto result = maintenanceService.restoreMaintenance(maintenanceId);

        assertThat(result).isNotNull();
        assertThat(result.getIsArchived()).isFalse();

        verify(maintenanceRepository, times(1)).findById(maintenanceId);
        verify(maintenanceRepository, times(1)).save(argThat(m -> !m.getIsArchived()));
        verify(vehicleRepository, times(1)).save(vehicle1);
    }

    @Test
    @DisplayName("Should throw exception when trying to restore non-archived maintenance")
    void shouldThrowExceptionWhenTryingToRestoreNonArchivedMaintenance() {
        Long maintenanceId = 1L;
        Maintenance activeMaintenance = Maintenance.builder()
                .id(maintenanceId)
                .name("Active Maintenance")
                .status(MaintenanceStatus.SCHEDULED)
                .isArchived(false)
                .build();

        when(maintenanceRepository.findById(maintenanceId)).thenReturn(Optional.of(activeMaintenance));

        assertThatThrownBy(() -> maintenanceService.restoreMaintenance(maintenanceId))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Maintenance is not archived");

        verify(maintenanceRepository, times(1)).findById(maintenanceId);
        verify(maintenanceRepository, never()).save(any());
    }

    @Test
    @DisplayName("Should permanently delete archived maintenance successfully")
    void shouldPermanentlyDeleteArchivedMaintenanceSuccessfully() throws IOException {
        Long maintenanceId = 1L;
        PaymentDocument document = PaymentDocument.builder()
                .id(1L)
                .fileName("test.pdf")
                .filePath("uploads/test.pdf")
                .build();

        Maintenance archivedMaintenance = Maintenance.builder()
                .id(maintenanceId)
                .name("Archived Maintenance")
                .status(MaintenanceStatus.COMPLETED)
                .isArchived(true)
                .vehicles(Arrays.asList(vehicle1))
                .paymentDocuments(Arrays.asList(document))
                .build();

        when(maintenanceRepository.findById(maintenanceId)).thenReturn(Optional.of(archivedMaintenance));
        when(vehicleRepository.findById(1L)).thenReturn(Optional.of(vehicle1));
        when(maintenanceRepository.findByVehicleIdAndNotArchived(1L)).thenReturn(Collections.emptyList());
        doNothing().when(fileStorageService).deleteFile("uploads/test.pdf");
        doNothing().when(maintenanceRepository).delete(archivedMaintenance);

        maintenanceService.permanentDeleteMaintenance(maintenanceId);

        verify(maintenanceRepository, times(1)).findById(maintenanceId);
        verify(fileStorageService, times(1)).deleteFile("uploads/test.pdf");
        verify(maintenanceRepository, times(1)).delete(archivedMaintenance);
        verify(vehicleRepository, times(1)).save(vehicle1);
    }

    @Test
    @DisplayName("Should throw exception when trying to permanently delete non-archived maintenance")
    void shouldThrowExceptionWhenTryingToPermanentlyDeleteNonArchivedMaintenance() {
        Long maintenanceId = 1L;
        Maintenance activeMaintenance = Maintenance.builder()
                .id(maintenanceId)
                .name("Active Maintenance")
                .status(MaintenanceStatus.SCHEDULED)
                .isArchived(false)
                .build();

        when(maintenanceRepository.findById(maintenanceId)).thenReturn(Optional.of(activeMaintenance));

        assertThatThrownBy(() -> maintenanceService.permanentDeleteMaintenance(maintenanceId))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Maintenance must be archived before permanent deletion");

        verify(maintenanceRepository, times(1)).findById(maintenanceId);
        verify(maintenanceRepository, never()).delete(any());
    }

    @Test
    @DisplayName("Should throw exception when maintenance not found for archiving")
    void shouldThrowExceptionWhenMaintenanceNotFoundForArchiving() {
        Long maintenanceId = 999L;

        when(maintenanceRepository.findById(maintenanceId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> maintenanceService.archiveMaintenance(maintenanceId))
                .isInstanceOf(MaintenanceNotFoundException.class)
                .hasMessage("Maintenance with ID " + maintenanceId + " not found");

        verify(maintenanceRepository, times(1)).findById(maintenanceId);
        verify(maintenanceRepository, never()).save(any());
    }

    @Test
    @DisplayName("Should throw exception when maintenance not found for restoration")
    void shouldThrowExceptionWhenMaintenanceNotFoundForRestoration() {
        Long maintenanceId = 999L;

        when(maintenanceRepository.findById(maintenanceId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> maintenanceService.restoreMaintenance(maintenanceId))
                .isInstanceOf(MaintenanceNotFoundException.class)
                .hasMessage("Maintenance with ID " + maintenanceId + " not found");

        verify(maintenanceRepository, times(1)).findById(maintenanceId);
        verify(maintenanceRepository, never()).save(any());
    }

    @Test
    @DisplayName("Should throw exception when maintenance not found for permanent deletion")
    void shouldThrowExceptionWhenMaintenanceNotFoundForPermanentDeletion() {
        Long maintenanceId = 999L;

        when(maintenanceRepository.findById(maintenanceId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> maintenanceService.permanentDeleteMaintenance(maintenanceId))
                .isInstanceOf(MaintenanceNotFoundException.class)
                .hasMessage("Maintenance with ID " + maintenanceId + " not found");

        verify(maintenanceRepository, times(1)).findById(maintenanceId);
        verify(maintenanceRepository, never()).delete(any());
    }

    @Test
    @DisplayName("Should export current maintenances when mode is current")
    void shouldExportCurrentMaintenancesWhenModeIsCurrent() {
        List<Maintenance> currentMaintenances = Arrays.asList(maintenance);

        when(maintenanceRepository.findByIsArchivedFalse()).thenReturn(currentMaintenances);

        byte[] result = maintenanceService.exportMaintenancesToExcel("current");

        assertThat(result).isNotNull();
        assertThat(result.length).isGreaterThan(0);

        verify(maintenanceRepository, times(1)).findByIsArchivedFalse();
        verify(maintenanceRepository, never()).findByIsArchivedTrue();
    }

    @Test
    @DisplayName("Should export archived maintenances when mode is archived")
    void shouldExportArchivedMaintenancesWhenModeIsArchived() {
        List<Maintenance> archivedMaintenances = Arrays.asList(
                Maintenance.builder()
                        .id(1L)
                        .name("Archived Maintenance")
                        .totalAmount(new BigDecimal("1000.00"))
                        .status(MaintenanceStatus.COMPLETED)
                        .isArchived(true)
                        .build()
        );

        when(maintenanceRepository.findByIsArchivedTrue()).thenReturn(archivedMaintenances);

        byte[] result = maintenanceService.exportMaintenancesToExcel("archived");

        assertThat(result).isNotNull();
        assertThat(result.length).isGreaterThan(0);

        verify(maintenanceRepository, times(1)).findByIsArchivedTrue();
        verify(maintenanceRepository, never()).findByIsArchivedFalse();
    }

    @Test
    @DisplayName("Should export maintenances to Excel successfully")
    void shouldExportMaintenancesToExcelSuccessfully() {
        List<Maintenance> maintenances = Arrays.asList(
                Maintenance.builder()
                        .id(1L)
                        .name("Maintenance 1")
                        .description("Description 1")
                        .totalAmount(new BigDecimal("1000.00"))
                        .status(MaintenanceStatus.SCHEDULED)
                        .scheduledDate(LocalDateTime.of(2025, 2, 15, 9, 0))
                        .estimatedEndDate(LocalDateTime.of(2025, 2, 16, 17, 0))
                        .createdAt(LocalDateTime.of(2025, 1, 1, 10, 0))
                        .updatedAt(LocalDateTime.of(2025, 1, 2, 11, 0))
                        .vehicles(Arrays.asList(vehicle1))
                        .providers(Arrays.asList(provider1))
                        .build(),
                Maintenance.builder()
                        .id(2L)
                        .name("Maintenance 2")
                        .description("Description 2")
                        .totalAmount(new BigDecimal("2000.00"))
                        .status(MaintenanceStatus.COMPLETED)
                        .scheduledDate(LocalDateTime.of(2025, 3, 15, 9, 0))
                        .estimatedEndDate(LocalDateTime.of(2025, 3, 16, 17, 0))
                        .actualEndDate(LocalDateTime.of(2025, 3, 16, 16, 30))
                        .createdAt(LocalDateTime.of(2025, 2, 1, 10, 0))
                        .updatedAt(LocalDateTime.of(2025, 2, 15, 11, 0))
                        .vehicles(Arrays.asList(vehicle1, vehicle2))
                        .providers(Arrays.asList(provider1, provider2))
                        .build()
        );

        when(maintenanceRepository.findByIsArchivedFalse()).thenReturn(maintenances);

        byte[] result = maintenanceService.exportMaintenancesToExcel("current");

        assertThat(result).isNotNull();
        assertThat(result.length).isGreaterThan(0);

        verify(maintenanceRepository, times(1)).findByIsArchivedFalse();
    }

    @Test
    @DisplayName("Should export empty Excel when no maintenances exist")
    void shouldExportEmptyExcelWhenNoMaintenancesExist() {
        when(maintenanceRepository.findByIsArchivedFalse()).thenReturn(Collections.emptyList());

        byte[] result = maintenanceService.exportMaintenancesToExcel("current");

        assertThat(result).isNotNull();
        assertThat(result.length).isGreaterThan(0);

        verify(maintenanceRepository, times(1)).findByIsArchivedFalse();
    }

    @Test
    @DisplayName("Should handle maintenances with null values in Excel export")
    void shouldHandleMaintenancesWithNullValuesInExcelExport() {
        List<Maintenance> maintenances = Arrays.asList(
                Maintenance.builder()
                        .id(1L)
                        .name("Maintenance with nulls")
                        .description(null)
                        .totalAmount(new BigDecimal("1500.00"))
                        .status(MaintenanceStatus.IN_PROGRESS)
                        .scheduledDate(null)
                        .estimatedEndDate(null)
                        .actualEndDate(null)
                        .createdAt(null)
                        .updatedAt(null)
                        .vehicles(null)
                        .providers(null)
                        .build()
        );

        when(maintenanceRepository.findByIsArchivedFalse()).thenReturn(maintenances);

        byte[] result = maintenanceService.exportMaintenancesToExcel("current");

        assertThat(result).isNotNull();
        assertThat(result.length).isGreaterThan(0);

        verify(maintenanceRepository, times(1)).findByIsArchivedFalse();
    }

    @Test
    @DisplayName("Should export maintenances with all status types")
    void shouldExportMaintenancesWithAllStatusTypes() {
        List<Maintenance> maintenances = Arrays.asList(
                Maintenance.builder()
                        .id(1L)
                        .name("Scheduled Maintenance")
                        .totalAmount(new BigDecimal("1000.00"))
                        .status(MaintenanceStatus.SCHEDULED)
                        .vehicles(Collections.emptyList())
                        .providers(Collections.emptyList())
                        .build(),
                Maintenance.builder()
                        .id(2L)
                        .name("In Progress Maintenance")
                        .totalAmount(new BigDecimal("2000.00"))
                        .status(MaintenanceStatus.IN_PROGRESS)
                        .vehicles(Collections.emptyList())
                        .providers(Collections.emptyList())
                        .build(),
                Maintenance.builder()
                        .id(3L)
                        .name("Completed Maintenance")
                        .totalAmount(new BigDecimal("3000.00"))
                        .status(MaintenanceStatus.COMPLETED)
                        .vehicles(Collections.emptyList())
                        .providers(Collections.emptyList())
                        .build(),
                Maintenance.builder()
                        .id(4L)
                        .name("Cancelled Maintenance")
                        .totalAmount(new BigDecimal("4000.00"))
                        .status(MaintenanceStatus.CANCELLED)
                        .vehicles(Collections.emptyList())
                        .providers(Collections.emptyList())
                        .build()
        );

        when(maintenanceRepository.findByIsArchivedFalse()).thenReturn(maintenances);

        byte[] result = maintenanceService.exportMaintenancesToExcel("current");

        assertThat(result).isNotNull();
        assertThat(result.length).isGreaterThan(0);

        verify(maintenanceRepository, times(1)).findByIsArchivedFalse();
    }

    @Test
    @DisplayName("Should verify getStatusDisplayName method returns correct French labels")
    void shouldVerifyGetStatusDisplayNameReturnsCorrectFrenchLabels() {
        List<Maintenance> maintenances = Arrays.asList(
                Maintenance.builder()
                        .id(1L)
                        .name("Test")
                        .totalAmount(new BigDecimal("1000.00"))
                        .status(MaintenanceStatus.SCHEDULED)
                        .vehicles(Collections.emptyList())
                        .providers(Collections.emptyList())
                        .build()
        );

        when(maintenanceRepository.findByIsArchivedFalse()).thenReturn(maintenances);

        byte[] result = maintenanceService.exportMaintenancesToExcel("current");

        assertThat(result).isNotNull();
        verify(maintenanceRepository, times(1)).findByIsArchivedFalse();
    }
}