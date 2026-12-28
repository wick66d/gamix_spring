import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import { queryParams } from '../http/query-params';
import { Page, PageQuery, Uuid } from '../models/common.model';
import { RefundReasonRequest, RefundResponse } from '../models/refund.model';

@Injectable({ providedIn: 'root' })
export class AdminRefundService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = `${environment.apiUrl}/admin/refunds`;

  /** Orders whose last refund attempt failed, so the buyer is still waiting for the money. */
  getFailedRefunds(page: PageQuery = {}): Observable<Page<RefundResponse>> {
    const params = queryParams({ ...page });
    return this.http.get<Page<RefundResponse>>(`${this.baseUrl}/failed`, { params });
  }

  /** COMPLETED orders only, for chargebacks. A disputed order has to be decided as a dispute. */
  refundCompletedOrder(
    orderId: Uuid,
    request: RefundReasonRequest,
    idempotencyKey: Uuid,
  ): Observable<RefundResponse> {
    return this.http.post<RefundResponse>(`${this.baseUrl}/orders/${orderId}`, request, {
      headers: { 'Idempotency-Key': idempotencyKey },
    });
  }

  retryRefund(orderId: Uuid, idempotencyKey: Uuid): Observable<RefundResponse> {
    return this.http.post<RefundResponse>(`${this.baseUrl}/orders/${orderId}/retry`, null, {
      headers: { 'Idempotency-Key': idempotencyKey },
    });
  }
}
