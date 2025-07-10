package fr.norsys.renthub.backend.auth.services;

import fr.norsys.renthub.backend.auth.exceptions.KeycloakUserCreationException;
import jakarta.ws.rs.core.Response;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.keycloak.admin.client.Keycloak;
import org.keycloak.admin.client.resource.RealmResource;
import org.keycloak.admin.client.resource.RoleResource;
import org.keycloak.admin.client.resource.RoleScopeResource;
import org.keycloak.admin.client.resource.RolesResource;
import org.keycloak.admin.client.resource.UserResource;
import org.keycloak.admin.client.resource.UsersResource;
import org.keycloak.representations.idm.RoleRepresentation;
import org.keycloak.representations.idm.UserRepresentation;

import java.lang.reflect.Field;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;


class KeycloakServiceTest {

    private KeycloakService keycloakService;
    private Keycloak keycloak;
    private RealmResource realmResource;
    private UsersResource usersResource;
    private RolesResource rolesResource;
    private UserResource userResource;
    private RoleResource roleResource;
    private RoleScopeResource roleScopeResource;
    private Response response;

    @BeforeEach
    void setUp() throws NoSuchFieldException, IllegalAccessException {
        keycloak = mock(Keycloak.class);
        realmResource = mock(RealmResource.class);
        usersResource = mock(UsersResource.class);
        rolesResource = mock(RolesResource.class);
        userResource = mock(UserResource.class);
        roleResource = mock(RoleResource.class);
        roleScopeResource = mock(RoleScopeResource.class);
        response = mock(Response.class);
        when(keycloak.realm(anyString())).thenReturn(realmResource);
        when(realmResource.users()).thenReturn(usersResource);
        when(realmResource.roles()).thenReturn(rolesResource);
        when(usersResource.get(anyString())).thenReturn(userResource);
        when(userResource.roles()).thenReturn(mock(org.keycloak.admin.client.resource.RoleMappingResource.class));
        when(userResource.roles().realmLevel()).thenReturn(roleScopeResource);

        keycloakService = new KeycloakService(keycloak);
        Field realmField = KeycloakService.class.getDeclaredField("realm");
        realmField.setAccessible(true);
        realmField.set(keycloakService, "test-realm");
    }

    @Test
    void shouldCreateUserAndReturnId() {
        when(usersResource.create(any(UserRepresentation.class))).thenReturn(response);
        when(response.getStatus()).thenReturn(201);
        when(response.getHeaderString("Location")).thenReturn("http://keycloak/users/1234");

        RoleRepresentation roleRep = new RoleRepresentation();
        when(rolesResource.get(anyString())).thenReturn(roleResource);
        when(roleResource.toRepresentation()).thenReturn(roleRep);

        doNothing().when(userResource).executeActionsEmail(anyList());
        doNothing().when(roleScopeResource).add(anyList());

        String username = "user";
        String email = "mail@mail.com";
        List<String> roles = List.of("USER");

        String id = keycloakService.createKeycloakUser(username, email, roles);

        assertEquals("1234", id);
    }

    @Test
    void shouldThrowExceptionWhenStatusNot201() {
        when(usersResource.create(any(UserRepresentation.class))).thenReturn(response);
        when(response.getStatus()).thenReturn(400);
        RoleRepresentation roleRep = new RoleRepresentation();
        when(rolesResource.get(anyString())).thenReturn(roleResource);
        when(roleResource.toRepresentation()).thenReturn(roleRep);

        String username = "user";
        String email = "mail@mail.com";
        List<String> roles = List.of("USER");

        Exception ex = assertThrows(KeycloakUserCreationException.class, () ->
                keycloakService.createKeycloakUser(username, email, roles)
        );
        assertTrue(ex.getMessage().contains("Failed to create user"));
    }

    @Test
    void shouldThrowExceptionWhenLocationHeaderMissing() {
        when(usersResource.create(any(UserRepresentation.class))).thenReturn(response);
        when(response.getStatus()).thenReturn(201);
        when(response.getHeaderString("Location")).thenReturn(null);

        RoleRepresentation roleRep = new RoleRepresentation();
        when(rolesResource.get(anyString())).thenReturn(roleResource);
        when(roleResource.toRepresentation()).thenReturn(roleRep);

        String username = "user";
        String email = "mail@mail.com";
        List<String> roles = List.of("USER");

        Exception ex = assertThrows(KeycloakUserCreationException.class, () ->
                keycloakService.createKeycloakUser(username, email, roles)
        );
        assertTrue(ex.getMessage().contains("Location header is missing"));
    }

    @Test
    void shouldAssignMultipleRoles() {
        when(usersResource.create(any(UserRepresentation.class))).thenReturn(response);
        when(response.getStatus()).thenReturn(201);
        when(response.getHeaderString("Location")).thenReturn("http://keycloak/users/5678");

        RoleRepresentation roleRep = new RoleRepresentation();
        when(rolesResource.get(anyString())).thenReturn(roleResource);
        when(roleResource.toRepresentation()).thenReturn(roleRep);

        doNothing().when(userResource).executeActionsEmail(anyList());
        doNothing().when(roleScopeResource).add(anyList());

        String id = keycloakService.createKeycloakUser("user", "mail@mail.com", List.of("USER", "ADMIN"));

        assertEquals("5678", id);
        verify(rolesResource, times(2)).get(anyString());
    }

    @Test
    void shouldSendUpdatePasswordEmail() {
        when(usersResource.create(any(UserRepresentation.class))).thenReturn(response);
        when(response.getStatus()).thenReturn(201);
        when(response.getHeaderString("Location")).thenReturn("http://keycloak/users/9999");

        RoleRepresentation roleRep = new RoleRepresentation();
        when(rolesResource.get(anyString())).thenReturn(roleResource);
        when(roleResource.toRepresentation()).thenReturn(roleRep);

        doNothing().when(userResource).executeActionsEmail(anyList());
        doNothing().when(roleScopeResource).add(anyList());

        keycloakService.createKeycloakUser("user", "mail@mail.com", List.of("USER"));

        verify(userResource).executeActionsEmail(List.of("UPDATE_PASSWORD"));
    }
}