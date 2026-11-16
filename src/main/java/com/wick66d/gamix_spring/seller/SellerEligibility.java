package com.wick66d.gamix_spring.seller;

import java.util.UUID;

public interface SellerEligibility {
    void requireVerifiedSeller(UUID sellerId);

    boolean canSell(UUID sellerId);
}
