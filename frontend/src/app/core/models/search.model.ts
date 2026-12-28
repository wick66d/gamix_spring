import { CategoryType, MarketType } from './catalog.model';
import { PageQuery, Uuid } from './common.model';
import { InventoryStatus, ListingStatus, ListingType } from './listing.model';

export interface SearchCategoryDTO {
  id: number;
  name: string;
  categoryType: CategoryType;
}

export interface SearchProductDTO {
  id: number;
  name: string;
  categories: SearchCategoryDTO[];
  marketType: MarketType;
}

export interface NavbarEntry {
  productId: number;
  productName: string;
  categoryId: number;
  categoryName: string;
}

/** Only holds the category types of the requested market. */
export type NavbarEntries = Partial<Record<CategoryType, NavbarEntry[]>>;

export interface SearchPlatform {
  id: number;
  name: string;
  productId: number;
  productName: string;
}

export interface SearchRegion {
  id: number;
  name: string;
  productId: number;
  productName: string;
}

export interface SearchListingDTO {
  id: number;
  productId: number;
  productName: string;
  categoryId: number;
  categoryName: string;
  sellerId: Uuid;
  sellerName: string;
  platformId: number;
  platformName: string;
  regionId: number;
  regionName: string;
  title: string;
  description: string;
  price: number;
  quantityInStock: number;
  status: ListingStatus;
  inventoryStatus: InventoryStatus;
  listingType: ListingType;
  marketType: MarketType;
}

export interface ListingSearchQuery extends PageQuery {
  marketType: MarketType;
  regions?: number[];
  platforms?: number[];
  /** Ignored by the backend when it is shorter than 3 characters. */
  searchTerm?: string;
}
