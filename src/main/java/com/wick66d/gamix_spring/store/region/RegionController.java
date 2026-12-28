package com.wick66d.gamix_spring.store.region;

import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/regions")
public class RegionController {
    private final RegionService regionService;

    public RegionController(RegionService regionService) {
        this.regionService = regionService;
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/create-region")
    public ResponseEntity<RegionDTO> createRegion(@Valid @RequestBody CreateRegionDTO dto) {
        return ResponseEntity.ok(regionService.createRegion(dto));
    }


    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/update-region/{id}")
    public ResponseEntity<RegionDTO> updateRegion(@PathVariable Long id, @Valid @RequestBody UpdateRegionDTO dto) {
        return ResponseEntity.ok(regionService.updateRegion(id, dto));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/delete-region/{id}")
    public ResponseEntity<String> deleteRegion(@PathVariable Long id) {
        this.regionService.deleteRegion(id);

        return ResponseEntity.noContent().build();
    }
}
