import { CategoryType, MarketType } from './catalog.model';
import { Instant, Uuid } from './common.model';

/** INGAMEMANUALTRADE: the seller trades in the game. AUTODELIVERY: the buyer gets a stored code right after paying. */
export type ListingType = 'INGAMEMANUALTRADE' | 'AUTODELIVERY';

export type ListingStatus =
  'DRAFT' | 'PENDING_REVIEW' | 'REJECTED' | 'ACTIVE' | 'PAUSED' | 'DELETED';

export type InventoryStatus = 'AVAILABLE' | 'SOLD_OUT';

export interface ListingDTO {
  id: number;
  title: string;
  description: string;
  price: number;
  quantityInStock: number;
  categoryId: number;
  categoryName: string;
  status: ListingStatus;
  listingType: ListingType;
  inventoryStatus: InventoryStatus;
  categoryType: CategoryType;
  productId: number;
  sellerId: Uuid;
  sellerName: string;
  productName: string;
  marketType: MarketType;
  platformId: number;
  platformName: string;
  regionId: number;
  regionName: string;
  createdAt: Instant;
  lastApprovedAt: Instant | null;
  lastUpdatedAt: Instant | null;
  lastSubmittedAt: Instant | null;
  lastPausedAt: Instant | null;
  pauseReason: string | null;
  lastRejectedAt: Instant | null;
  lastRejectionReason: string | null;
  lastDeletedAt: Instant | null;
}

export interface CreateListingDTO {
  categoryId: number;
  productId: number;
  title: string;
  description: string;
  price: number;
  /** Must be null for AUTODELIVERY, where the stock is the number of uploaded codes. */
  quantityInStock: number | null;
  platformId: number;
  regionId: number;
  listingType: ListingType;
}

/** Fields that are left out keep their value. */
export interface UpdateListingDTO {
  title?: string;
  description?: string;
  price?: number;
  platformId?: number;
  regionId?: number;
  /** Rejected for AUTODELIVERY listings. */
  quantityInStock?: number;
}

export interface ListingReasonRequest {
  reason: string;
}

export type DeliveryCodeStatus = 'AVAILABLE' | 'DELIVERED' | 'REMOVED';

/** What a seller sees of an uploaded code. The code itself is never sent back to them. */
export interface DeliveryCodeView {
  id: Uuid;
  status: DeliveryCodeStatus;
  createdAt: Instant;
  deliveredAt: Instant | null;
}

export interface UploadDeliveryCodesRequest {
  codes: string[];
}
