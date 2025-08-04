package fr.norsys.renthub.backend.auth.Repositories;

import fr.norsys.renthub.backend.auth.models.User;
import fr.norsys.renthub.backend.auth.repositories.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@ActiveProfiles("test")
@DisplayName("User Repository Tests")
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
        // Given
        User user = new User();
        user.setEmail("test@example.com");
        user.setKeycloakId(UUID.randomUUID().toString());
        user.setFirstName("Test");
        user.setLastName("User");
        userRepository.save(user);

        // When
        boolean exists = userRepository.existsByEmail("test@example.com");

        // Then
        assertThat(exists).isTrue();
    }

    @Test
    @DisplayName("Should return false when email does not exist")
    void shouldReturnFalseIfEmailDoesNotExist() {
        // Given - no user with this email exists

        // When
        boolean exists = userRepository.existsByEmail("unknown@example.com");

        // Then
        assertThat(exists).isFalse();
    }

    @Test
    @DisplayName("Should return false for null email")
    void shouldReturnFalseForNullEmail() {
        // When
        boolean exists = userRepository.existsByEmail(null);

        // Then
        assertThat(exists).isFalse();
    }

    @Test
    @DisplayName("Should return false for empty email")
    void shouldReturnFalseForEmptyEmail() {
        // When
        boolean exists = userRepository.existsByEmail("");

        // Then
        assertThat(exists).isFalse();
    }
}
