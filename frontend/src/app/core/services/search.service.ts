import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import { queryParams } from '../http/query-params';
import { MarketType } from '../models/catalog.model';
import { Page, Uuid } from '../models/common.model';
import {
  ListingSearchQuery,
  NavbarEntries,
  SearchCategoryDTO,
  SearchListingDTO,
  SearchPlatform,
  SearchProductDTO,
  SearchRegion,
} from '../models/search.model';

/** The public shop. Works without logging in. */
@Injectable({ providedIn: 'root' })
export class SearchService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = `${environment.apiUrl}/search`;

  getNavbarEntries(marketType: MarketType): Observable<NavbarEntries> {
    const params = queryParams({ marketType });
    return this.http.get<NavbarEntries>(`${this.baseUrl}/products/navbar-categories`, { params });
  }

  /** Finds products by their own or their categories' names. Empty for terms under 3 characters. */
  searchProducts(searchTerm: string, marketType: MarketType): Observable<SearchProductDTO[]> {
    const params = queryParams({ marketType }).set('searchTerm', searchTerm);
    return this.http.get<SearchProductDTO[]>(`${this.baseUrl}/products/global`, { params });
  }

  getCategories(productId: number, marketType: MarketType): Observable<SearchCategoryDTO[]> {
    const params = queryParams({ marketType });
    return this.http.get<SearchCategoryDTO[]>(`${this.baseUrl}/products/${productId}/categories`, {
      params,
    });
  }

  getPlatforms(productId: number): Observable<SearchPlatform[]> {
    return this.http.get<SearchPlatform[]>(`${this.baseUrl}/platforms/${productId}`);
  }

  getRegions(productId: number): Observable<SearchRegion[]> {
    return this.http.get<SearchRegion[]>(`${this.baseUrl}/regions/${productId}`);
  }

  getListings(
    productId: number,
    categoryId: number,
    query: ListingSearchQuery,
  ): Observable<Page<SearchListingDTO>> {
    const params = queryParams({ ...query });
    return this.http.get<Page<SearchListingDTO>>(
      `${this.baseUrl}/listings/${productId}/${categoryId}`,
      { params },
    );
  }

  /** Null when the listing doesn't exist or isn't for sale right now. */
  getListing(listingId: number): Observable<SearchListingDTO | null> {
    return this.http.get<SearchListingDTO | null>(`${this.baseUrl}/listing/${listingId}`);
  }

  getMoreListingsFromSeller(
    sellerId: Uuid,
    currentListingId: number,
  ): Observable<SearchListingDTO[]> {
    return this.http.get<SearchListingDTO[]>(
      `${this.baseUrl}/${sellerId}/${currentListingId}/more-listings`,
    );
  }
}
