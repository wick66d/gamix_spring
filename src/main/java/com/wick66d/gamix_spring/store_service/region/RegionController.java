package com.wick66d.gamix_spring.store_service.region;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class RegionController {
    private final RegionService regionService;

    public RegionController(RegionService regionService) {
        this.regionService = regionService;
    }

    public ResponseEntity<RegionDTO> createRegion(@RequestBody CreateRegionDTO dto){
        return ResponseEntity.ok(regionService.createRegion(dto));
    }
}
