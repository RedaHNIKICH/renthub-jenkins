package fr.norsys.renthub.backend.auth.services;

import fr.norsys.renthub.backend.auth.dtos.UserDto;
import fr.norsys.renthub.backend.auth.models.User;
import fr.norsys.renthub.backend.auth.repositories.UserRepository;
import org.keycloak.representations.idm.UserRepresentation;
import org.springframework.stereotype.Service;
import fr.norsys.renthub.backend.auth.dtos.UserDto;

import java.util.List;
import java.util.stream.Collectors;


@Service
public class UserService {

    private final UserRepository userRepository;
    private final KeycloakService keycloakService;

    public UserService(UserRepository userRepository, KeycloakService keycloakService) {
        this.userRepository = userRepository;
        this.keycloakService = keycloakService;
    }

    public UserDto createUser(UserDto dto) {
        String keycloakId = keycloakService.createKeycloakUser(dto.getUsername(), dto.getEmail(), dto.getRoles());
        User user = new User();
        user.setKeycloakId(keycloakId);
        user.setAddress(dto.getAddress());
        user.setBirthDate(dto.getBirthDate());
        user.setPhoneNumber(dto.getPhoneNumber());

        userRepository.save(user);

        dto.setKeycloakId(keycloakId);
        return dto;
    }
    public List<UserDto> getAllUsers() {
        return userRepository.findAll().stream().map(user -> {
            UserRepresentation kcUser = keycloakService.getUserById(user.getKeycloakId());
            List<String> roles = keycloakService.getUserRoles(user.getKeycloakId());

            UserDto dto = new UserDto();
            dto.setUsername(kcUser.getUsername());
            dto.setEmail(kcUser.getEmail());
            dto.setFirstName(kcUser.getFirstName());
            dto.setLastName(kcUser.getLastName());
            dto.setBirthDate(user.getBirthDate());
            dto.setPhoneNumber(user.getPhoneNumber());
            dto.setRoles(roles);

            return dto;
        }).collect(Collectors.toList());
    }
    public boolean emailExists(String email) {
        return userRepository.existsByEmail(email);
    }
}