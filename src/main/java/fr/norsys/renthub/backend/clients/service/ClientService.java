package fr.norsys.renthub.backend.clients.service;

import fr.norsys.renthub.backend.clients.dtos.IndividualDto;
import fr.norsys.renthub.backend.clients.dtos.LegalEntityDto;
import fr.norsys.renthub.backend.clients.enums.LegalStatus;
import fr.norsys.renthub.backend.clients.exceptions.ClientDocumentConflictException;
import fr.norsys.renthub.backend.clients.exceptions.InvalidLegalStatusException;
import fr.norsys.renthub.backend.clients.exceptions.ClientNotFoundException;
import fr.norsys.renthub.backend.clients.exceptions.ClientAlreadyArchivedException;
import fr.norsys.renthub.backend.clients.model.Individual;
import fr.norsys.renthub.backend.clients.model.LegalEntity;
import fr.norsys.renthub.backend.clients.model.Client;
import fr.norsys.renthub.backend.clients.repositories.ClientRepository;
import fr.norsys.renthub.backend.clients.repositories.IndividualRepository;
import fr.norsys.renthub.backend.clients.repositories.LegalEntityRepository;
import lombok.RequiredArgsConstructor;
import org.modelmapper.ModelMapper;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import fr.norsys.renthub.backend.clients.dtos.ClientListDto;
import java.util.ArrayList;
import java.util.stream.Collectors;
import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class ClientService {

    private final ClientRepository clientRepository;
    private final IndividualRepository individualRepository;
    private final LegalEntityRepository legalEntityRepository;
    private final ModelMapper modelMapper;

    private static final Pattern CIN_PATTERN = Pattern.compile("^[A-Z]{1,2}[0-9]{5,7}$");
    private static final Pattern PASSPORT_PATTERN = Pattern.compile("^[A-Z]{1,2}[0-9]{6,8}$");
    private static final Pattern TAX_ID_PATTERN = Pattern.compile("^[0-9]{8}$");
    private static final Pattern TRADE_REGISTER_PATTERN = Pattern.compile("^(RC)?[0-9]{5,8}$");
    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");
    private static final Pattern PHONE_PATTERN = Pattern.compile("^(\\+212|0)[5-7][0-9]{8}$");

    public IndividualDto saveIndividual(IndividualDto individualDto) {
        validateCinUniqueness(individualDto.getCin());
        validatePassportUniqueness(individualDto.getPassport());

        Individual individual = Individual.builder()
                .legalStatus(LegalStatus.INDIVIDUAL)
                .firstName(individualDto.getFirstName())
                .lastName(individualDto.getLastName())
                .birthDate(individualDto.getBirthDate())
                .phone(individualDto.getPhone())
                .email(individualDto.getEmail())
                .clientType(individualDto.getClientType())
                .cin(individualDto.getCin())
                .passport(individualDto.getPassport())
                .address(individualDto.getAddress())
                .drivingLicense(individualDto.getDrivingLicense())
                .licenseExpiryDate(individualDto.getLicenseExpiryDate())
                .archived(false)
                .build();

        Individual savedIndividual = individualRepository.save(individual);
        return modelMapper.map(savedIndividual, IndividualDto.class);
    }

    public LegalEntityDto saveLegalEntity(LegalEntityDto legalEntityDto) {
        validateTaxIdUniqueness(legalEntityDto.getTaxId());
        validateTradeRegisterUniqueness(legalEntityDto.getTradeRegister());

        LegalEntity legalEntity = LegalEntity.builder()
                .legalStatus(LegalStatus.LEGAL_ENTITY)
                .companyName(legalEntityDto.getCompanyName())
                .taxId(legalEntityDto.getTaxId())
                .tradeRegister(legalEntityDto.getTradeRegister())
                .headquartersAddress(legalEntityDto.getHeadquartersAddress())
                .businessPhone(legalEntityDto.getBusinessPhone())
                .businessEmail(legalEntityDto.getBusinessEmail())
                .legalRepresentativeName(legalEntityDto.getLegalRepresentativeName())
                .representativePosition(legalEntityDto.getRepresentativePosition())
                .contactPhone(legalEntityDto.getContactPhone())
                .contactEmail(legalEntityDto.getContactEmail())
                .archived(false)
                .build();

        LegalEntity savedLegalEntity = legalEntityRepository.save(legalEntity);
        return modelMapper.map(savedLegalEntity, LegalEntityDto.class);
    }

    public List<IndividualDto> getAllIndividuals() {
        List<Individual> individuals = individualRepository.findByArchivedFalse();
        return individuals.stream()
                .map(individual -> modelMapper.map(individual, IndividualDto.class))
                .collect(Collectors.toList());
    }

    public List<LegalEntityDto> getAllLegalEntities() {
        List<LegalEntity> legalEntities = legalEntityRepository.findByArchivedFalse();
        return legalEntities.stream()
                .map(legalEntity -> modelMapper.map(legalEntity, LegalEntityDto.class))
                .collect(Collectors.toList());
    }

    public List<IndividualDto> getArchivedIndividuals() {
        List<Individual> individuals = individualRepository.findByArchivedTrue();
        return individuals.stream()
                .map(individual -> modelMapper.map(individual, IndividualDto.class))
                .collect(Collectors.toList());
    }

    public List<LegalEntityDto> getArchivedLegalEntities() {
        List<LegalEntity> legalEntities = legalEntityRepository.findByArchivedTrue();
        return legalEntities.stream()
                .map(legalEntity -> modelMapper.map(legalEntity, LegalEntityDto.class))
                .collect(Collectors.toList());
    }

    public Map<String, Object> getClientsByLegalStatus(LegalStatus legalStatus) {
        Map<String, Object> result = new HashMap<>();

        switch (legalStatus) {
            case INDIVIDUAL:
                List<IndividualDto> individuals = getAllIndividuals();
                result.put("clients", individuals);
                break;

            case LEGAL_ENTITY:
                List<LegalEntityDto> legalEntities = getAllLegalEntities();
                result.put("clients", legalEntities);
                break;

            default:
                throw new InvalidLegalStatusException(legalStatus.name());
        }
        return result;
    }

    public Map<String, Object> archiveClient(Long clientId) {
        Client client = clientRepository.findById(clientId)
                .orElseThrow(() -> new ClientNotFoundException("Client not found with ID: " + clientId));

        if (client.getArchived()) {
            throw new ClientAlreadyArchivedException(clientId);
        }

        client.setArchived(true);
        client.setArchivedAt(LocalDateTime.now());
        clientRepository.save(client);

        Map<String, Object> response = new HashMap<>();
        response.put("success", true);
        response.put("message", "Client archived successfully");
        response.put("clientId", clientId);
        response.put("archivedAt", client.getArchivedAt());

        return response;
    }

    public Map<String, Object> unarchiveClient(Long clientId) {
        Client client = clientRepository.findById(clientId)
                .orElseThrow(() -> new ClientNotFoundException("Client not found with ID: " + clientId));

        if (!client.getArchived()) {
            throw new RuntimeException("Client is not archived");
        }

        client.setArchived(false);
        client.setArchivedAt(null);
        clientRepository.save(client);

        Map<String, Object> response = new HashMap<>();
        response.put("success", true);
        response.put("message", "Client unarchived successfully");
        response.put("clientId", clientId);

        return response;
    }

    public boolean isCinAvailable(String cin) {
        if (!StringUtils.hasText(cin)) {
            return false;
        }
        return !individualRepository.existsByCin(cin);
    }

    public boolean isPassportAvailable(String passport) {
        if (!StringUtils.hasText(passport)) {
            return false;
        }
        return !individualRepository.existsByPassport(passport);
    }

    public boolean isTaxIdAvailable(String taxId) {
        if (!StringUtils.hasText(taxId)) {
            return false;
        }
        return !legalEntityRepository.existsByTaxId(taxId);
    }

    public boolean isTradeRegisterAvailable(String tradeRegister) {
        if (!StringUtils.hasText(tradeRegister)) {
            return false;
        }
        return !legalEntityRepository.existsByTradeRegister(tradeRegister);
    }

    public IndividualDto getIndividualById(Long id) {
        Individual individual = individualRepository.findById(id)
                .orElseThrow(() -> new ClientNotFoundException("Individual client not found with ID: " + id));
        return modelMapper.map(individual, IndividualDto.class);
    }

    public LegalEntityDto getLegalEntityById(Long id) {
        LegalEntity legalEntity = legalEntityRepository.findById(id)
                .orElseThrow(() -> new ClientNotFoundException("Legal entity not found with ID: " + id));
        return modelMapper.map(legalEntity, LegalEntityDto.class);
    }

    public List<ClientListDto> getAllClients() {
        List<ClientListDto> clients = new ArrayList<>();

        List<ClientListDto> individuals = individualRepository.findByArchivedFalse().stream()
                .map(ind -> ClientListDto.builder()
                        .id(ind.getId())
                        .legalStatus("INDIVIDUAL")
                        .cin(ind.getCin())
                        .passport(ind.getPassport())
                        .firstName(ind.getFirstName())
                        .lastName(ind.getLastName())
                        .phone(ind.getPhone())
                        .email(ind.getEmail())
                        .archived(ind.getArchived())
                        .archivedAt(ind.getArchivedAt())
                        .build())
                .collect(Collectors.toList());

        List<ClientListDto> legalEntities = legalEntityRepository.findByArchivedFalse().stream()
                .map(le -> ClientListDto.builder()
                        .id(le.getId())
                        .legalStatus("LEGAL_ENTITY")
                        .taxId(le.getTaxId())
                        .tradeRegister(le.getTradeRegister())
                        .companyName(le.getCompanyName())
                        .businessPhone(le.getBusinessPhone())
                        .businessEmail(le.getBusinessEmail())
                        .archived(le.getArchived())
                        .archivedAt(le.getArchivedAt())
                        .build())
                .collect(Collectors.toList());

        clients.addAll(individuals);
        clients.addAll(legalEntities);

        return clients;
    }

    public List<ClientListDto> getArchivedClients() {
        List<ClientListDto> clients = new ArrayList<>();

        List<ClientListDto> individuals = individualRepository.findByArchivedTrue().stream()
                .map(ind -> ClientListDto.builder()
                        .id(ind.getId())
                        .legalStatus("INDIVIDUAL")
                        .cin(ind.getCin())
                        .passport(ind.getPassport())
                        .firstName(ind.getFirstName())
                        .lastName(ind.getLastName())
                        .phone(ind.getPhone())
                        .email(ind.getEmail())
                        .archived(ind.getArchived())
                        .archivedAt(ind.getArchivedAt())
                        .build())
                .collect(Collectors.toList());

        List<ClientListDto> legalEntities = legalEntityRepository.findByArchivedTrue().stream()
                .map(le -> ClientListDto.builder()
                        .id(le.getId())
                        .legalStatus("LEGAL_ENTITY")
                        .taxId(le.getTaxId())
                        .tradeRegister(le.getTradeRegister())
                        .companyName(le.getCompanyName())
                        .businessPhone(le.getBusinessPhone())
                        .businessEmail(le.getBusinessEmail())
                        .archived(le.getArchived())
                        .archivedAt(le.getArchivedAt())
                        .build())
                .collect(Collectors.toList());

        clients.addAll(individuals);
        clients.addAll(legalEntities);

        return clients;
    }

    public IndividualDto updateIndividual(Long id, IndividualDto individualDto) {
        Individual existingIndividual = individualRepository.findById(id)
                .orElseThrow(() -> new ClientNotFoundException("Individual client not found with ID: " + id));

        validateCinUniquenessExcludingId(individualDto.getCin(), id);
        validatePassportUniquenessExcludingId(individualDto.getPassport(), id);

        existingIndividual.setFirstName(individualDto.getFirstName());
        existingIndividual.setLastName(individualDto.getLastName());
        existingIndividual.setBirthDate(individualDto.getBirthDate());
        existingIndividual.setPhone(individualDto.getPhone());
        existingIndividual.setEmail(individualDto.getEmail());
        existingIndividual.setClientType(individualDto.getClientType());
        existingIndividual.setCin(individualDto.getCin());
        existingIndividual.setPassport(individualDto.getPassport());
        existingIndividual.setAddress(individualDto.getAddress());
        existingIndividual.setDrivingLicense(individualDto.getDrivingLicense());
        existingIndividual.setLicenseExpiryDate(individualDto.getLicenseExpiryDate());

        Individual updatedIndividual = individualRepository.save(existingIndividual);
        return modelMapper.map(updatedIndividual, IndividualDto.class);
    }

    public LegalEntityDto updateLegalEntity(Long id, LegalEntityDto legalEntityDto) {
        LegalEntity existingLegalEntity = legalEntityRepository.findById(id)
                .orElseThrow(() -> new ClientNotFoundException("Legal entity not found with ID: " + id));

        validateTaxIdUniquenessExcludingId(legalEntityDto.getTaxId(), id);
        validateTradeRegisterUniquenessExcludingId(legalEntityDto.getTradeRegister(), id);

        existingLegalEntity.setCompanyName(legalEntityDto.getCompanyName());
        existingLegalEntity.setTaxId(legalEntityDto.getTaxId());
        existingLegalEntity.setTradeRegister(legalEntityDto.getTradeRegister());
        existingLegalEntity.setHeadquartersAddress(legalEntityDto.getHeadquartersAddress());
        existingLegalEntity.setBusinessPhone(legalEntityDto.getBusinessPhone());
        existingLegalEntity.setBusinessEmail(legalEntityDto.getBusinessEmail());
        existingLegalEntity.setLegalRepresentativeName(legalEntityDto.getLegalRepresentativeName());
        existingLegalEntity.setRepresentativePosition(legalEntityDto.getRepresentativePosition());
        existingLegalEntity.setContactPhone(legalEntityDto.getContactPhone());
        existingLegalEntity.setContactEmail(legalEntityDto.getContactEmail());

        LegalEntity updatedLegalEntity = legalEntityRepository.save(existingLegalEntity);
        return modelMapper.map(updatedLegalEntity, LegalEntityDto.class);
    }

    public boolean isCinAvailableExcludingId(String cin, Long excludeId) {
        if (!StringUtils.hasText(cin)) {
            return false;
        }
        return !individualRepository.existsByCinAndIdNot(cin, excludeId);
    }

    public boolean isPassportAvailableExcludingId(String passport, Long excludeId) {
        if (!StringUtils.hasText(passport)) {
            return false;
        }
        return !individualRepository.existsByPassportAndIdNot(passport, excludeId);
    }

    public boolean isTaxIdAvailableExcludingId(String taxId, Long excludeId) {
        if (!StringUtils.hasText(taxId)) {
            return false;
        }
        return !legalEntityRepository.existsByTaxIdAndIdNot(taxId, excludeId);
    }

    public boolean isTradeRegisterAvailableExcludingId(String tradeRegister, Long excludeId) {
        if (!StringUtils.hasText(tradeRegister)) {
            return false;
        }
        return !legalEntityRepository.existsByTradeRegisterAndIdNot(tradeRegister, excludeId);
    }

    private void validateCinUniqueness(String cin) {
        if (StringUtils.hasText(cin) && individualRepository.existsByCin(cin)) {
            throw new ClientDocumentConflictException("CIN", cin);
        }
    }

    private void validatePassportUniqueness(String passport) {
        if (StringUtils.hasText(passport) && individualRepository.existsByPassport(passport)) {
            throw new ClientDocumentConflictException("Passport", passport);
        }
    }

    private void validateTaxIdUniqueness(String taxId) {
        if (StringUtils.hasText(taxId) && legalEntityRepository.existsByTaxId(taxId)) {
            throw new ClientDocumentConflictException("Tax ID", taxId);
        }
    }

    private void validateTradeRegisterUniqueness(String tradeRegister) {
        if (StringUtils.hasText(tradeRegister) && legalEntityRepository.existsByTradeRegister(tradeRegister)) {
            throw new ClientDocumentConflictException("Trade Register", tradeRegister);
        }
    }

    private void validateCinUniquenessExcludingId(String cin, Long excludeId) {
        if (StringUtils.hasText(cin) && individualRepository.existsByCinAndIdNot(cin, excludeId)) {
            throw new ClientDocumentConflictException("CIN", cin);
        }
    }

    private void validatePassportUniquenessExcludingId(String passport, Long excludeId) {
        if (StringUtils.hasText(passport) && individualRepository.existsByPassportAndIdNot(passport, excludeId)) {
            throw new ClientDocumentConflictException("Passport", passport);
        }
    }

    private void validateTaxIdUniquenessExcludingId(String taxId, Long excludeId) {
        if (StringUtils.hasText(taxId) && legalEntityRepository.existsByTaxIdAndIdNot(taxId, excludeId)) {
            throw new ClientDocumentConflictException("Tax ID", taxId);
        }
    }

    private void validateTradeRegisterUniquenessExcludingId(String tradeRegister, Long excludeId) {
        if (StringUtils.hasText(tradeRegister) && legalEntityRepository.existsByTradeRegisterAndIdNot(tradeRegister, excludeId)) {
            throw new ClientDocumentConflictException("Trade Register", tradeRegister);
        }
    }

    public String getClientTypeById(Long id) {
        if (individualRepository.existsById(id)) {
            return "INDIVIDUAL";
        }
        if (legalEntityRepository.existsById(id)) {
            return "LEGAL_ENTITY";
        }
        throw new ClientNotFoundException("Client not found with ID: " + id);
    }

    public long getTotalActiveClientsCount() {
        return clientRepository.countActiveClients();
    }

    public long getActiveIndividualsCount() {
        return clientRepository.countActiveIndividuals();
    }

    public long getActiveLegalEntitiesCount() {
        return clientRepository.countActiveLegalEntities();
    }

    public Map<String, Long> getClientsCountSummary() {
        Map<String, Long> summary = new HashMap<>();
        summary.put("totalClients", getTotalActiveClientsCount());
        summary.put("individuals", getActiveIndividualsCount());
        summary.put("legalEntities", getActiveLegalEntitiesCount());
        return summary;
    }
}