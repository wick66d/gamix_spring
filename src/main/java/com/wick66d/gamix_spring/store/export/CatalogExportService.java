package com.wick66d.gamix_spring.store.export;

import com.wick66d.gamix_spring.global_enums.ListingStatus;
import com.wick66d.gamix_spring.store.*;
import com.wick66d.gamix_spring.store.listing.repositories.ListingRepository;
import com.wick66d.gamix_spring.store.mapper.StoreSnapshotMapper;
import com.wick66d.gamix_spring.store.platform.PlatformRepository;
import com.wick66d.gamix_spring.store.product.ProductRepository;
import com.wick66d.gamix_spring.store.region.RegionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
class CatalogExportService implements CatalogExport {
    private final ProductRepository productRepository;
    private final PlatformRepository platformRepository;
    private final RegionRepository regionRepository;
    private final ListingRepository listingRepository;
    private final StoreSnapshotMapper snapshotMapper;

    CatalogExportService(ProductRepository productRepository, PlatformRepository platformRepository, RegionRepository regionRepository, ListingRepository listingRepository, StoreSnapshotMapper snapshotMapper) {
        this.productRepository = productRepository;
        this.platformRepository = platformRepository;
        this.regionRepository = regionRepository;
        this.listingRepository = listingRepository;
        this.snapshotMapper = snapshotMapper;
    }

    @Override
    public List<ListingSnapshot> activeListings() {
        return listingRepository.findAllByStatus(ListingStatus.ACTIVE).stream()
                .map(snapshotMapper::toListingSnapshot)
                .toList();
    }

    @Override
    public List<ProductSnapshot> products() {
        return productRepository.findAll().stream()
                .map(snapshotMapper::toProductSnapshot)
                .toList();
    }

    @Override
    public List<PlatformSnapshot> platforms() {
        return platformRepository.findAll().stream()
                .map(snapshotMapper::toPlatformSnapshot)
                .toList();
    }

    @Override
    public List<RegionSnapshot> regions() {
        return regionRepository.findAll().stream()
                .map(snapshotMapper::toRegionSnapshot)
                .toList();
    }
}


