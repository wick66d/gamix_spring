import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import { queryParams } from '../http/query-params';
import { Page, PageQuery, Uuid } from '../models/common.model';
import { DisputeResponse, DisputeStatus, ResolveDisputeRequest } from '../models/dispute.model';

@Injectable({ providedIn: 'root' })
export class AdminDisputeService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = `${environment.apiUrl}/admin/disputes`;

  /** SELLER_CONTESTED are the ones waiting for a decision. Oldest first. */
  getDisputes(status: DisputeStatus, page: PageQuery = {}): Observable<Page<DisputeResponse>> {
    const params = queryParams({ ...page, status });
    return this.http.get<Page<DisputeResponse>>(this.baseUrl, { params });
  }

  /** Refunds the buyer. */
  resolveForBuyer(disputeId: Uuid, request: ResolveDisputeRequest): Observable<DisputeResponse> {
    return this.http.post<DisputeResponse>(
      `${this.baseUrl}/${disputeId}/resolve-for-buyer`,
      request,
    );
  }

  /** Pays the seller when the order was delivered. Otherwise the order continues with a new deadline. */
  resolveForSeller(disputeId: Uuid, request: ResolveDisputeRequest): Observable<DisputeResponse> {
    return this.http.post<DisputeResponse>(
      `${this.baseUrl}/${disputeId}/resolve-for-seller`,
      request,
    );
  }
}
