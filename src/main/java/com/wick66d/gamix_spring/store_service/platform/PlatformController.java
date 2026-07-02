package com.wick66d.gamix_spring.store_service.platform;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/platforms")
public class PlatformController {
    private final PlatformService platformService;

    public PlatformController(PlatformService platformService) {
        this.platformService = platformService;
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/create-platform")
    public ResponseEntity<PlatformDTO> CreatePlatform(CreatePlatformDTO dto){
        return ResponseEntity.ok(platformService.createPlatform(dto));
    }
}
