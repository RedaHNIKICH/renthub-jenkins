package fr.norsys.renthub.backend.rentals.dto;

import fr.norsys.renthub.backend.rentals.enums.RentalStatus;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class StatusUpdateRequest {
    private Long rentalId;
    private RentalStatus newStatus;
}