package fr.norsys.renthub.backend.auth.services;

import fr.norsys.renthub.backend.auth.dtos.UserDto;
import fr.norsys.renthub.backend.auth.models.User;
import fr.norsys.renthub.backend.auth.repositories.UserRepository;
import org.keycloak.representations.idm.UserRepresentation;
import org.springframework.stereotype.Service;
import fr.norsys.renthub.backend.auth.dtos.UserDto;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final KeycloakService keycloakService;

    public UserService(UserRepository userRepository, KeycloakService keycloakService) {
        this.userRepository = userRepository;
        this.keycloakService = keycloakService;
    }

    public UserDto createUser(UserDto dto) {
        String keycloakId = keycloakService.createKeycloakUser(dto.getUsername(), dto.getEmail(), dto.getRoles());
        User user = new User();
        user.setKeycloakId(keycloakId);
        user.setAddress(dto.getAddress());
        user.setBirthDate(dto.getBirthDate());
        user.setPhoneNumber(dto.getPhoneNumber());

        userRepository.save(user);

        dto.setKeycloakId(keycloakId);
        return dto;
    }
    
    public List<UserDto> getAllUsers() {
        return userRepository.findAll().stream().map(user -> {
            UserRepresentation kcUser = keycloakService.getUserById(user.getKeycloakId());
            List<String> roles = keycloakService.getUserRoles(user.getKeycloakId());

            UserDto dto = new UserDto();
            dto.setUsername(kcUser.getUsername());
            dto.setEmail(kcUser.getEmail());
            dto.setFirstName(kcUser.getFirstName());
            dto.setLastName(kcUser.getLastName());
            dto.setBirthDate(user.getBirthDate());
            dto.setPhoneNumber(user.getPhoneNumber());
            dto.setRoles(roles);

            return dto;
        }).collect(Collectors.toList());
    }
    
    public boolean emailExists(String email) {
        return userRepository.existsByEmail(email);
    }

    public byte[] exportUsersToExcel() throws IOException {
        List<User> users = userRepository.findAll();
        
        try (Workbook workbook = new XSSFWorkbook()) {
            Sheet sheet = workbook.createSheet("Utilisateurs");
            
            Row headerRow = sheet.createRow(0);
            String[] headers = {"Username", "Prénom", "Nom", "Email", "Rôles", "Téléphone", "Date de naissance", "Adresse"};
            
            for (int i = 0; i < headers.length; i++) {
                Cell cell = headerRow.createCell(i);
                cell.setCellValue(headers[i]);
            }
            
            DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd/MM/yyyy");
            int rowNum = 1;
            
            for (User user : users) {
                Row row = sheet.createRow(rowNum++);
                
                row.createCell(0).setCellValue(user.getUsername() != null ? user.getUsername() : "");
                row.createCell(1).setCellValue(user.getFirstName() != null ? user.getFirstName() : "");
                row.createCell(2).setCellValue(user.getLastName() != null ? user.getLastName() : "");
                row.createCell(3).setCellValue(user.getEmail() != null ? user.getEmail() : "");
                row.createCell(4).setCellValue(user.getRoles() != null ? String.join(", ", user.getRoles()) : "");
                row.createCell(5).setCellValue(user.getPhoneNumber() != null ? user.getPhoneNumber() : "");
                row.createCell(6).setCellValue(user.getBirthDate() != null ? user.getBirthDate().format(formatter) : "");
                row.createCell(7).setCellValue(user.getAddress() != null ? user.getAddress() : "");
            }
            
            for (int i = 0; i < headers.length; i++) {
                sheet.autoSizeColumn(i);
            }
            
            try (ByteArrayOutputStream outputStream = new ByteArrayOutputStream()) {
                workbook.write(outputStream);
                return outputStream.toByteArray();
            }
        }
    }
}