package fr.norsys.renthub.backend.clients.controller;

import fr.norsys.renthub.backend.clients.dtos.ClientDto;
import fr.norsys.renthub.backend.clients.service.ClientService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.PostMapping;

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
}