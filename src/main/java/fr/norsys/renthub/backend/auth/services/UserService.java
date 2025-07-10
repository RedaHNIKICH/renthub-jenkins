package fr.norsys.renthub.backend.auth.services;

import fr.norsys.renthub.backend.auth.dtos.UserDto;
import fr.norsys.renthub.backend.auth.models.User;
import fr.norsys.renthub.backend.auth.repositories.UserRepository;
import org.springframework.stereotype.Service;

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
}