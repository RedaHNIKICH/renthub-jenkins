package fr.norsys.renthub.backend.auth.contollers;

import com.fasterxml.jackson.databind.ObjectMapper;
import fr.norsys.renthub.backend.auth.controllers.UserController;
import fr.norsys.renthub.backend.auth.models.User;
import fr.norsys.renthub.backend.auth.repositories.UserRepository;
import fr.norsys.renthub.backend.auth.services.UserService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.security.test.context.support.WithMockUser;

import java.util.Arrays;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.times;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;

@WebMvcTest(UserController.class)
@AutoConfigureMockMvc(addFilters = false)
class UserControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UserService userService;

    @MockitoBean
    private UserRepository userRepository;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    @WithMockUser(roles = "ADMIN")
    void should_create_user_and_return_created() throws Exception {
        User user = new User();
        user.setUsername("testuser");
        user.setFirstName("testuser");
        user.setEmail("test@mail.com");

        User savedUser = new User();
        savedUser.setId(1L);
        savedUser.setUsername("testuser");
        savedUser.setFirstName("testuser");
        savedUser.setEmail("test@mail.com");

        when(userRepository.save(any(User.class))).thenReturn(savedUser);

        mockMvc.perform(post("/v1/api/user")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(user))
                        .with(csrf()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.firstName").value("testuser"))
                .andExpect(jsonPath("$.email").value("test@mail.com"));
    }
    
    @Test
    @WithMockUser(roles = "ADMIN")
    void should_return_list_of_users() throws Exception {
        User user1 = new User();
        user1.setId(1L);
        user1.setFirstName("Imane");
        user1.setLastName("Achir");
        user1.setEmail("imane@example.com");

        User user2 = new User();
        user2.setId(2L);
        user2.setFirstName("Mohamed");
        user2.setLastName("Benkirane");
        user2.setEmail("mohamed@example.com");

        List<User> users = Arrays.asList(user1, user2);
        when(userRepository.findAll()).thenReturn(users);

        mockMvc.perform(get("/v1/api/user"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].firstName").value("Imane"))
                .andExpect(jsonPath("$[1].firstName").value("Mohamed"));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void exportUsersToExcel_shouldReturnExcelFile() throws Exception {
        byte[] excelBytes = "test excel content".getBytes();
        when(userService.exportUsersToExcel()).thenReturn(excelBytes);

        mockMvc.perform(get("/v1/api/user/export/excel"))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", "application/octet-stream"))
                .andExpect(header().string("Content-Disposition", "attachment; filename=\"utilisateurs_" + java.time.LocalDate.now() + ".xlsx\""));

        verify(userService, times(1)).exportUsersToExcel();
    }

    @Test
    @WithMockUser(roles = "USER")
    void exportUsersToExcel_shouldWorkWithUserRole() throws Exception {
        when(userService.exportUsersToExcel()).thenReturn("test".getBytes());
        mockMvc.perform(get("/v1/api/user/export/excel"))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", "application/octet-stream"));
    }
}
