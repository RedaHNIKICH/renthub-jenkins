package fr.norsys.renthub.backend.rentals.dto;

import java.time.LocalDateTime;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class RentalExtensionRequest {
	private LocalDateTime newEndDate;
}


