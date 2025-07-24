package fr.norsys.renthub.backend.clients.service;

import fr.norsys.renthub.backend.clients.dtos.ClientDto;
import fr.norsys.renthub.backend.clients.enums.LegalStatus;
import fr.norsys.renthub.backend.clients.model.Individual;
import fr.norsys.renthub.backend.clients.model.LegalEntity;
import fr.norsys.renthub.backend.clients.repositories.ClientRepository;
import fr.norsys.renthub.backend.clients.repositories.IndividualRepository;
import fr.norsys.renthub.backend.clients.repositories.LegalEntityRepository;
import lombok.RequiredArgsConstructor;
import org.modelmapper.ModelMapper;
import org.springframework.stereotype.Service;
import java.util.regex.Pattern;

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

    public ClientDto saveIndividual(ClientDto clientDto) {
        Individual individual = Individual.builder()
                .legalStatus(LegalStatus.INDIVIDUAL)
                .firstName(clientDto.getFirstName())
                .lastName(clientDto.getLastName())
                .birthDate(clientDto.getBirthDate())
                .phone(clientDto.getPhone())
                .email(clientDto.getEmail())
                .clientType(clientDto.getClientType())
                .cin(clientDto.getCin())
                .passport(clientDto.getPassport())
                .address(clientDto.getAddress())
                .drivingLicense(clientDto.getDrivingLicense())
                .licenseExpiryDate(clientDto.getLicenseExpiryDate())
                .build();

        Individual savedIndividual = individualRepository.save(individual);

        return modelMapper.map(savedIndividual, ClientDto.class);
    }

    public ClientDto saveLegalEntity(ClientDto clientDto) {
        LegalEntity legalEntity = LegalEntity.builder()
                .legalStatus(LegalStatus.LEGAL_ENTITY)
                .companyName(clientDto.getCompanyName())
                .taxId(clientDto.getTaxId())
                .tradeRegister(clientDto.getTradeRegister())
                .headquartersAddress(clientDto.getHeadquartersAddress())
                .businessPhone(clientDto.getBusinessPhone())
                .businessEmail(clientDto.getBusinessEmail())
                .legalRepresentativeName(clientDto.getLegalRepresentativeName())
                .representativePosition(clientDto.getRepresentativePosition())
                .contactPhone(clientDto.getContactPhone())
                .contactEmail(clientDto.getContactEmail())
                .build();

        LegalEntity savedLegalEntity = legalEntityRepository.save(legalEntity);

        return modelMapper.map(savedLegalEntity, ClientDto.class);
    }
}