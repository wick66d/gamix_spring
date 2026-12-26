import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import { Uuid } from '../models/common.model';
import { PaymentResponse } from '../models/payment.model';

@Injectable({ providedIn: 'root' })
export class PaymentService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = `${environment.apiUrl}/payments`;

  /** Repeating a call with the same key returns the same payment, so a double click can't pay twice. */
  startPayment(orderId: Uuid, idempotencyKey: Uuid): Observable<PaymentResponse> {
    return this.http.post<PaymentResponse>(`${this.baseUrl}/orders/${orderId}`, null, {
      headers: { 'Idempotency-Key': idempotencyKey },
    });
  }

  /** Verified sellers only. The payment is finished as soon as this returns. */
  startPaymentWithBalance(orderId: Uuid, idempotencyKey: Uuid): Observable<PaymentResponse> {
    return this.http.post<PaymentResponse>(`${this.baseUrl}/orders/${orderId}/balance`, null, {
      headers: { 'Idempotency-Key': idempotencyKey },
    });
  }

  // Mock provider: only exists while the backend runs with gamix.payment.provider=mock

  getMockCheckout(providerPaymentId: string): Observable<PaymentResponse> {
    return this.http.get<PaymentResponse>(`${this.baseUrl}/mock/checkout/${providerPaymentId}`);
  }

  succeedMockPayment(providerPaymentId: string): Observable<PaymentResponse> {
    return this.http.post<PaymentResponse>(
      `${this.baseUrl}/mock/checkout/${providerPaymentId}/succeed`,
      null,
    );
  }

  failMockPayment(providerPaymentId: string): Observable<PaymentResponse> {
    return this.http.post<PaymentResponse>(
      `${this.baseUrl}/mock/checkout/${providerPaymentId}/fail`,
      null,
    );
  }
}
