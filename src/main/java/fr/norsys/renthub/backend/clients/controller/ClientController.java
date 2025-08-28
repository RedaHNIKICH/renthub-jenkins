package fr.norsys.renthub.backend.clients.controller;

import fr.norsys.renthub.backend.clients.dtos.IndividualDto;
import fr.norsys.renthub.backend.clients.dtos.LegalEntityDto;
import fr.norsys.renthub.backend.clients.enums.LegalStatus;
import fr.norsys.renthub.backend.clients.service.ClientService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.GetMapping;
import java.util.List;
import java.util.Map;
import fr.norsys.renthub.backend.clients.dtos.ClientListDto;

@RestController
@RequestMapping("/v1/api/client")
@RequiredArgsConstructor
public class ClientController {

    private final ClientService clientService;

    @PostMapping("/individual/save")
    public ResponseEntity<IndividualDto> saveIndividual(@RequestBody IndividualDto individualDto) {
        IndividualDto savedClient = clientService.saveIndividual(individualDto);
        return ResponseEntity.status(HttpStatus.CREATED).body(savedClient);
    }

    @PostMapping("/legal-entity/save")
    public ResponseEntity<LegalEntityDto> saveLegalEntity(@RequestBody LegalEntityDto legalEntityDto) {
        LegalEntityDto savedClient = clientService.saveLegalEntity(legalEntityDto);
        return ResponseEntity.status(HttpStatus.CREATED).body(savedClient);
    }

    @PutMapping("/individual/update/{id}")
    public ResponseEntity<IndividualDto> updateIndividual(@PathVariable Long id, @RequestBody IndividualDto individualDto) {
        IndividualDto updatedClient = clientService.updateIndividual(id, individualDto);
        return ResponseEntity.ok(updatedClient);
    }

    @PutMapping("/legal-entity/update/{id}")
    public ResponseEntity<LegalEntityDto> updateLegalEntity(@PathVariable Long id, @RequestBody LegalEntityDto legalEntityDto) {
        LegalEntityDto updatedClient = clientService.updateLegalEntity(id, legalEntityDto);
        return ResponseEntity.ok(updatedClient);
    }

    @PutMapping("/archive/{id}")
    public ResponseEntity<Map<String, Object>> archiveClient(@PathVariable Long id) {
        Map<String, Object> response = clientService.archiveClient(id);
        return ResponseEntity.ok(response);
    }

