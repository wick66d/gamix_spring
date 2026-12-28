import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import { SellerBalanceResponse } from '../models/balance.model';

@Injectable({ providedIn: 'root' })
export class BalanceService {
  private readonly http = inject(HttpClient);

  getBalance(): Observable<SellerBalanceResponse> {
    return this.http.get<SellerBalanceResponse>(`${environment.apiUrl}/balance`);
  }
}
