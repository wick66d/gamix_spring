package com.wick66d.gamix_spring.sync;

import com.wick66d.gamix_spring.sync.snapshotDTOs.ListingSnapshotDTO;
import com.wick66d.gamix_spring.sync.snapshotDTOs.PlatformSnapshotDTO;
import com.wick66d.gamix_spring.sync.snapshotDTOs.ProductSnapshotDTO;
import com.wick66d.gamix_spring.sync.snapshotDTOs.RegionSnapshotDTO;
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
                .body(new ParameterizedTypeReference<>() {
                });
    }

    public List<ProductSnapshotDTO> getAllProductsForSearch(){
        return restClient.get().uri("/internal/search-sync/products")
                .retrieve()
                .body(new ParameterizedTypeReference<>() {
                });
    }

    public List<PlatformSnapshotDTO> getAllPlatformsForSearch(){
        return restClient.get().uri("/internal/search-sync/platforms")
                .retrieve()
                .body(new ParameterizedTypeReference<>() {
                });
    }

    public List<RegionSnapshotDTO> getAllRegionsForSearch(){
        return restClient.get().uri("/internal/search-sync/regions")
                .retrieve()
                .body(new ParameterizedTypeReference<>() {
                });
    }
}
