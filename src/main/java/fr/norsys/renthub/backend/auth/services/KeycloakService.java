package fr.norsys.renthub.backend.auth.services;

import fr.norsys.renthub.backend.auth.exceptions.KeycloakUserCreationException;
import jakarta.ws.rs.core.Response;
import org.keycloak.admin.client.Keycloak;
import org.keycloak.representations.idm.RoleRepresentation;
import org.keycloak.representations.idm.UserRepresentation;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class KeycloakService {

    @Value("${keycloak.realm}")
    private String realm;

    private final Keycloak keycloak;

    public KeycloakService(Keycloak keycloak) {
        this.keycloak = keycloak;
    }
    public String createKeycloakUser(String username, String email, List<String> roles) {
        UserRepresentation user = buildUser(username, email);

        try (Response response = keycloak.realm(realm).users().create(user)) {
            if (response.getStatus() != 201) {
                throw new KeycloakUserCreationException("Failed to create user in Keycloak. HTTP Status: " + response.getStatus());

            }

            String userId = extractUserIdFromLocationHeader(response.getHeaderString("Location"));

            assignRolesToUser(userId, roles);

            sendUpdatePasswordEmail(userId);

            return userId;
        }
    }


    private UserRepresentation buildUser(String username, String email) {
        UserRepresentation user = new UserRepresentation();
        user.setUsername(username);
        user.setEmail(email);
        user.setEnabled(true);
        return user;
    }

    private String extractUserIdFromLocationHeader(String locationHeader) {
        if (locationHeader == null || locationHeader.isEmpty()) {
            throw new KeycloakUserCreationException("Location header is missing from Keycloak create user response");
        }
        String[] parts = locationHeader.split("/");
        return parts[parts.length - 1];
    }

    private void assignRolesToUser(String userId, List<String> roles) {
        roles.forEach(roleName -> {
            RoleRepresentation roleRep = keycloak.realm(realm).roles().get(roleName).toRepresentation();
            keycloak.realm(realm).users().get(userId).roles().realmLevel().add(List.of(roleRep));
        });
    }

    private void sendUpdatePasswordEmail(String userId) {
        keycloak.realm(realm).users().get(userId).executeActionsEmail(List.of("UPDATE_PASSWORD"));
    }
    public UserRepresentation getUserById(String keycloakId) {
        return keycloak.realm(realm)
                .users()
                .get(keycloakId)
                .toRepresentation();
    }
    public List<String> getUserRoles(String keycloakId) {
        List<RoleRepresentation> roleReps = keycloak.realm(realm)
                .users()
                .get(keycloakId)
                .roles()
                .realmLevel()
                .listEffective();

        return roleReps.stream()
                .map(RoleRepresentation::getName)
                .toList();
    }


}
