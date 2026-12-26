import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import { Uuid } from '../models/common.model';
import { FailPayoutRequest, PayoutResponse, StartPayoutRequest } from '../models/payout.model';

@Injectable({ providedIn: 'root' })
export class PayoutService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = `${environment.apiUrl}/payout`;

  /** Verified sellers only, 5.00 EUR or more. Holds the amount until the provider answers. */
  startPayout(request: StartPayoutRequest, idempotencyKey: Uuid): Observable<PayoutResponse> {
    return this.http.post<PayoutResponse>(`${this.baseUrl}/start`, request, {
      headers: { 'Idempotency-Key': idempotencyKey },
    });
  }

  // Mock provider: only exists while the backend runs with gamix.payout.provider=mock

  captureMockPayout(providerPayoutId: string): Observable<PayoutResponse> {
    return this.http.post<PayoutResponse>(`${this.baseUrl}/capture/${providerPayoutId}`, null);
  }

  failMockPayout(providerPayoutId: string, failure: FailPayoutRequest): Observable<PayoutResponse> {
    return this.http.post<PayoutResponse>(`${this.baseUrl}/fail/${providerPayoutId}`, failure);
  }
}
