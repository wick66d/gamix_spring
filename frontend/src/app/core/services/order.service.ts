import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import { queryParams } from '../http/query-params';
import { Page, PageQuery, Uuid } from '../models/common.model';
import {
  BuyNowRequest,
  DeliveryCodeResponse,
  OrderBuyerResponse,
  OrderResponse,
  OrderSellerResponse,
  OrderStatus,
} from '../models/order.model';

@Injectable({ providedIn: 'root' })
export class OrderService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = `${environment.apiUrl}/orders`;

  // Buyer

  /** Reserves the stock and creates an order that has to be paid within 15 minutes. */
  buyNow(request: BuyNowRequest): Observable<OrderResponse> {
    return this.http.post<OrderResponse>(`${this.baseUrl}/buy-now`, request);
  }

  getMyPurchases(page: PageQuery = {}): Observable<Page<OrderBuyerResponse>> {
    const params = queryParams({ ...page });
    return this.http.get<Page<OrderBuyerResponse>>(`${this.baseUrl}/my-purchases`, { params });
  }

  getBuyerOrder(orderId: Uuid): Observable<OrderBuyerResponse> {
    return this.http.get<OrderBuyerResponse>(`${this.baseUrl}/${orderId}`);
  }

  cancelOrder(orderId: Uuid): Observable<void> {
    return this.http.post<void>(`${this.baseUrl}/${orderId}/cancel`, null);
  }

  /** Auto-delivery only. The first call is remembered and counts in a dispute. */
  revealDelivery(orderId: Uuid): Observable<DeliveryCodeResponse> {
    return this.http.post<DeliveryCodeResponse>(`${this.baseUrl}/${orderId}/delivery`, null);
  }

  /** Completes the order and releases the money to the seller. */
  confirmDelivery(orderId: Uuid): Observable<void> {
    return this.http.post<void>(`${this.baseUrl}/${orderId}/delivery/confirm`, null);
  }

  // Seller

  getMySales(status: OrderStatus, page: PageQuery = {}): Observable<Page<OrderSellerResponse>> {
    const params = queryParams({ ...page, status });
    return this.http.get<Page<OrderSellerResponse>>(`${this.baseUrl}/my-sales`, { params });
  }

  /** Paid orders the seller still has to start. */
  getAwaitingSellerSales(page: PageQuery = {}): Observable<Page<OrderSellerResponse>> {
    const params = queryParams({ ...page });
    return this.http.get<Page<OrderSellerResponse>>(`${this.baseUrl}/awaiting-seller-sales`, {
      params,
    });
  }

  getSellerOrder(orderId: Uuid): Observable<OrderSellerResponse> {
    return this.http.get<OrderSellerResponse>(`${this.baseUrl}/${orderId}/seller`);
  }

  startFulfillment(orderId: Uuid): Observable<string> {
    // the backend answers with plain text here
    return this.http.post(`${this.baseUrl}/${orderId}/fulfillment/start`, null, {
      responseType: 'text',
    });
  }

  deliverOrder(orderId: Uuid): Observable<void> {
    return this.http.post<void>(`${this.baseUrl}/${orderId}/fulfillment/deliver`, null);
  }
}
