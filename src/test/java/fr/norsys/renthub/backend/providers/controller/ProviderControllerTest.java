package fr.norsys.renthub.backend.providers.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import fr.norsys.renthub.backend.providers.dto.ProviderDto;
import fr.norsys.renthub.backend.providers.exceptions.ProviderEmailExistsException;
import fr.norsys.renthub.backend.providers.exceptions.ProviderPhoneExistsException;
import fr.norsys.renthub.backend.providers.service.ProviderService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.doThrow;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import java.util.Arrays;
import java.util.List;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;

@ExtendWith(MockitoExtension.class)
@DisplayName("Provider Controller Tests")
class ProviderControllerTest {

    private MockMvc mockMvc;

    @Mock
    private ProviderService providerService;

    @InjectMocks
    private ProviderController providerController;

    private ObjectMapper objectMapper;
    private ProviderDto providerDto;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(providerController).build();
        objectMapper = new ObjectMapper();
        objectMapper.findAndRegisterModules();

        providerDto = ProviderDto.builder()
                .id(1L)
                .name("Atlas Garage")
                .address("Sidi Ghanem Industrial Zone")
                .email("contact@atlasgarage.ma")
                .phone("+212661234567")
                .build();
    }

    @Test
    @DisplayName("Should create provider successfully - ADMIN")
    @WithMockUser(roles = "ADMIN")
    void shouldCreateProviderSuccessfully() throws Exception {
        when(providerService.saveProvider(any(ProviderDto.class))).thenReturn(providerDto);

        mockMvc.perform(post("/v1/api/provider/save")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(providerDto)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1L))
                .andExpect(jsonPath("$.name").value("Atlas Garage"))
                .andExpect(jsonPath("$.email").value("contact@atlasgarage.ma"))
                .andExpect(jsonPath("$.phone").value("+212661234567"));

        verify(providerService, times(1)).saveProvider(any(ProviderDto.class));
    }

    @Test
    @DisplayName("Should check if email exists - USER")
    @WithMockUser(roles = "USER")
    void shouldCheckEmailExistsAsUser() throws Exception {
        String email = "contact@atlasgarage.ma";
        when(providerService.existsByEmail(email)).thenReturn(true);

        mockMvc.perform(get("/v1/api/provider/check-email")
                        .param("email", email))
                .andExpect(status().isOk())
                .andExpect(content().string("true"));

        verify(providerService, times(1)).existsByEmail(email);
    }

    @Test
    @DisplayName("Should check if email exists - ADMIN")
    @WithMockUser(roles = "ADMIN")
    void shouldCheckEmailExistsAsAdmin() throws Exception {
        String email = "nonexistent@test.com";
        when(providerService.existsByEmail(email)).thenReturn(false);

        mockMvc.perform(get("/v1/api/provider/check-email")
                        .param("email", email))
                .andExpect(status().isOk())
                .andExpect(content().string("false"));

        verify(providerService, times(1)).existsByEmail(email);
    }

    @Test
    @DisplayName("Should check if phone exists - USER")
    @WithMockUser(roles = "USER")
    void shouldCheckPhoneExistsAsUser() throws Exception {
        String phone = "+212661234567";
        when(providerService.existsByPhone(phone)).thenReturn(true);

        mockMvc.perform(get("/v1/api/provider/check-phone")
                        .param("phone", phone))
                .andExpect(status().isOk())
                .andExpect(content().string("true"));

        verify(providerService, times(1)).existsByPhone(phone);
    }

    @Test
    @DisplayName("Should check if phone exists - ADMIN")
    @WithMockUser(roles = "ADMIN")
    void shouldCheckPhoneExistsAsAdmin() throws Exception {
        String phone = "+212699999999";
        when(providerService.existsByPhone(phone)).thenReturn(false);

        mockMvc.perform(get("/v1/api/provider/check-phone")
                        .param("phone", phone))
                .andExpect(status().isOk())
                .andExpect(content().string("false"));

        verify(providerService, times(1)).existsByPhone(phone);
    }

    @Test
    @DisplayName("Should handle missing parameters")
    @WithMockUser(roles = "USER")
    void shouldHandleMissingParameters() throws Exception {
        mockMvc.perform(get("/v1/api/provider/check-email"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(get("/v1/api/provider/check-phone"))
                .andExpect(status().isBadRequest());

        verify(providerService, never()).existsByEmail(anyString());
        verify(providerService, never()).existsByPhone(anyString());
    }

    @Test
    @DisplayName("Should get all providers - USER")
    @WithMockUser(roles = "USER")
    void shouldGetAllProvidersAsUser() throws Exception {
        List<ProviderDto> providers = Arrays.asList(providerDto);
        when(providerService.getAllProviders()).thenReturn(providers);

        mockMvc.perform(get("/v1/api/provider/list"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1L))
                .andExpect(jsonPath("$[0].name").value("Atlas Garage"))
                .andExpect(jsonPath("$[0].email").value("contact@atlasgarage.ma"));

        verify(providerService, times(1)).getAllProviders();
    }

    @Test
    @DisplayName("Should get all providers - ADMIN")
    @WithMockUser(roles = "ADMIN")
    void shouldGetAllProvidersAsAdmin() throws Exception {
        List<ProviderDto> providers = Arrays.asList(providerDto);
        when(providerService.getAllProviders()).thenReturn(providers);

        mockMvc.perform(get("/v1/api/provider/list"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1L))
                .andExpect(jsonPath("$[0].name").value("Atlas Garage"));

        verify(providerService, times(1)).getAllProviders();
    }

    @Test
    @DisplayName("Should get empty providers list")
    @WithMockUser(roles = "USER")
    void shouldGetEmptyProvidersList() throws Exception {
        when(providerService.getAllProviders()).thenReturn(Arrays.asList());

        mockMvc.perform(get("/v1/api/provider/list"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$").isEmpty());

        verify(providerService, times(1)).getAllProviders();
    }

    @Test
    @DisplayName("Should create provider with minimal data")
    @WithMockUser(roles = "ADMIN")
    void shouldCreateProviderWithMinimalData() throws Exception {
        ProviderDto minimalProvider = ProviderDto.builder()
                .name("Auto Service")
                .address("Street 123")
                .email("service@auto.ma")
                .phone("+212661111111")
                .build();

        when(providerService.saveProvider(any(ProviderDto.class))).thenReturn(minimalProvider);

        mockMvc.perform(post("/v1/api/provider/save")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(minimalProvider)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Auto Service"))
                .andExpect(jsonPath("$.email").value("service@auto.ma"));

        verify(providerService, times(1)).saveProvider(any(ProviderDto.class));
    }

    @Test
    @DisplayName("Should archive provider successfully")
    @WithMockUser(roles = "ADMIN")
    void shouldArchiveProviderSuccessfully() throws Exception {
        when(providerService.archiveProvider(1L)).thenReturn(providerDto);

        mockMvc.perform(put("/v1/api/provider/1/archive")
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Provider archived successfully"))
                .andExpect(jsonPath("$.success").value(true));

        verify(providerService, times(1)).archiveProvider(1L);
    }

    @Test
    @DisplayName("Should return 404 when archiving non-existent provider")
    @WithMockUser(roles = "ADMIN")
    void shouldReturn404WhenArchivingNonExistentProvider() throws Exception {
        doThrow(new fr.norsys.renthub.backend.providers.exceptions.ProviderNotFoundException("Provider not found with ID 999"))
                .when(providerService).archiveProvider(999L);

        mockMvc.perform(put("/v1/api/provider/999/archive")
                        .with(csrf()))
                .andExpect(status().isNotFound());

        verify(providerService, times(1)).archiveProvider(999L);
    }

    @Test
    @DisplayName("Should delete provider successfully")
    @WithMockUser(roles = "ADMIN")
    void shouldDeleteProviderSuccessfully() throws Exception {
        mockMvc.perform(delete("/v1/api/provider/1/delete")
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Provider deleted successfully"))
                .andExpect(jsonPath("$.success").value(true));

        verify(providerService, times(1)).deleteProvider(1L);
    }

    @Test
    @DisplayName("Should return 404 when deleting non-existent provider")
    @WithMockUser(roles = "ADMIN")
    void shouldReturn404WhenDeletingNonExistentProvider() throws Exception {
        doThrow(new fr.norsys.renthub.backend.providers.exceptions.ProviderNotFoundException("Provider not found with ID 999"))
                .when(providerService).deleteProvider(999L);

        mockMvc.perform(delete("/v1/api/provider/999/delete")
                        .with(csrf()))
                .andExpect(status().isNotFound());

        verify(providerService, times(1)).deleteProvider(999L);
    }

    @Test
    @DisplayName("Should restore provider successfully")
    @WithMockUser(roles = "ADMIN")
    void shouldRestoreProviderSuccessfully() throws Exception {
        when(providerService.restoreProvider(1L)).thenReturn(providerDto);

        mockMvc.perform(put("/v1/api/provider/1/restore")
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Provider restored successfully"))
                .andExpect(jsonPath("$.success").value(true));

        verify(providerService, times(1)).restoreProvider(1L);
    }

    @Test
    @DisplayName("Should return 404 when restoring non-existent provider")
    @WithMockUser(roles = "ADMIN")
    void shouldReturn404WhenRestoringNonExistentProvider() throws Exception {
        doThrow(new fr.norsys.renthub.backend.providers.exceptions.ProviderNotFoundException("Provider not found with ID 999"))
                .when(providerService).restoreProvider(999L);

        mockMvc.perform(put("/v1/api/provider/999/restore")
                        .with(csrf()))
                .andExpect(status().isNotFound());

        verify(providerService, times(1)).restoreProvider(999L);
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void exportProvidersToExcel_shouldReturnExcelFile() throws Exception {
        byte[] excelBytes = "test excel content".getBytes();
        when(providerService.exportProvidersToExcel()).thenReturn(excelBytes);

        mockMvc.perform(get("/v1/api/provider/export/excel"))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", "application/octet-stream"))
                .andExpect(header().string("Content-Disposition", "attachment; filename=\"providers.xlsx\""));

        verify(providerService, times(1)).exportProvidersToExcel();
    }

    @Test
    @WithMockUser(roles = "USER")
    void exportProvidersToExcel_shouldAllowUserAccess() throws Exception {
        byte[] excelBytes = "test excel content".getBytes();
        when(providerService.exportProvidersToExcel()).thenReturn(excelBytes);

        mockMvc.perform(get("/v1/api/provider/export/excel"))
                .andExpect(status().isOk());

        verify(providerService, times(1)).exportProvidersToExcel();
    }
}