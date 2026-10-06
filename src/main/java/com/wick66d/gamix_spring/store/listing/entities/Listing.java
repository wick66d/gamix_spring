package com.wick66d.gamix_spring.store.listing.entities;

import com.wick66d.gamix_spring.exception.InvalidListingTransitionException;
import com.wick66d.gamix_spring.exception.InvalidPurchaseQuantityException;
import com.wick66d.gamix_spring.global_enums.*;
import com.wick66d.gamix_spring.identity.entities.User;
import com.wick66d.gamix_spring.store.category.entities.Category;
import com.wick66d.gamix_spring.store.platform.Platform;
import com.wick66d.gamix_spring.store.product.entities.Product;
import com.wick66d.gamix_spring.store.region.Region;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NonNull;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

@Getter
@Entity
public class Listing {
    @Id
    @GeneratedValue
    private Long id;

    @Column(nullable = false, length = 120)
    private String title;

    @Column(nullable = false, length = 512)
    private String titleKey;

    @Column(length = 2000)
    private String description;
    private BigDecimal price;
    private Long quantityInStock;

    @Enumerated(EnumType.STRING)
    private ListingType listingType;

    @Enumerated(EnumType.STRING)
    private MarketType marketType;

    @Column(nullable = false)
    @Enumerated(EnumType.STRING)
    private ListingStatus status;

    @Column(nullable = false)
    @Enumerated(EnumType.STRING)
    private InventoryStatus inventoryStatus;

