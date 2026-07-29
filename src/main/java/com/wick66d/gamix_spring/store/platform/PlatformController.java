package com.wick66d.gamix_spring.store.platform;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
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
    public ResponseEntity<PlatformDTO> createPlatform(CreatePlatformDTO dto){
        return ResponseEntity.ok(platformService.createPlatform(dto));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/update-platform/{id}")
    public ResponseEntity<PlatformDTO> updatePlatform(@PathVariable Long id, @Valid @RequestBody UpdatePlatformDTO dto){
        PlatformDTO updatedPlatform = this.platformService.updatePlatform(id, dto);
        return ResponseEntity.status(HttpStatus.NO_CONTENT).body(updatedPlatform);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/delete-platform/{id}")
    public ResponseEntity<String> deletePlatform(@RequestBody Long id){
        this.platformService.deletePlatform(id);

        return ResponseEntity.noContent().build();
    }
}
