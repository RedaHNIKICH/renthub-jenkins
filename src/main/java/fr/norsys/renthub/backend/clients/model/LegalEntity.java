package fr.norsys.renthub.backend.clients.model;

import jakarta.persistence.PrimaryKeyJoinColumn;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.Column;
import jakarta.validation.constraints.Pattern;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import lombok.experimental.SuperBuilder;

@Entity
@Table(name = "legal_entities")
@PrimaryKeyJoinColumn(name = "client_id")
@Data
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
@SuperBuilder
public class LegalEntity extends Client {

    private String companyName;

    @Pattern(regexp = "^[0-9]{8}$")
    @Column(unique = true)
    private String taxId;

    @Pattern(regexp = "^(RC)?[0-9]{5,8}$")
    @Column(unique = true)
    private String tradeRegister;

    @Column(columnDefinition = "TEXT")
    private String headquartersAddress;

    @Pattern(regexp = "^(\\+212|0)[5-7][0-9]{8}$")
    private String businessPhone;

    @Pattern(regexp = "^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")
    private String businessEmail;

    private String legalRepresentativeName;
    private String representativePosition;

    @Pattern(regexp = "^(\\+212|0)[5-7][0-9]{8}$")
    private String contactPhone;

    @Pattern(regexp = "^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")
    private String contactEmail;
}
