import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import { queryParams } from '../http/query-params';
import { Page, PageQuery, Uuid } from '../models/common.model';
import {
  CreateListingDTO,
  DeliveryCodeView,
  ListingDTO,
  ListingReasonRequest,
  UpdateListingDTO,
  UploadDeliveryCodesRequest,
} from '../models/listing.model';

/** Everything here needs a verified seller, except for reading. */
@Injectable({ providedIn: 'root' })
export class SellerListingService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = `${environment.apiUrl}/seller/listings`;

  /** Every status except DELETED, newest first. */
  getOwnListings(page: PageQuery = {}): Observable<Page<ListingDTO>> {
    return this.http.get<Page<ListingDTO>>(this.baseUrl, { params: queryParams({ ...page }) });
  }

  getOwnListing(listingId: number): Observable<ListingDTO> {
    return this.http.get<ListingDTO>(`${this.baseUrl}/${listingId}`);
  }

  /** Creates a DRAFT. It isn't for sale before submitForReview and an admin's approval. */
  createListing(listing: CreateListingDTO): Observable<ListingDTO> {
    return this.http.post<ListingDTO>(this.baseUrl, listing);
  }

  /** Changing the title, description, platform, region or much of the price needs a new review. */
  updateListing(listingId: number, changes: UpdateListingDTO): Observable<ListingDTO> {
    return this.http.patch<ListingDTO>(`${this.baseUrl}/${listingId}`, changes);
  }

  deleteListing(listingId: number, reason: ListingReasonRequest): Observable<void> {
    return this.http.delete<void>(`${this.baseUrl}/${listingId}`, { body: reason });
  }

  submitForReview(listingId: number): Observable<void> {
    return this.http.post<void>(`${this.baseUrl}/${listingId}/submission`, null);
  }

  pauseListing(listingId: number, reason: ListingReasonRequest): Observable<void> {
    return this.http.post<void>(`${this.baseUrl}/${listingId}/pause`, reason);
  }

  resumeListing(listingId: number): Observable<void> {
    return this.http.post<void>(`${this.baseUrl}/${listingId}/resume`, null);
  }

  // AUTODELIVERY codes

  uploadCodes(listingId: number, request: UploadDeliveryCodesRequest): Observable<void> {
    return this.http.post<void>(`${this.baseUrl}/${listingId}/codes`, request);
  }

  getCodes(listingId: number): Observable<DeliveryCodeView[]> {
    return this.http.get<DeliveryCodeView[]>(`${this.baseUrl}/${listingId}/codes`);
  }

  removeCode(listingId: number, codeId: Uuid): Observable<void> {
    return this.http.delete<void>(`${this.baseUrl}/${listingId}/codes/${codeId}`);
  }
}
