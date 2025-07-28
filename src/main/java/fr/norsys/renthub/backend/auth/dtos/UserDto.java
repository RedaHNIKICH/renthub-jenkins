package fr.norsys.renthub.backend.auth.dtos;

import lombok.Data;

import java.time.LocalDate;
import java.util.List;

@Data
public class UserDto {

    private String keycloakId;
    private String username;
    private String email;
    private List<String> roles;
    private String address;
    private LocalDate birthDate;
    private String phoneNumber;
    private String firstname;
    private String lastname;
    private String profilePicture;

    public void setFirstName(String firstName) {
    }

    public void setLastName(String lastName) {
    }
}