import { DatePipe } from '@angular/common';
import { Component, inject, signal } from '@angular/core';
import { Page } from '../../core/models/common.model';
import { SellerProfileResponse } from '../../core/models/seller.model';
import { AdminSellerService } from '../../core/services/admin-seller.service';
import { LabelPipe } from '../../shared/label.pipe';
import { LoadingComponent } from '../../shared/loading.component';
import { PagerComponent } from '../../shared/pager.component';
import { CreaturePipe } from '../../shared/pixel/creature.pipe';
import { SpriteComponent } from '../../shared/pixel/sprite.component';
import { ReasonFormComponent } from '../../shared/reason-form.component';
import { RequestState } from '../../shared/request-state';

@Component({
  selector: 'app-admin-sellers',
  imports: [
    CreaturePipe,
    DatePipe,
    LabelPipe,
    LoadingComponent,
    PagerComponent,
    ReasonFormComponent,
    SpriteComponent,
  ],
  templateUrl: './admin-sellers.component.html',
})
export class AdminSellersComponent {
  private readonly sellerService = inject(AdminSellerService);

  protected readonly pending = signal<Page<SellerProfileResponse> | null>(null);
  protected readonly changed = signal<SellerProfileResponse | null>(null);
  protected readonly loading = new RequestState();
  protected readonly action = new RequestState();

  constructor() {
    this.loadPending(0);
  }

  protected loadPending(page: number): void {
    this.loading.load(this.sellerService.getPendingProfiles({ page, size: 20 }), (pending) =>
      this.pending.set(pending),
    );
  }

  protected verify(seller: SellerProfileResponse): void {
    this.action.submit(this.sellerService.verifySeller(seller.userId), (result) =>
      this.show(result),
    );
  }

  protected reject(seller: SellerProfileResponse, reason: string): void {
    this.action.submit(this.sellerService.rejectSeller(seller.userId, reason), (result) =>
      this.show(result),
    );
  }

  protected suspend(sellerId: string, reason: string): void {
    this.action.submit(this.sellerService.suspendSeller(sellerId.trim(), reason), (result) =>
      this.show(result),
    );
  }

  private show(seller: SellerProfileResponse): void {
    this.changed.set(seller);
    this.loadPending(this.pending()?.number ?? 0);
  }
}
