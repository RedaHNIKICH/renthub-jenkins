package fr.norsys.renthub.backend.auth.Repositories;

import fr.norsys.renthub.backend.auth.models.User;
import fr.norsys.renthub.backend.auth.repositories.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Transactional
public class UserRepositoryTest {

    @Autowired
    private UserRepository userRepository;

    @BeforeEach
    void cleanUp() {
        userRepository.deleteAll();
    }

    @Test
    @DisplayName("Should return true when email exists")
    void shouldReturnTrueIfEmailExists() {
        User user = new User();
        user.setEmail("test@example.com");
        user.setUsername("testuser");
        user.setKeycloakId(UUID.randomUUID().toString());
        user.setFirstName("Test");
        user.setLastName("User");
        userRepository.save(user);
        boolean exists = userRepository.existsByEmail("test@example.com");
        assertThat(exists).isTrue();
    }

    @Test
    @DisplayName("Should return false when email does not exist")
    void shouldReturnFalseIfEmailDoesNotExist() {
        boolean exists = userRepository.existsByEmail("unknown@example.com");
        assertThat(exists).isFalse();
    }

    @Test
    @DisplayName("Should return false for null email")
    void shouldReturnFalseForNullEmail() {
        boolean exists = userRepository.existsByEmail(null);
        assertThat(exists).isFalse();
    }

    @Test
    @DisplayName("Should return false for empty email")
    void shouldReturnFalseForEmptyEmail() {
        boolean exists = userRepository.existsByEmail("");
        assertThat(exists).isFalse();
    }
}
