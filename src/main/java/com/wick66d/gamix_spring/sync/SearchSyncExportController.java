package com.wick66d.gamix_spring.sync;

import com.wick66d.gamix_spring.global_enums.ListingStatus;
import com.wick66d.gamix_spring.store.listing.repositories.ListingRepository;
import com.wick66d.gamix_spring.store.mapper.StoreSnapshotMapper;
import com.wick66d.gamix_spring.store.platform.PlatformRepository;
import com.wick66d.gamix_spring.store.product.ProductRepository;
import com.wick66d.gamix_spring.store.region.RegionRepository;
import com.wick66d.gamix_spring.sync.snapshotDTOs.ListingSnapshotDTO;
import com.wick66d.gamix_spring.sync.snapshotDTOs.PlatformSnapshotDTO;
import com.wick66d.gamix_spring.sync.snapshotDTOs.ProductSnapshotDTO;
import com.wick66d.gamix_spring.sync.snapshotDTOs.RegionSnapshotDTO;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/internal/search-sync")
@RequiredArgsConstructor
public class SearchSyncExportController {
    private final ListingRepository listingRepository;
    private final ProductRepository productRepository;
    private final PlatformRepository platformRepository;
    private final RegionRepository regionRepository;
    private final StoreSnapshotMapper snapshotMapper;

    @GetMapping("/listings")
    public List<ListingSnapshotDTO> getListingsForSearch(){
        return listingRepository.findAllByStatus(ListingStatus.ACTIVE).stream().map(snapshotMapper::toListingSnapshot).toList();
    }

    @GetMapping("/products")
    public List<ProductSnapshotDTO> getProductsForSearch(){
        return productRepository.findAll().stream().map(snapshotMapper::toProductSnapshot).toList();
    }

    @GetMapping("/platforms")
    public List<PlatformSnapshotDTO> getPlatformsForSearch(){
        return platformRepository.findAll().stream().map(snapshotMapper::toPlatformSnapshot).toList();
    }

    @GetMapping("/regions")
    public List<RegionSnapshotDTO> getRegionsForSearch(){
        return regionRepository.findAll().stream().map(snapshotMapper::toRegionSnapshot).toList();
    }
}
