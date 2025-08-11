package fr.norsys.renthub.backend.auth.dtos;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserDto {

    private Long id;
    private String keycloakId;
    private String username;
    private String email;
    private List<String> roles;
    private String address;
    private LocalDate birthDate;
    private String phoneNumber;
    private String firstName;
    private String lastName;
    private String profilePicture;

    }



