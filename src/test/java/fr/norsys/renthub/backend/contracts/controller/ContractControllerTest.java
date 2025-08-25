package fr.norsys.renthub.backend.contracts.controller;

import fr.norsys.renthub.backend.contracts.dto.ContractDto;
import fr.norsys.renthub.backend.contracts.dto.ContractListDto;
import fr.norsys.renthub.backend.contracts.service.ContractService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.startsWith;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.junit.jupiter.api.Assertions.*;

@WebMvcTest(ContractController.class)
class ContractControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ContractService contractService;

    private ContractDto contractDto;

    @BeforeEach
    void setUp() {
        contractDto = new ContractDto();
        contractDto.setId(1L);
        contractDto.setReference("RENT-2023-1");
        contractDto.setVersion(1);
        contractDto.setAuthorName("John Doe");
        contractDto.setCreatedAt(LocalDateTime.now());
        contractDto.setFileName("RENT-2023-1.pdf");
    }

    @Test
    void getById_shouldReturnContract_whenIdExists() {
        when(contractService.getById(1L)).thenReturn(contractDto);

        ResponseEntity<ContractDto> response = new ContractController(contractService).getById(1L);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(1L, response.getBody().getId());
        verify(contractService).getById(1L);
    }

    @Test
    void getById_shouldThrowNotFound_whenIdDoesNotExist() {
        when(contractService.getById(999L))
                .thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND, "Contract not found"));

        ResponseStatusException exception = assertThrows(ResponseStatusException.class, () -> {
            new ContractController(contractService).getById(999L);
        });

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
        assertEquals("Contract not found", exception.getReason());
        verify(contractService).getById(999L);
    }

    @Test
    void generate_shouldReturnCreatedContract_whenRentalIdExists() {
        when(contractService.generateForRental(1L)).thenReturn(contractDto);

        ResponseEntity<ContractDto> response = new ContractController(contractService).generate(1L);

        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(1L, response.getBody().getId());
        verify(contractService).generateForRental(1L);
    }

    @Test
    void generate_shouldThrowNotFound_whenRentalIdDoesNotExist() {
        when(contractService.generateForRental(999L))
                .thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND, "Rental not found"));

        ResponseStatusException exception = assertThrows(ResponseStatusException.class, () -> {
            new ContractController(contractService).generate(999L);
        });

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
        assertEquals("Rental not found", exception.getReason());
        verify(contractService).generateForRental(999L);
    }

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

    @Test
    @WithMockUser(roles = {"USER"})
    void archive_shouldReturnNoContent_whenContractExists() throws Exception {
        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/v1/api/contract/archive/1")
                .with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf()))
                .andExpect(status().isNoContent());
        verify(contractService).archiveContract(1L);
    }

    @Test
    @WithMockUser(roles = {"USER"})
    void archive_shouldReturnNotFound_whenContractDoesNotExist() throws Exception {
        org.mockito.Mockito.doThrow(new ResponseStatusException(HttpStatus.NOT_FOUND, "Contract not found"))
                .when(contractService).archiveContract(999L);
        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/v1/api/contract/archive/999")
                .with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf()))
                .andExpect(status().isNotFound());
        verify(contractService).archiveContract(999L);
    }

    @Test
    @WithMockUser(roles = {"USER"})
    void getArchivedContracts_shouldReturnArchivedList() throws Exception {
        ContractListDto dto = new ContractListDto();
        dto.setId(1L);
        dto.setReference("ARCH-001");
        dto.setVersion(2);
        dto.setAuthorName("John Doe");
        dto.setCreatedAt(LocalDateTime.now());
        when(contractService.getArchivedContracts()).thenReturn(List.of(dto));
        mockMvc.perform(get("/v1/api/contract/archived"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].reference", is("ARCH-001")))
                .andExpect(jsonPath("$[0].version", is(2)))
                .andExpect(jsonPath("$[0].authorName", is("John Doe")));
    }

    @Test
    @WithMockUser(roles = {"USER"})
    void restoreContract_shouldReturnNoContent_whenContractExists() throws Exception {
        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put("/v1/api/contract/restore/1")
                .with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf()))
                .andExpect(status().isNoContent());
        verify(contractService).restoreContract(1L);
    }

    @Test
    @WithMockUser(roles = {"USER"})
    void restoreContract_shouldReturnNotFound_whenContractDoesNotExist() throws Exception {
        org.mockito.Mockito.doThrow(new ResponseStatusException(HttpStatus.NOT_FOUND, "Contract not found"))
                .when(contractService).restoreContract(999L);
        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put("/v1/api/contract/restore/999")
                .with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf()))
                .andExpect(status().isNotFound());
        verify(contractService).restoreContract(999L);
    }

    @Test
    @WithMockUser(roles = {"USER"})
    void deleteContract_shouldReturnNoContent_whenContractExists() throws Exception {
        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete("/v1/api/contract/1")
                .with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf()))
                .andExpect(status().isNoContent());
        verify(contractService).deleteContract(1L);
    }

    @Test
    @WithMockUser(roles = {"USER"})
    void deleteContract_shouldReturnNotFound_whenContractDoesNotExist() throws Exception {
        org.mockito.Mockito.doThrow(new ResponseStatusException(HttpStatus.NOT_FOUND, "Contract not found"))
                .when(contractService).deleteContract(999L);
        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete("/v1/api/contract/999")
                .with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf()))
                .andExpect(status().isNotFound());
        verify(contractService).deleteContract(999L);
    }

    @Test
    void download_shouldReturnFileBytes_whenIdExists() throws Exception {
        byte[] fileContent = "PDF content".getBytes();
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_PDF);
        headers.setContentDispositionFormData("attachment", "test.pdf");
        ResponseEntity<byte[]> expectedResponse = new ResponseEntity<>(fileContent, headers, HttpStatus.OK);

        when(contractService.downloadContractFile(1L)).thenReturn(expectedResponse);

        ResponseEntity<byte[]> response = new ContractController(contractService).download(1L);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(fileContent.length, response.getBody().length);
        assertEquals(MediaType.APPLICATION_PDF, response.getHeaders().getContentType());
        verify(contractService).downloadContractFile(1L);
    }

    @Test
    void download_shouldThrowException_whenIdDoesNotExist() throws Exception {
        when(contractService.downloadContractFile(999L))
                .thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND, "Contract not found"));

        ResponseStatusException exception = assertThrows(ResponseStatusException.class, () -> {
            new ContractController(contractService).download(999L);
        });

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
        assertEquals("Contract not found", exception.getReason());
        verify(contractService).downloadContractFile(999L);
    }

    @Test
    @WithMockUser(roles = {"USER"})
    void download_withMockMvc_shouldReturnFileBytes() throws Exception {
        byte[] fileContent = "PDF content".getBytes();
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_PDF);
        headers.setContentDispositionFormData("attachment", "test.pdf");
        ResponseEntity<byte[]> expectedResponse = new ResponseEntity<>(fileContent, headers, HttpStatus.OK);

        when(contractService.downloadContractFile(1L)).thenReturn(expectedResponse);

        mockMvc.perform(get("/v1/api/contract/download/1"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF))
                .andExpect(header().string("Content-Disposition", containsString("test.pdf")))
                .andExpect(content().bytes(fileContent));
    }

    @Test
    @WithMockUser(roles = {"USER"})
    void shouldReturnContractCount() throws Exception {
        when(contractService.countContracts()).thenReturn(5L);
        mockMvc.perform(get("/v1/api/contract/count"))
                .andExpect(status().isOk())
                .andExpect(content().string("5"));
        verify(contractService).countContracts();
    }

    @Test
    @WithMockUser(roles = {"USER"})
    void shouldReturnArchivedContractCount() throws Exception {
        when(contractService.countArchivedContracts()).thenReturn(2L);
        mockMvc.perform(get("/v1/api/contract/count/archived"))
                .andExpect(status().isOk())
                .andExpect(content().string("2"));
        verify(contractService).countArchivedContracts();
    }

    @Test
    @WithMockUser(roles = {"USER"})
    void shouldReturnContractDetailById() throws Exception {
        var dto = new fr.norsys.renthub.backend.contracts.dto.ContractDetailDto();
        dto.setId(4L);
        dto.setReference("RENT-2025-4");
        dto.setVersion(1);
        dto.setAuthorName("John Doe");
        dto.setCreatedAt(java.time.LocalDateTime.of(2025, 8, 19, 12, 0));
        dto.setFileName("RENT-2025-4.pdf");
        dto.setIsArchived(false);
        dto.setStatus(fr.norsys.renthub.backend.contracts.enums.ContractStatus.ACTIVE);
        dto.setRentalId(3L);
        dto.setRentalStartDate(java.time.LocalDateTime.of(2025, 8, 20, 10, 0));
        dto.setRentalEndDate(java.time.LocalDateTime.of(2025, 8, 25, 10, 0));
        dto.setTotalAmount(java.math.BigDecimal.valueOf(5000));
        dto.setClientId(2L);
        dto.setClientName("Alice Smith");
        dto.setClientType("INDIVIDUAL");
        dto.setClientPhone("0600000000");
        dto.setClientEmail("alice.smith@example.com");
        dto.setClientIdentifier("AB123456");
        dto.setVehicleBrand("Audi");
        dto.setVehicleModel("RS7");
        dto.setVehiclePlateNumber("1234-AB-56");
        dto.setVehicleColor("Noir");
        dto.setVehicleYear(2025);

        when(contractService.getContractDetailById(4L)).thenReturn(dto);

        mockMvc.perform(get("/v1/api/contract/4/detail"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(4))
                .andExpect(jsonPath("$.reference").value("RENT-2025-4"))
                .andExpect(jsonPath("$.authorName").value("John Doe"))
                .andExpect(jsonPath("$.clientName").value("Alice Smith"))
                .andExpect(jsonPath("$.vehicleBrand").value("Audi"));
        verify(contractService).getContractDetailById(4L);
    }

    @Test
    @WithMockUser(roles = {"USER"})
    void shouldReturn404WhenContractDetailNotFound() throws Exception {
        when(contractService.getContractDetailById(999L)).thenThrow(new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.NOT_FOUND, "Contract not found"));
        mockMvc.perform(get("/v1/api/contract/999/detail"))
                .andExpect(status().isNotFound());
        verify(contractService).getContractDetailById(999L);
    }

    @Test
    @WithMockUser(roles = {"USER"})
    void getContractsByRentalId_shouldReturnListWithStatus() throws Exception {
        ContractListDto dto1 = new ContractListDto();
        dto1.setId(1L);
        dto1.setReference("CTR-1");
        dto1.setVersion(1);
        dto1.setAuthorName("John Doe");
        dto1.setCreatedAt(LocalDateTime.now());
        dto1.setStatus("ACTIVE");

        ContractListDto dto2 = new ContractListDto();
        dto2.setId(2L);
        dto2.setReference("CTR-2");
        dto2.setVersion(2);
        dto2.setAuthorName("John Doe");
        dto2.setCreatedAt(LocalDateTime.now());
        dto2.setStatus("CANCELLED");

        when(contractService.getContractsByRentalId(5L)).thenReturn(List.of(dto1, dto2));

        mockMvc.perform(get("/v1/api/contract/by-rental/5"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].reference", is("CTR-1")))
                .andExpect(jsonPath("$[0].status", is("ACTIVE")))
                .andExpect(jsonPath("$[1].reference", is("CTR-2")))
                .andExpect(jsonPath("$[1].status", is("CANCELLED")));
        verify(contractService).getContractsByRentalId(5L);
    }
}