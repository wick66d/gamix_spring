package com.wick66d.gamix_spring.store;

import java.util.List;

public interface CatalogExport {
    List<ListingSnapshot> activeListings();

    List<ProductSnapshot> products();

    List<PlatformSnapshot> platforms();

    List<RegionSnapshot> regions();

}
