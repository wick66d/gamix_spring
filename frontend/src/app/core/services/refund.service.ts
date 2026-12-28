import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import { Uuid } from '../models/common.model';
import { RefundFailureReason, RefundResponse } from '../models/refund.model';

@Injectable({ providedIn: 'root' })
export class RefundService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = `${environment.apiUrl}/refunds`;

  /** Newest first. More than one means that an earlier attempt failed. */
  getOrderRefunds(orderId: Uuid): Observable<RefundResponse[]> {
    return this.http.get<RefundResponse[]>(`${this.baseUrl}/orders/${orderId}`);
  }

  // Mock provider: only exists while the backend runs with gamix.payment.provider=mock

  succeedMockRefund(providerRefundId: string): Observable<RefundResponse> {
    return this.http.post<RefundResponse>(`${this.baseUrl}/mock/${providerRefundId}/succeed`, null);
  }

  failMockRefund(
    providerRefundId: string,
    failure: RefundFailureReason,
  ): Observable<RefundResponse> {
    return this.http.post<RefundResponse>(`${this.baseUrl}/mock/${providerRefundId}/fail`, failure);
  }
}
