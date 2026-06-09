package com.wick66d.gamix_spring.sync_service;

import com.wick66d.gamix_spring.sync_service.snapshotDTOs.ListingSnapshotDTO;
import com.wick66d.gamix_spring.sync_service.snapshotDTOs.PlatformSnapshotDTO;
import com.wick66d.gamix_spring.sync_service.snapshotDTOs.ProductSnapshotDTO;
import com.wick66d.gamix_spring.sync_service.snapshotDTOs.RegionSnapshotDTO;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.List;

@Component
public class StoreClient {
    private final RestClient restClient;


    public StoreClient(RestClient.Builder builder) {
        this.restClient = builder
                .baseUrl("http://localhost:8080")
                .build();
    }

    public List<ListingSnapshotDTO> getAllListingsForSearch(){
        return restClient.get().uri("/internal/search-sync/listings")
                .retrieve()
                .body(new ParameterizedTypeReference<List<ListingSnapshotDTO>>() {});
    }

    public List<ProductSnapshotDTO> getAllProductsForSearch(){
        return restClient.get().uri("/internal/search-sync/products")
                .retrieve()
                .body(new ParameterizedTypeReference<List<ProductSnapshotDTO>>() {});
    }

    public List<PlatformSnapshotDTO> getAllPlatformsForSearch(){
        return restClient.get().uri("/internal/search-sync/platforms")
                .retrieve()
                .body(new ParameterizedTypeReference<List<PlatformSnapshotDTO>>() {});
    }

    public List<RegionSnapshotDTO> getAllRegionsForSearch(){
        return restClient.get().uri("/internal/search-sync/regions")
                .retrieve()
                .body(new ParameterizedTypeReference<List<RegionSnapshotDTO>>() {});
    }
}
