package fr.norsys.renthub.backend.common.config;

import fr.norsys.renthub.backend.clients.dtos.ClientDto;
import fr.norsys.renthub.backend.clients.model.Individual;
import fr.norsys.renthub.backend.clients.model.LegalEntity;
import org.modelmapper.Conditions;
import org.modelmapper.ModelMapper;
import org.modelmapper.convention.MatchingStrategies;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class BeanConfig {
    @Bean
    public ModelMapper modelMapper() {
        ModelMapper modelMapper = new ModelMapper();
        modelMapper.getConfiguration()
                .setMatchingStrategy(MatchingStrategies.STRICT)
                .setPropertyCondition(Conditions.isNotNull());

        modelMapper.createTypeMap(Individual.class, ClientDto.class)
                .addMappings(mapper -> {
                    mapper.map(Individual::getId, ClientDto::setId);
                    mapper.map(Individual::getLegalStatus, ClientDto::setLegalStatus);
                    mapper.map(Individual::getCreatedAt, ClientDto::setCreatedAt);
                    mapper.map(Individual::getUpdatedAt, ClientDto::setUpdatedAt);

                    mapper.map(Individual::getFirstName, ClientDto::setFirstName);
                    mapper.map(Individual::getLastName, ClientDto::setLastName);
                    mapper.map(Individual::getBirthDate, ClientDto::setBirthDate);
                    mapper.map(Individual::getPhone, ClientDto::setPhone);
                    mapper.map(Individual::getEmail, ClientDto::setEmail);
                    mapper.map(Individual::getClientType, ClientDto::setClientType);
                    mapper.map(Individual::getCin, ClientDto::setCin);
                    mapper.map(Individual::getPassport, ClientDto::setPassport);
                    mapper.map(Individual::getAddress, ClientDto::setAddress);
                    mapper.map(Individual::getDrivingLicense, ClientDto::setDrivingLicense);
                    mapper.map(Individual::getLicenseExpiryDate, ClientDto::setLicenseExpiryDate);

                    mapper.skip(ClientDto::setCompanyName);
                    mapper.skip(ClientDto::setTaxId);
                    mapper.skip(ClientDto::setTradeRegister);
                    mapper.skip(ClientDto::setHeadquartersAddress);
                    mapper.skip(ClientDto::setBusinessPhone);
                    mapper.skip(ClientDto::setBusinessEmail);
                    mapper.skip(ClientDto::setLegalRepresentativeName);
                    mapper.skip(ClientDto::setRepresentativePosition);
                    mapper.skip(ClientDto::setContactPhone);
                    mapper.skip(ClientDto::setContactEmail);
                });

        modelMapper.createTypeMap(LegalEntity.class, ClientDto.class)
                .addMappings(mapper -> {
                    mapper.map(LegalEntity::getId, ClientDto::setId);
                    mapper.map(LegalEntity::getLegalStatus, ClientDto::setLegalStatus);
                    mapper.map(LegalEntity::getCreatedAt, ClientDto::setCreatedAt);
                    mapper.map(LegalEntity::getUpdatedAt, ClientDto::setUpdatedAt);

                    mapper.map(LegalEntity::getCompanyName, ClientDto::setCompanyName);
                    mapper.map(LegalEntity::getTaxId, ClientDto::setTaxId);
                    mapper.map(LegalEntity::getTradeRegister, ClientDto::setTradeRegister);
                    mapper.map(LegalEntity::getHeadquartersAddress, ClientDto::setHeadquartersAddress);
                    mapper.map(LegalEntity::getBusinessPhone, ClientDto::setBusinessPhone);
                    mapper.map(LegalEntity::getBusinessEmail, ClientDto::setBusinessEmail);
                    mapper.map(LegalEntity::getLegalRepresentativeName, ClientDto::setLegalRepresentativeName);
                    mapper.map(LegalEntity::getRepresentativePosition, ClientDto::setRepresentativePosition);
                    mapper.map(LegalEntity::getContactPhone, ClientDto::setContactPhone);
                    mapper.map(LegalEntity::getContactEmail, ClientDto::setContactEmail);

                    mapper.skip(ClientDto::setFirstName);
                    mapper.skip(ClientDto::setLastName);
                    mapper.skip(ClientDto::setBirthDate);
                    mapper.skip(ClientDto::setPhone);
                    mapper.skip(ClientDto::setEmail);
                    mapper.skip(ClientDto::setClientType);
                    mapper.skip(ClientDto::setCin);
                    mapper.skip(ClientDto::setPassport);
                    mapper.skip(ClientDto::setAddress);
                    mapper.skip(ClientDto::setDrivingLicense);
                    mapper.skip(ClientDto::setLicenseExpiryDate);
                });

        modelMapper.createTypeMap(ClientDto.class, Individual.class)
                .addMappings(mapper -> {
                    mapper.skip(Individual::setId);
                    mapper.skip(Individual::setCreatedAt);
                    mapper.skip(Individual::setUpdatedAt);

                    mapper.map(ClientDto::getLegalStatus, Individual::setLegalStatus);
                    mapper.map(ClientDto::getFirstName, Individual::setFirstName);
                    mapper.map(ClientDto::getLastName, Individual::setLastName);
                    mapper.map(ClientDto::getBirthDate, Individual::setBirthDate);
                    mapper.map(ClientDto::getPhone, Individual::setPhone);
                    mapper.map(ClientDto::getEmail, Individual::setEmail);
                    mapper.map(ClientDto::getClientType, Individual::setClientType);
                    mapper.map(ClientDto::getCin, Individual::setCin);
                    mapper.map(ClientDto::getPassport, Individual::setPassport);
                    mapper.map(ClientDto::getAddress, Individual::setAddress);
                    mapper.map(ClientDto::getDrivingLicense, Individual::setDrivingLicense);
                    mapper.map(ClientDto::getLicenseExpiryDate, Individual::setLicenseExpiryDate);
                });

        modelMapper.createTypeMap(ClientDto.class, LegalEntity.class)
                .addMappings(mapper -> {
                    mapper.skip(LegalEntity::setId);
                    mapper.skip(LegalEntity::setCreatedAt);
                    mapper.skip(LegalEntity::setUpdatedAt);

                    mapper.map(ClientDto::getLegalStatus, LegalEntity::setLegalStatus);
                    mapper.map(ClientDto::getCompanyName, LegalEntity::setCompanyName);
                    mapper.map(ClientDto::getTaxId, LegalEntity::setTaxId);
                    mapper.map(ClientDto::getTradeRegister, LegalEntity::setTradeRegister);
                    mapper.map(ClientDto::getHeadquartersAddress, LegalEntity::setHeadquartersAddress);
                    mapper.map(ClientDto::getBusinessPhone, LegalEntity::setBusinessPhone);
                    mapper.map(ClientDto::getBusinessEmail, LegalEntity::setBusinessEmail);
                    mapper.map(ClientDto::getLegalRepresentativeName, LegalEntity::setLegalRepresentativeName);
                    mapper.map(ClientDto::getRepresentativePosition, LegalEntity::setRepresentativePosition);
                    mapper.map(ClientDto::getContactPhone, LegalEntity::setContactPhone);
                    mapper.map(ClientDto::getContactEmail, LegalEntity::setContactEmail);
                });

        return modelMapper;
    }
}