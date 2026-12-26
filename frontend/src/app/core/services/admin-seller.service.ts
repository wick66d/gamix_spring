import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import { queryParams } from '../http/query-params';
import { Page, PageQuery, Uuid } from '../models/common.model';
import { SellerProfileResponse } from '../models/seller.model';

@Injectable({ providedIn: 'root' })
export class AdminSellerService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = `${environment.apiUrl}/admin/seller`;

  getPendingProfiles(page: PageQuery = {}): Observable<Page<SellerProfileResponse>> {
    const params = queryParams({ ...page });
    return this.http.get<Page<SellerProfileResponse>>(`${this.baseUrl}/profiles`, { params });
  }

  verifySeller(sellerId: Uuid): Observable<SellerProfileResponse> {
    return this.http.post<SellerProfileResponse>(`${this.baseUrl}/${sellerId}/verify`, null);
  }

  // reject and suspend read the reason as plain text, not as JSON

  rejectSeller(sellerId: Uuid, reason: string): Observable<SellerProfileResponse> {
    return this.http.post<SellerProfileResponse>(`${this.baseUrl}/${sellerId}/reject`, reason);
  }

  /** Pauses the seller's listings and cancels their unpaid orders. */
  suspendSeller(sellerId: Uuid, reason: string): Observable<SellerProfileResponse> {
    return this.http.post<SellerProfileResponse>(`${this.baseUrl}/${sellerId}/suspend`, reason);
  }
}
