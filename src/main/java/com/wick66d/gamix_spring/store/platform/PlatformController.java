package com.wick66d.gamix_spring.store.platform;

import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/platforms")
public class PlatformController {
    private final PlatformService platformService;

    public PlatformController(PlatformService platformService) {
        this.platformService = platformService;
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/create-platform")
    public ResponseEntity<PlatformDTO> createPlatform(@Valid @RequestBody CreatePlatformDTO dto) {
        return ResponseEntity.ok(platformService.createPlatform(dto));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/update-platform/{id}")
    public ResponseEntity<PlatformDTO> updatePlatform(@PathVariable Long id, @Valid @RequestBody UpdatePlatformDTO dto) {
        return ResponseEntity.ok(this.platformService.updatePlatform(id, dto));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/delete-platform/{id}")
    public ResponseEntity<String> deletePlatform(@PathVariable Long id) {
        this.platformService.deletePlatform(id);

        return ResponseEntity.noContent().build();
    }
}
