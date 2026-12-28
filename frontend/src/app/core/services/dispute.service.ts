import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import { queryParams } from '../http/query-params';
import { Page, PageQuery, Uuid } from '../models/common.model';
import {
  ContestDisputeRequest,
  DisputeResponse,
  DisputeStatus,
  OpenDisputeRequest,
} from '../models/dispute.model';

@Injectable({ providedIn: 'root' })
export class DisputeService {
  private readonly http = inject(HttpClient);

  // Buyer

  openDispute(orderId: Uuid, request: OpenDisputeRequest): Observable<DisputeResponse> {
    return this.http.post<DisputeResponse>(this.orderDisputeUrl(orderId), request);
  }

  /** For the buyer and the seller of the order. Answers 404 when the order was never disputed. */
  getOrderDispute(orderId: Uuid): Observable<DisputeResponse> {
    return this.http.get<DisputeResponse>(this.orderDisputeUrl(orderId));
  }

  // Seller

  getSellerDisputes(
    status: DisputeStatus,
    page: PageQuery = {},
  ): Observable<Page<DisputeResponse>> {
    const params = queryParams({ ...page, status });
    return this.http.get<Page<DisputeResponse>>(`${environment.apiUrl}/seller/disputes`, {
      params,
    });
  }

  /** Refunds the buyer. */
  acceptDispute(disputeId: Uuid): Observable<DisputeResponse> {
    return this.http.post<DisputeResponse>(
      `${environment.apiUrl}/seller/disputes/${disputeId}/accept`,
      null,
    );
  }

  /** Hands the dispute to an admin. Only possible before the deadline. */
  contestDispute(disputeId: Uuid, request: ContestDisputeRequest): Observable<DisputeResponse> {
    return this.http.post<DisputeResponse>(
      `${environment.apiUrl}/seller/disputes/${disputeId}/contest`,
      request,
    );
  }

  private orderDisputeUrl(orderId: Uuid): string {
    return `${environment.apiUrl}/orders/${orderId}/dispute`;
  }
}