    @PutMapping("/unarchive/{id}")
    public ResponseEntity<Map<String, Object>> unarchiveClient(@PathVariable Long id) {
        Map<String, Object> response = clientService.unarchiveClient(id);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/archived/individuals")
    public ResponseEntity<List<IndividualDto>> getArchivedIndividuals() {
        List<IndividualDto> archivedIndividuals = clientService.getArchivedIndividuals();
        return ResponseEntity.ok(archivedIndividuals);
    }

    @GetMapping("/archived/legal-entities")
    public ResponseEntity<List<LegalEntityDto>> getArchivedLegalEntities() {
        List<LegalEntityDto> archivedLegalEntities = clientService.getArchivedLegalEntities();
        return ResponseEntity.ok(archivedLegalEntities);
    }

    @GetMapping("/archived/all")
    public ResponseEntity<List<ClientListDto>> getArchivedClients() {
        List<ClientListDto> archivedClients = clientService.getArchivedClients();
        return ResponseEntity.ok(archivedClients);
    }


    @GetMapping("/individual/check-cin/{cin}")
    public ResponseEntity<Map<String, Object>> checkCinAvailability(@PathVariable String cin) {
        boolean isAvailable = clientService.isCinAvailable(cin);
        return ResponseEntity.ok(Map.of(
                "available", isAvailable,
                "cin", cin,
                "message", isAvailable ? "CIN is available" : "CIN already exists"
        ));
    }

    @GetMapping("/individual/check-cin/{cin}/exclude/{excludeId}")
    public ResponseEntity<Map<String, Object>> checkCinAvailabilityExcludingId(@PathVariable String cin, @PathVariable Long excludeId) {
        boolean isAvailable = clientService.isCinAvailableExcludingId(cin, excludeId);
        return ResponseEntity.ok(Map.of(
                "available", isAvailable,
                "cin", cin,
                "message", isAvailable ? "CIN is available" : "CIN already exists"
        ));
    }

    @GetMapping("/individual/check-passport/{passport}")
    public ResponseEntity<Map<String, Object>> checkPassportAvailability(@PathVariable String passport) {
        boolean isAvailable = clientService.isPassportAvailable(passport);
        return ResponseEntity.ok(Map.of(
                "available", isAvailable,
                "passport", passport,
                "message", isAvailable ? "Passport is available" : "Passport already exists"
        ));
    }

    @GetMapping("/individual/check-passport/{passport}/exclude/{excludeId}")
    public ResponseEntity<Map<String, Object>> checkPassportAvailabilityExcludingId(@PathVariable String passport, @PathVariable Long excludeId) {
        boolean isAvailable = clientService.isPassportAvailableExcludingId(passport, excludeId);
        return ResponseEntity.ok(Map.of(
                "available", isAvailable,
                "passport", passport,
                "message", isAvailable ? "Passport is available" : "Passport already exists"
        ));
    }

    @GetMapping("/legal-entity/check-tax-id/{taxId}")
    public ResponseEntity<Map<String, Object>> checkTaxIdAvailability(@PathVariable String taxId) {
        boolean isAvailable = clientService.isTaxIdAvailable(taxId);
        return ResponseEntity.ok(Map.of(
                "available", isAvailable,
                "taxId", taxId,
                "message", isAvailable ? "Tax ID is available" : "Tax ID already exists"
        ));
    }

    @GetMapping("/legal-entity/check-tax-id/{taxId}/exclude/{excludeId}")
    public ResponseEntity<Map<String, Object>> checkTaxIdAvailabilityExcludingId(@PathVariable String taxId, @PathVariable Long excludeId) {
        boolean isAvailable = clientService.isTaxIdAvailableExcludingId(taxId, excludeId);
        return ResponseEntity.ok(Map.of(
                "available", isAvailable,
                "taxId", taxId,
                "message", isAvailable ? "Tax ID is available" : "Tax ID already exists"
        ));
    }

    @GetMapping("/legal-entity/check-trade-register/{tradeRegister}")
    public ResponseEntity<Map<String, Object>> checkTradeRegisterAvailability(@PathVariable String tradeRegister) {
        boolean isAvailable = clientService.isTradeRegisterAvailable(tradeRegister);
        return ResponseEntity.ok(Map.of(
                "available", isAvailable,
                "tradeRegister", tradeRegister,
                "message", isAvailable ? "Trade Register is available" : "Trade Register already exists"
        ));
    }

    @GetMapping("/legal-entity/check-trade-register/{tradeRegister}/exclude/{excludeId}")
    public ResponseEntity<Map<String, Object>> checkTradeRegisterAvailabilityExcludingId(@PathVariable String tradeRegister, @PathVariable Long excludeId) {
        boolean isAvailable = clientService.isTradeRegisterAvailableExcludingId(tradeRegister, excludeId);
        return ResponseEntity.ok(Map.of(
                "available", isAvailable,
                "tradeRegister", tradeRegister,
                "message", isAvailable ? "Trade Register is available" : "Trade Register already exists"
        ));
    }

    @GetMapping("/individuals")
    public ResponseEntity<List<IndividualDto>> getAllIndividuals() {
        List<IndividualDto> individuals = clientService.getAllIndividuals();
        return ResponseEntity.ok(individuals);
    }

    @GetMapping("/legal-entities")
    public ResponseEntity<List<LegalEntityDto>> getAllLegalEntities() {
        List<LegalEntityDto> legalEntities = clientService.getAllLegalEntities();
        return ResponseEntity.ok(legalEntities);
    }

    @GetMapping("/by-legal-status/{legalStatus}")
    public ResponseEntity<Map<String, Object>> getClientsByLegalStatus(@PathVariable LegalStatus legalStatus) {
        Map<String, Object> clients = clientService.getClientsByLegalStatus(legalStatus);
        return ResponseEntity.ok(clients);
    }

    @GetMapping("/individual/{id}")
    public ResponseEntity<IndividualDto> getIndividualById(@PathVariable Long id) {
        IndividualDto individual = clientService.getIndividualById(id);
        return ResponseEntity.ok(individual);
    }

    @GetMapping("/legal-entity/{id}")
    public ResponseEntity<LegalEntityDto> getLegalEntityById(@PathVariable Long id) {
        LegalEntityDto legalEntity = clientService.getLegalEntityById(id);
        return ResponseEntity.ok(legalEntity);
    }

    @GetMapping("/all")
    public ResponseEntity<List<ClientListDto>> getAllClients() {
        return ResponseEntity.ok(clientService.getAllClients());
    }

    @GetMapping("/type/{id}")
    public ResponseEntity<Map<String, Object>> getClientTypeById(@PathVariable Long id) {
        String clientType = clientService.getClientTypeById(id);
        return ResponseEntity.ok(Map.of(
                "id", id,
                "type", clientType,
                "message", "Client type retrieved successfully"
        ));
    }

    @GetMapping("/count/total")
    public ResponseEntity<Map<String, Object>> getTotalClientsCount() {
        long count = clientService.getTotalActiveClientsCount();
        return ResponseEntity.ok(Map.of(
                "total", count,
                "message", "Total active clients count retrieved successfully"
        ));
    }

    @GetMapping("/count/individuals")
    public ResponseEntity<Map<String, Object>> getIndividualsCount() {
        long count = clientService.getActiveIndividualsCount();
        return ResponseEntity.ok(Map.of(
                "count", count,
                "type", "INDIVIDUAL",
                "message", "Active individuals count retrieved successfully"
        ));
    }

    @GetMapping("/count/legal-entities")
    public ResponseEntity<Map<String, Object>> getLegalEntitiesCount() {
        long count = clientService.getActiveLegalEntitiesCount();
        return ResponseEntity.ok(Map.of(
                "count", count,
                "type", "LEGAL_ENTITY",
                "message", "Active legal entities count retrieved successfully"
        ));
    }

    @GetMapping("/count/summary")
    public ResponseEntity<Map<String, Long>> getClientsCountSummary() {
        Map<String, Long> summary = clientService.getClientsCountSummary();
        return ResponseEntity.ok(summary);
    }
}