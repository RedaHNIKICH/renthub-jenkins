package fr.norsys.renthub.backend.clients.controller;

import fr.norsys.renthub.backend.clients.dtos.ClientDto;
import fr.norsys.renthub.backend.clients.service.ClientService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.GetMapping;
import java.util.Map;

@RestController
@RequestMapping("/v1/api/client")
@RequiredArgsConstructor
public class ClientController {

    private final ClientService clientService;

    @PostMapping("/individual/save")
    public ResponseEntity<ClientDto> saveIndividual(@RequestBody ClientDto clientDto) {
        ClientDto savedClient = clientService.saveIndividual(clientDto);
        return ResponseEntity.status(HttpStatus.CREATED).body(savedClient);
    }

    @PostMapping("/legal-entity/save")
    public ResponseEntity<ClientDto> saveLegalEntity(@RequestBody ClientDto clientDto) {
        ClientDto savedClient = clientService.saveLegalEntity(clientDto);
        return ResponseEntity.status(HttpStatus.CREATED).body(savedClient);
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

    @GetMapping("/individual/check-passport/{passport}")
    public ResponseEntity<Map<String, Object>> checkPassportAvailability(@PathVariable String passport) {
        boolean isAvailable = clientService.isPassportAvailable(passport);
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

    @GetMapping("/legal-entity/check-trade-register/{tradeRegister}")
    public ResponseEntity<Map<String, Object>> checkTradeRegisterAvailability(@PathVariable String tradeRegister) {
        boolean isAvailable = clientService.isTradeRegisterAvailable(tradeRegister);
        return ResponseEntity.ok(Map.of(
                "available", isAvailable,
                "tradeRegister", tradeRegister,
                "message", isAvailable ? "Trade Register is available" : "Trade Register already exists"
        ));
    }
}