    @ElementCollection
    @CollectionTable(
            name = "listing_reservations",
            joinColumns = @JoinColumn(name = "listing_id")
    )
    @MapKeyColumn(name = "reservation_id")
    @Column(name = "quantity", nullable = false)
    private Map<UUID, Long> activeReservations = new HashMap<>();

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "seller_id")
    private User seller;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_id")
    private Product product;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "platform_id")
    private Platform platform;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "region_id")
    private Region region;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "category_id")
    private Category category;

    @Version
    private Long version;

    @Column(nullable = false)
    private Instant createdAt;
    private Instant submittedAt;

    private UUID lastResumedBy;
    private Instant lastResumedAt;

    private UUID lastApprovedBy;
    private Instant lastApprovedAt;

    private Instant lastUpdatedAt;

    private UUID lastRejectedBy;
    private Instant lastRejectedAt;
    private String lastRejectionReason;

    @Enumerated(EnumType.STRING)
    private PauseSource lastPauseSource;
    private UUID lastPausedBy;
    private Instant lastPausedAt;
    private String lastPauseReason;

    @Enumerated(EnumType.STRING)
    private DeleteSource lastDeleteSource;
    private UUID lastDeletedBy;
    private Instant lastDeletedAt;
    private String lastDeletionReason;

    private static final PriceReviewRule DEFAULT_PRICE_RULE = new PriceReviewRule(
            new BigDecimal("0.10"), //10%
            new BigDecimal("0.10"), //minimum change - 10cent
            new BigDecimal("50.00") //maximum change - 50euros

    );

    protected Listing() {

    }


    public static Listing createDraft(DraftListingDetails details,
                                      @NonNull User seller,
                                      @NonNull Product product,
                                      @NonNull Category category,
                                      @NonNull Platform platform,
                                      @NonNull Region region,
                                      Instant now) {

        if (details.price() == null || details.price().signum() <= 0) {
            throw new IllegalArgumentException("Price must be positive");
        }

        if (details.quantityInStock() < 0) {
            throw new IllegalArgumentException("Stock cannot be negative");
        }


        Listing listing = new Listing();
        listing.title = details.title();
        listing.titleKey = details.titleKey();
        listing.description = details.description();
        listing.price = details.price();
        listing.quantityInStock = details.quantityInStock();
        listing.listingType = details.listingType();

        listing.seller = seller;
        listing.product = product;
        listing.category = category;
        listing.platform = platform;
        listing.region = region;

        listing.marketType = product.getMarketType();

        listing.status = ListingStatus.DRAFT;
        listing.inventoryStatus = details.quantityInStock() == 0 ? InventoryStatus.SOLD_OUT : InventoryStatus.AVAILABLE;

        listing.createdAt = now;
        listing.lastUpdatedAt = now;

        return listing;
    }

    public boolean updateDetails(@NonNull UpdateListingDetails details, @NonNull Instant now) {
        boolean moderationSensitiveFieldChanged = false;

        requireEditable();

        boolean titleChanged = details.title() != null && (!Objects.equals(details.title(), title)
                || !Objects.equals(details.titleKey(), titleKey));

        if (titleChanged) {
            title = details.title();
            titleKey = Objects.requireNonNull(details.titleKey());
            moderationSensitiveFieldChanged = true;
        }

        boolean descriptionChanged = details.description() != null && !details.description().equals(description);
        if (descriptionChanged) {
            description = details.description();
            moderationSensitiveFieldChanged = true;
        }

        boolean priceChanged = false;

        if (details.price() != null) {
            if (details.price().signum() <= 0) {
                throw new IllegalArgumentException("Price cannot be negative or zero");
            }

            priceChanged = details.price().compareTo(price) != 0;

            if (priceChanged) {
                boolean priceRequiresReview =
                        DEFAULT_PRICE_RULE.requiresReview(price, details.price());

                price = details.price();

                if (priceRequiresReview) {
                    moderationSensitiveFieldChanged = true;
                }
            }
        }

        boolean quantityChanged = false;

        if (details.quantityInStock() != null) {
            if (details.quantityInStock() < 0) {
                throw new IllegalArgumentException("Stock cannot be negative");
            }

            quantityChanged = !details.quantityInStock().equals(quantityInStock);

            if (quantityChanged) {
                quantityInStock = details.quantityInStock();

                inventoryStatus = quantityInStock == 0 ? InventoryStatus.SOLD_OUT : InventoryStatus.AVAILABLE;
            }
        }

        boolean platformChanged = details.platform() != null && !Objects.equals(details.platform().getId(), platform.getId());
        if (platformChanged) {
            requirePlatformBelongsToProduct(details.platform());
            platform = details.platform();
            moderationSensitiveFieldChanged = true;
        }

        boolean regionChanged = details.region() != null && !Objects.equals(details.region().getId(), region.getId());
        if (regionChanged) {
            requireRegionBelongsToProduct(details.region());
            region = details.region();
            moderationSensitiveFieldChanged = true;
        }

        boolean anythingChanged = titleChanged ||
                descriptionChanged || priceChanged ||
                quantityChanged || platformChanged || regionChanged;

        if (!anythingChanged) return false;

        if (moderationSensitiveFieldChanged
                && (status == ListingStatus.ACTIVE
                || (status == ListingStatus.PAUSED
                && lastPauseSource == PauseSource.SELLER))) {
            status = ListingStatus.PENDING_REVIEW;
        }

        if (status == ListingStatus.REJECTED) {
            status = ListingStatus.DRAFT;
            lastRejectedAt = null;
            lastRejectedBy = null;
            lastRejectionReason = null;
        }

        lastUpdatedAt = now;
        return true;
    }

    public void requireEditable() {
        if (status == ListingStatus.DELETED || status == ListingStatus.PENDING_REVIEW
                || status == ListingStatus.PAUSED && lastPauseSource == PauseSource.ADMIN
                || status == ListingStatus.PAUSED && lastPauseSource == PauseSource.SYSTEM) {
            throw new InvalidListingTransitionException("Only draft, active, rejected, paused by seller listings can be edited");
        }
    }

    private void requirePlatformBelongsToProduct(Platform platform) {
        if (!Objects.equals(platform.getProduct().getId(), product.getId())) {
            throw new IllegalArgumentException(
                    "Platform does not belong to the listing product"
            );
        }
    }

    private void requireRegionBelongsToProduct(Region region) {
        if (!Objects.equals(region.getProduct().getId(), product.getId())) {
            throw new IllegalArgumentException(
                    "Region does not belong to the listing product"
            );
        }
    }


    public void submitForReview(Instant submittedAt, Instant updatedAt) {
        if (status == ListingStatus.DRAFT) {
            status = ListingStatus.PENDING_REVIEW;
            this.submittedAt = submittedAt;
            this.lastUpdatedAt = updatedAt;
        } else throw new InvalidListingTransitionException("Listing cannot be submitted for review");
    }

    public void approve(UUID adminId, Instant approvedAt, Instant updatedAt) {
        if (status == ListingStatus.PENDING_REVIEW) {
            status = ListingStatus.ACTIVE;
            this.lastApprovedAt = approvedAt;
            this.lastApprovedBy = adminId;
            this.lastUpdatedAt = updatedAt;
        } else throw new InvalidListingTransitionException("Listing cannot be approved");
    }

    public void reject(UUID rejectedBy, Instant rejectedAt, String rejectionReason, Instant updatedAt) {
        if (status == ListingStatus.PENDING_REVIEW) {
            status = ListingStatus.REJECTED;
            this.lastRejectedBy = rejectedBy;
            this.lastRejectionReason = rejectionReason;
            this.lastRejectedAt = rejectedAt;
            this.lastUpdatedAt = updatedAt;
        } else throw new InvalidListingTransitionException("Listing cannot be rejected");
    }

    public void pause(PauseSource pauseSource, UUID actorId, String pauseReason, Instant now) {
        if (status != ListingStatus.ACTIVE) {
            throw new InvalidListingTransitionException("Listing cannot be paused");
        }

        if (pauseSource == null || actorId == null) {
            throw new IllegalArgumentException("Pause source and actor are required");
        }

        status = ListingStatus.PAUSED;
        this.lastPauseSource = pauseSource;
        this.lastPausedBy = actorId;
        this.lastPausedAt = now;
        this.lastPauseReason = pauseReason;
        this.lastUpdatedAt = now;
    }

    public void resumeBySeller(UUID sellerId, Instant now) {
        if (status != ListingStatus.PAUSED) {
            throw new InvalidListingTransitionException("Only paused listings can be resumed");
        }
        if (lastPauseSource != PauseSource.SELLER || !sellerId.equals(lastPausedBy)) {
            throw new InvalidListingTransitionException("Seller cannot resume this listing");
        }

        status = ListingStatus.ACTIVE;
        lastResumedAt = now;
        lastUpdatedAt = now;
    }

    public void resumeByAdmin(UUID adminId, Instant now) {
        if (status != ListingStatus.PAUSED) {
            throw new InvalidListingTransitionException("Only paused listings can be resumed");
        }

        status = ListingStatus.ACTIVE;
        lastResumedBy = adminId;
        lastResumedAt = now;
        lastUpdatedAt = now;
    }

    public void markDeleted(DeleteSource deleteSource, UUID actorId, String deletionReason, Instant now) {
        if (status == ListingStatus.DELETED) {
            throw new InvalidListingTransitionException("A deleted listing cannot be deleted twice");
        } else if (status == ListingStatus.PENDING_REVIEW && deleteSource == DeleteSource.SELLER) {
            throw new InvalidListingTransitionException("A pending review listing cannot be deleted");
        }
        status = ListingStatus.DELETED;
        this.lastDeleteSource = deleteSource;
        this.lastDeletedBy = actorId;
        this.lastDeletionReason = deletionReason;
        this.lastDeletedAt = now;
        this.lastUpdatedAt = now;
    }

    public void reserveStock(UUID reservationId, Long requestedQuantity, Instant now) {
        if (status != ListingStatus.ACTIVE) {
            throw new InvalidListingTransitionException("Only active listings can reserve stock");
        }

        if (reservationId == null) {
            throw new IllegalArgumentException("Reservation id is required");
        }

        if (requestedQuantity == null || requestedQuantity <= 0) {
            throw new InvalidPurchaseQuantityException("Quantity must be at least 1");
        }

        if (requestedQuantity > quantityInStock) {
            throw new InvalidPurchaseQuantityException("Requested quantity is unavailable");
        }

        if (activeReservations.containsKey(reservationId)) {
            throw new IllegalStateException("Reservation already exists");
        }

        quantityInStock -= requestedQuantity;
        activeReservations.put(reservationId, requestedQuantity);

        inventoryStatus = quantityInStock == 0 ? InventoryStatus.SOLD_OUT : InventoryStatus.AVAILABLE;

        lastUpdatedAt = Objects.requireNonNull(now);
    }

    public void releaseStock(UUID reservationId, Instant now) {
        Long reservedQuantity = activeReservations.remove(reservationId);

        if (reservedQuantity == null) {
            throw new IllegalStateException("No active reservation exists for this id");
        }

        quantityInStock += reservedQuantity;
        inventoryStatus = InventoryStatus.AVAILABLE;

        lastUpdatedAt = Objects.requireNonNull(now);
    }

    public void consumeReservation(UUID reservationId, Instant now) {
        if (reservationId == null) {
            throw new IllegalArgumentException("Reservation id is required");
        }

        if (!activeReservations.containsKey(reservationId)) {
            throw new IllegalStateException("No active reservation exists for this id");
        }

        activeReservations.remove(reservationId);

        lastUpdatedAt = Objects.requireNonNull(now);
    }

}
