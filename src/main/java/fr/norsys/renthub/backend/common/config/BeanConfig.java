package fr.norsys.renthub.backend.common.config;

import fr.norsys.renthub.backend.clients.dtos.IndividualDto;
import fr.norsys.renthub.backend.clients.dtos.LegalEntityDto;
import fr.norsys.renthub.backend.clients.model.Individual;
import fr.norsys.renthub.backend.clients.model.LegalEntity;
import fr.norsys.renthub.backend.maintenances.dto.MaintenanceDto;
import fr.norsys.renthub.backend.maintenances.dto.PaymentDocumentDto;
import fr.norsys.renthub.backend.maintenances.model.Maintenance;
import fr.norsys.renthub.backend.maintenances.model.PaymentDocument;
import org.modelmapper.Conditions;
import org.modelmapper.ModelMapper;
import org.modelmapper.convention.MatchingStrategies;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class BeanConfig implements WebMvcConfigurer {
    @Bean
    public ModelMapper modelMapper() {
        ModelMapper modelMapper = new ModelMapper();
        modelMapper.getConfiguration()
                .setMatchingStrategy(MatchingStrategies.STRICT)
                .setPropertyCondition(Conditions.isNotNull());
        modelMapper.createTypeMap(Individual.class, IndividualDto.class);
        modelMapper.createTypeMap(LegalEntity.class, LegalEntityDto.class);

        modelMapper.createTypeMap(IndividualDto.class, Individual.class)
                .addMappings(mapper -> {
                    mapper.skip(Individual::setId);
                    mapper.skip(Individual::setCreatedAt);
                    mapper.skip(Individual::setUpdatedAt);
                });

        modelMapper.createTypeMap(LegalEntityDto.class, LegalEntity.class)
                .addMappings(mapper -> {
                    mapper.skip(LegalEntity::setId);
                    mapper.skip(LegalEntity::setCreatedAt);
                    mapper.skip(LegalEntity::setUpdatedAt);
                });

        modelMapper.createTypeMap(Maintenance.class, MaintenanceDto.class)
                .addMappings(mapper -> {
                    mapper.skip(MaintenanceDto::setPaymentDocuments);
                });

        modelMapper.createTypeMap(MaintenanceDto.class, Maintenance.class)
                .addMappings(mapper -> {
                    mapper.skip(Maintenance::setId);
                    mapper.skip(Maintenance::setCreatedAt);
                    mapper.skip(Maintenance::setUpdatedAt);
                    mapper.skip(Maintenance::setPaymentDocuments);
                });

        modelMapper.createTypeMap(PaymentDocument.class, PaymentDocumentDto.class)
                .addMappings(mapper -> {
                    mapper.skip(PaymentDocumentDto::setDownloadUrl);
                });

        modelMapper.createTypeMap(PaymentDocumentDto.class, PaymentDocument.class)
                .addMappings(mapper -> {
                    mapper.skip(PaymentDocument::setId);
                    mapper.skip(PaymentDocument::setUploadedAt);
                    mapper.skip(PaymentDocument::setMaintenance);
                });

        return modelMapper;
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        registry.addResourceHandler("/static/uploads/vehicles/**")
                .addResourceLocations("file:uploads/vehicles/");

        registry.addResourceHandler("/static/uploads/payment-documents/**")
                .addResourceLocations("file:uploads/payment-documents/")
                .setCachePeriod(3600)
                .resourceChain(true);

        registry.addResourceHandler("/static/uploads/contracts/**")
                .addResourceLocations("file:uploads/contracts/")
                .setCachePeriod(3600)
                .resourceChain(true);

        registry.addResourceHandler("/uploads/**")
                .addResourceLocations("file:uploads/")
                .setCachePeriod(3600);
    }
}