import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import { SellerProfileResponse } from '../models/seller.model';

@Injectable({ providedIn: 'root' })
export class SellerProfileService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = `${environment.apiUrl}/seller`;

  createProfile(): Observable<SellerProfileResponse> {
    return this.http.post<SellerProfileResponse>(`${this.baseUrl}/create`, null);
  }

  /** Answers 404 when the user hasn't started selling yet. */
  getMyProfile(): Observable<SellerProfileResponse> {
    return this.http.get<SellerProfileResponse>(`${this.baseUrl}/me`);
  }

  /** From DRAFT, or again after a rejection. */
  submitForReview(): Observable<SellerProfileResponse> {
    return this.http.post<SellerProfileResponse>(`${this.baseUrl}/submit-for-review`, null);
  }
}
