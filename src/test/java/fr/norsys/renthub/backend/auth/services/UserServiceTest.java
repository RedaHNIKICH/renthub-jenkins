package fr.norsys.renthub.backend.auth.services;

import fr.norsys.renthub.backend.auth.dtos.UserDto;
import fr.norsys.renthub.backend.auth.exceptions.KeycloakUserCreationException;
import fr.norsys.renthub.backend.auth.models.User;
import fr.norsys.renthub.backend.auth.repositories.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.times;


class UserServiceTest {

    private UserRepository userRepository;
    private KeycloakService keycloakService;
    private UserService userService;

    @BeforeEach
    void setUp() {
        userRepository = mock(UserRepository.class);
        keycloakService = mock(KeycloakService.class);
        userService = new UserService(userRepository, keycloakService);
    }

    @Test
    void should_create_user_and_return_dto() {
        UserDto dto = new UserDto();
        dto.setUsername("testuser");
        dto.setEmail("test@example.com");
        dto.setRoles(List.of("USER"));
        dto.setAddress("123 rue");
        dto.setBirthDate(LocalDate.of(2000, 1, 1));
        dto.setPhoneNumber("0600000000");

        when(keycloakService.createKeycloakUser(anyString(), anyString(), anyList()))
                .thenReturn("keycloak-id-123");
        UserDto result = userService.createUser(dto);

        assertEquals("keycloak-id-123", result.getKeycloakId());
        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(userCaptor.capture());
        assertEquals("keycloak-id-123", userCaptor.getValue().getKeycloakId());
        assertEquals("123 rue", userCaptor.getValue().getAddress());
    }

    @Test
    void should_create_user_with_multiple_roles() {
        UserDto dto = new UserDto();
        dto.setUsername("multiuser");
        dto.setEmail("multi@user.com");
        dto.setRoles(List.of("USER", "ADMIN"));

        when(keycloakService.createKeycloakUser(anyString(), anyString(), anyList()))
                .thenReturn("kc-id-123");
        when(userRepository.save(any(User.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        UserDto result = userService.createUser(dto);

        assertEquals("kc-id-123", result.getKeycloakId());
        assertEquals(List.of("USER", "ADMIN"), result.getRoles());
    }

    @Test
    void should_throw_exception_when_keycloak_fails() {
        UserDto dto = new UserDto();
        dto.setUsername("failuser");
        dto.setEmail("fail@user.com");
        dto.setRoles(List.of("USER"));

        when(keycloakService.createKeycloakUser(anyString(), anyString(), anyList()))
                .thenThrow(new KeycloakUserCreationException("Erreur Keycloak"));

        assertThrows(KeycloakUserCreationException.class, () -> userService.createUser(dto));
    }

    @Test
    void should_create_user_with_null_optional_fields() {
        UserDto dto = new UserDto();
        dto.setUsername("nulluser");
        dto.setEmail("null@user.com");
        dto.setRoles(List.of("USER"));
        dto.setAddress(null);
        dto.setBirthDate(null);
        dto.setPhoneNumber(null);

        when(keycloakService.createKeycloakUser(anyString(), anyString(), anyList()))
                .thenReturn("kc-id-123");
        when(userRepository.save(any(User.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        UserDto result = userService.createUser(dto);

        assertEquals("kc-id-123", result.getKeycloakId());
        assertNull(result.getAddress());
        assertNull(result.getBirthDate());
        assertNull(result.getPhoneNumber());
    }

    @Test
    void should_export_users_to_excel() throws Exception {
        User user1 = new User();
        user1.setId(1L);
        user1.setUsername("user1");
        user1.setFirstName("Jean");
        user1.setLastName("Dupont");
        user1.setEmail("jean@example.com");
        user1.setRoles(Set.of("USER", "ADMIN"));
        user1.setPhoneNumber("0600000001");
        user1.setBirthDate(LocalDate.of(1990, 1, 1));
        user1.setAddress("123 Rue de la Paix");

        User user2 = new User();
        user2.setId(2L);
        user2.setUsername("user2");
        user2.setFirstName("Marie");
        user2.setLastName("Martin");
        user2.setEmail("marie@example.com");
        user2.setRoles(Set.of("USER"));
        user2.setPhoneNumber("0600000002");
        user2.setBirthDate(LocalDate.of(1985, 5, 15));
        user2.setAddress("456 Avenue des Champs");

        List<User> users = List.of(user1, user2);
        when(userRepository.findAll()).thenReturn(users);

        byte[] result = userService.exportUsersToExcel();

        assertNotNull(result);
        assertTrue(result.length > 0);
        verify(userRepository, times(1)).findAll();
    }
}