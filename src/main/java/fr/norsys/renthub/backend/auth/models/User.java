package fr.norsys.renthub.backend.auth.models;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Enumerated;
import jakarta.persistence.EnumType;
import lombok.Data;

import java.time.LocalDate;
import java.util.Set;

@Entity
@Data
@Table(name = "user_renthub")
public class User {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;


    @Column(unique = true, nullable = true)
    private String keycloakId;
    
    @Column(unique = true, nullable = false)
    private String username;
    
    private String address;
    private LocalDate birthDate;
    private String phoneNumber;
    
    @Column(unique = true, nullable = false)
    private String email;
    
    private String firstName;
    private String lastName;
    private String profilePicture;
    
    @ElementCollection
    @Enumerated(EnumType.STRING)
    private Set<String> roles;
}

