import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import { queryParams } from '../http/query-params';
import { Page, PageQuery } from '../models/common.model';
import { ListingDTO, ListingReasonRequest } from '../models/listing.model';

@Injectable({ providedIn: 'root' })
export class AdminListingService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = `${environment.apiUrl}/admin/listings`;

  getPendingListings(page: PageQuery = {}): Observable<Page<ListingDTO>> {
    const params = queryParams({ ...page });
    return this.http.get<Page<ListingDTO>>(`${this.baseUrl}/pending`, { params });
  }

  getPendingListing(listingId: number): Observable<ListingDTO> {
    return this.http.get<ListingDTO>(`${this.baseUrl}/pending/${listingId}`);
  }

  approveListing(listingId: number): Observable<void> {
    return this.http.post<void>(`${this.baseUrl}/${listingId}/approve`, null);
  }

  rejectListing(listingId: number, reason: ListingReasonRequest): Observable<void> {
    return this.http.post<void>(`${this.baseUrl}/${listingId}/reject`, reason);
  }

  /** The seller can't resume a listing that an admin paused. */
  pauseListing(listingId: number, reason: ListingReasonRequest): Observable<void> {
    return this.http.post<void>(`${this.baseUrl}/${listingId}/pause`, reason);
  }

  resumeListing(listingId: number): Observable<void> {
    return this.http.post<void>(`${this.baseUrl}/${listingId}/resume`, null);
  }

  deleteListing(listingId: number, reason: ListingReasonRequest): Observable<void> {
    return this.http.post<void>(`${this.baseUrl}/${listingId}/delete`, reason);
  }
}
