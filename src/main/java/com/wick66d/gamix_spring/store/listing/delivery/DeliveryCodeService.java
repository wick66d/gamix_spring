package com.wick66d.gamix_spring.store.listing.delivery;

import com.wick66d.gamix_spring.exception.DeliveryCodeNotFoundException;
import com.wick66d.gamix_spring.exception.DuplicateDeliveryCodeException;
import com.wick66d.gamix_spring.exception.InvalidListingTransitionException;
import com.wick66d.gamix_spring.exception.ListingNotFoundException;
import com.wick66d.gamix_spring.seller.SellerEligibility;
import com.wick66d.gamix_spring.store.ListingType;
import com.wick66d.gamix_spring.store.events.ListingInventoryChangedEvent;
import com.wick66d.gamix_spring.store.listing.entities.Listing;
import com.wick66d.gamix_spring.store.listing.repositories.ListingRepository;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.*;

@Service
public class DeliveryCodeService {
    private static final String DELIVERY_CODES_SELLER_FINGERPRINT = "uq_delivery_codes_seller_fingerprint";
    private final DeliveryCodeRepository deliveryCodeRepository;
    private final DeliverySecretCipher cipher;
    private final SellerEligibility sellerEligibility;
    private final ListingRepository listingRepository;
    private final ApplicationEventPublisher events;
    private final Clock clock;

    public DeliveryCodeService(DeliveryCodeRepository deliveryCodeRepository, DeliverySecretCipher deliverySecretCipher, SellerEligibility sellerEligibility, ListingRepository listingRepository, ApplicationEventPublisher events, Clock clock) {
        this.deliveryCodeRepository = deliveryCodeRepository;
        this.cipher = deliverySecretCipher;
        this.sellerEligibility = sellerEligibility;
        this.listingRepository = listingRepository;
        this.events = events;
        this.clock = clock;
    }

    @Transactional
    public void publishCodes(UUID sellerId, Long listingId, UploadDeliveryCodesRequest request) {
        sellerEligibility.requireVerifiedSeller(sellerId);

        Listing listing = listingRepository.findByIdAndSellerIdForUpdate(listingId, sellerId).orElseThrow(() ->
                new ListingNotFoundException("Specified listing not found"));

        if (listing.getListingType() != ListingType.AUTODELIVERY) {
            throw new InvalidListingTransitionException("Listing type must be auto-delivery");
        }

        listing.requireEditable();

        Instant now = clock.instant();

        Map<String, String> codesByFingerPrint = new LinkedHashMap<>();
        for (String rawCode : request.codes()) {
            String code = rawCode.trim();
            String fingerprint = cipher.fingerprint(code);

            if (codesByFingerPrint.putIfAbsent(fingerprint, code) != null) {
                throw new DuplicateDeliveryCodeException("The same key appears more than once in this upload");
            }
        }

        // 2. One query for the whole upload: codes this seller already has in any listing
        List<String> existingFingerprints = deliveryCodeRepository.findExistingFingerprints(sellerId, DeliveryCodeStatus.REMOVED,
                codesByFingerPrint.keySet());
        if (!existingFingerprints.isEmpty()) {
            throw new DuplicateDeliveryCodeException(existingFingerprints.size() + " of these codes are already uploaded to your listings");
        }

        List<DeliveryCode> newCodes = new ArrayList<>();
        for (Map.Entry<String, String> entry : codesByFingerPrint.entrySet()) {
            newCodes.add(DeliveryCode.upload(listing, entry.getValue(), entry.getKey(), now));
        }
        List<DeliveryCode> savedCodes;
        try {
            savedCodes = deliveryCodeRepository.saveAll(newCodes);
            deliveryCodeRepository.flush();
        } catch (DataIntegrityViolationException ex) {
            if (ex.getCause() instanceof ConstraintViolationException cve
                    && DELIVERY_CODES_SELLER_FINGERPRINT.equals(cve.getConstraintName())) {
                throw new DuplicateDeliveryCodeException("One of these codes was just uploaded to another of your listings", ex);
            }
            throw ex;
        }

        listing.addDeliveryStock(savedCodes.size(), now);
        events.publishEvent(new ListingInventoryChangedEvent(
                listingId, listing.getQuantityInStock(), listing.getInventoryStatus()));

    }

    @Transactional(readOnly = true)
    public List<DeliveryCodeView> getSellerCodes(UUID sellerId, Long listingId) {
        if (!listingRepository.existsByIdAndSeller_Id(listingId, sellerId)) {
            throw new ListingNotFoundException("This seller's listing does not exist");
        }
        return deliveryCodeRepository.findViewsByListingId(listingId);
    }

    @Transactional
    public void removeCode(UUID sellerId, Long listingId, UUID codeId) {
        sellerEligibility.requireVerifiedSeller(sellerId);

        Listing listing = listingRepository.findByIdAndSellerIdForUpdate(listingId, sellerId).orElseThrow(() ->
                new ListingNotFoundException("Specified listing not found"));

        Instant now = clock.instant();

        DeliveryCode deliveryCode = deliveryCodeRepository.findByIdAndListing_Id(codeId, listingId).orElseThrow(() ->
                new DeliveryCodeNotFoundException("Specified code not found"));

        deliveryCode.remove(now);
        listing.removeDeliveryStock(now);

        events.publishEvent(new ListingInventoryChangedEvent(listingId, listing.getQuantityInStock(), listing.getInventoryStatus()));
    }
}
