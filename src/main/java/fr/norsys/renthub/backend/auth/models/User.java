package fr.norsys.renthub.backend.auth.models;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Data;


import java.time.LocalDate;

@Entity
@Data
@Table(name = "user_renthub")
public class User {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;


    @Column(unique = true,nullable = false)
    private String keycloakId;
    private String address;
    private LocalDate birthDate;
    private String phoneNumber;
    private String email;
    private String firstName;
    private String lastName;
    private String profilePicture;
}

