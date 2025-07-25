package fr.norsys.renthub.backend.clients.model;

import fr.norsys.renthub.backend.clients.enums.ClientType;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.PrimaryKeyJoinColumn;
import jakarta.persistence.Enumerated;
import jakarta.persistence.EnumType;
import jakarta.persistence.Column;
import jakarta.validation.constraints.Pattern;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import lombok.experimental.SuperBuilder;

import java.time.LocalDate;

@Entity
@Table(name = "individuals")
@PrimaryKeyJoinColumn(name = "client_id")
@Data
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
@SuperBuilder

public class Individual extends Client {

    private String firstName;
    private String lastName;
    private LocalDate birthDate;

    @Pattern(regexp = "^(\\+212|0)[5-7][0-9]{8}$")
    private String phone;

    @Pattern(regexp = "^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")
    private String email;

    @Enumerated(EnumType.STRING)
    private ClientType clientType;

    @Pattern(regexp = "^[A-Z]{1,2}[0-9]{5,7}$")
    @Column(unique = true)
    private String cin;

    @Pattern(regexp = "^[A-Z]{1,2}[0-9]{6,8}$")
    @Column(unique = true)
    private String passport;

    @Column(columnDefinition = "TEXT")
    private String address;

    private Boolean drivingLicense;
    private LocalDate licenseExpiryDate;
}