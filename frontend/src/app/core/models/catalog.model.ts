/** Same split as MarketType.java: a product only accepts the category types of its own market. */
export const CATEGORY_TYPES = {
  INGAME: ['CURRENCY', 'ACCOUNT', 'ITEMS', 'SERVICE', 'TOPUPS'],
  DIGITAL: ['GAMES', 'SOFTWARE', 'GIFTCARDS', 'COURSES', 'SUBSCRIPTIONS'],
} as const;

export type MarketType = keyof typeof CATEGORY_TYPES;
export type CategoryType = (typeof CATEGORY_TYPES)[MarketType][number];

export const MARKET_TYPES: readonly MarketType[] = ['INGAME', 'DIGITAL'];

export interface CategoryDTO {
  id: number;
  productId: number;
  productName: string;
  name: string;
  categoryType: CategoryType;
}

export interface CreateCategoryDTO {
  productId: number;
  name: string;
  type: CategoryType;
}

export interface UpdateCategoryDTO {
  name: string;
}

export interface ProductDTO {
  id: number;
  name: string;
  categories: CategoryDTO[];
}

export interface CreateProductDTO {
  name: string;
  marketType: MarketType;
  searchKeywords: string[];
}

/** Fields that are left out keep their value. */
export interface UpdateProductDTO {
  name?: string;
  searchKeywords?: string[];
}

export interface PlatformDTO {
  id: number;
  productId: number;
  productName: string;
  name: string;
}

export interface CreatePlatformDTO {
  productId: number;
  name: string;
}

export interface UpdatePlatformDTO {
  name: string;
}

export interface RegionDTO {
  id: number;
  name: string;
  productId: number;
  productName: string;
}

export interface CreateRegionDTO {
  name: string;
  productId: number;
}

export interface UpdateRegionDTO {
  name: string;
}
