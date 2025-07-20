package fr.norsys.renthub.backend.vehicles.controller;

import fr.norsys.renthub.backend.vehicles.model.Image;
import fr.norsys.renthub.backend.vehicles.service.ImageService;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/v1/api/images")
@RequiredArgsConstructor
public class ImageController {

    private final ImageService imageService;

    @GetMapping("/vehicle/{vehicleId}")
    public ResponseEntity<List<Image>> getImagesByVehicleId(@PathVariable Long vehicleId) {
        List<Image> images = imageService.getImagesByVehicleId(vehicleId);
        return ResponseEntity.ok(images);
    }
}
