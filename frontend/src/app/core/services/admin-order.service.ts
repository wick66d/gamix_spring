import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import { Uuid } from '../models/common.model';
import { OrderAdminResponse } from '../models/order.model';

@Injectable({ providedIn: 'root' })
export class AdminOrderService {
  private readonly http = inject(HttpClient);

  /** The whole order with its history, to decide disputes and refunds. */
  getOrder(orderId: Uuid): Observable<OrderAdminResponse> {
    return this.http.get<OrderAdminResponse>(`${environment.apiUrl}/admin/orders/${orderId}`);
  }
}
