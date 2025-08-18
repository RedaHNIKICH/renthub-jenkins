package fr.norsys.renthub.backend.contracts.controller;

import fr.norsys.renthub.backend.contracts.dto.ContractListDto;
import fr.norsys.renthub.backend.contracts.service.ContractService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.startsWith;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = ContractController.class)
class ContractControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ContractService contractService;

    @Test
    @WithMockUser(roles = {"USER"})
    void getCurrentContracts_returnsList() throws Exception {
        ContractListDto dto = new ContractListDto();
        dto.setId(1L);
        dto.setReference("CTR-001");
        dto.setVersion(2);
        dto.setAuthorName("John Doe");
        dto.setCreatedAt(LocalDateTime.now());

        when(contractService.getCurrentContracts()).thenReturn(List.of(dto));

        mockMvc.perform(get("/v1/api/contract/current"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].reference", is("CTR-001")))
                .andExpect(jsonPath("$[0].version", is(2)))
                .andExpect(jsonPath("$[0].authorName", is("John Doe")));
    }

    @Test
    @WithMockUser(roles = {"USER"})
    void export_returnsExcel() throws Exception {
        when(contractService.getCurrentContracts()).thenReturn(List.of());

        mockMvc.perform(get("/v1/api/contract/export"))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition", containsString("contracts.xlsx")))
                .andExpect(header().string("Content-Type", startsWith("application/octet-stream")));
    }
}
