import { CurrencyPipe, DatePipe } from '@angular/common';
import { Component, inject, signal } from '@angular/core';
import { IdempotencyKeys } from '../../core/http/idempotency-keys';
import { PayoutResponse } from '../../core/models/payout.model';
import { PayoutService } from '../../core/services/payout.service';
import { SellerProfileService } from '../../core/services/seller-profile.service';
import { LoadingComponent } from '../../shared/loading.component';
import { HoverAreaDirective } from '../../shared/pixel/hover-area.directive';
import { SpriteComponent } from '../../shared/pixel/sprite.component';
import { VoxelComponent } from '../../shared/pixel/voxel.component';
import { ReasonFormComponent } from '../../shared/reason-form.component';
import { RequestState } from '../../shared/request-state';
import { SellerAccountService } from '../../shared/seller-account.service';
import { StatusComponent } from '../../shared/status.component';

const PAYOUT = 'payout';

/** Becoming a seller, and what a seller earned. */
@Component({
  selector: 'app-seller-overview',
  imports: [
    CurrencyPipe,
    DatePipe,
    HoverAreaDirective,
    LoadingComponent,
    ReasonFormComponent,
    SpriteComponent,
    StatusComponent,
    VoxelComponent,
  ],
  templateUrl: './seller-overview.component.html',
})
export class SellerOverviewComponent {
  private readonly profiles = inject(SellerProfileService);
  private readonly payouts = inject(PayoutService);
  private readonly keys = inject(IdempotencyKeys);

  protected readonly account = inject(SellerAccountService);
  protected readonly payout = signal<PayoutResponse | null>(null);
  protected readonly action = new RequestState();

  constructor() {
    this.account.reload();
  }

  protected createProfile(): void {
    this.action.submit(this.profiles.createProfile(), (profile) =>
      this.account.setProfile(profile),
    );
  }

  protected submitForReview(): void {
    this.action.submit(this.profiles.submitForReview(), (profile) =>
      this.account.setProfile(profile),
    );
  }

  protected startPayout(event: Event, amount: number): void {
    event.preventDefault();
    // the amount is part of the action: another amount is another payout, not a repeated click
    const action = `${PAYOUT}:${amount}`;
    this.action.submit(this.payouts.startPayout({ amount }, this.keys.keyFor(action)), (payout) => {
      this.keys.forget(action);
      this.showPayout(payout);
    });
  }

  protected capturePayout(payout: PayoutResponse): void {
    this.action.submit(this.payouts.captureMockPayout(payout.providerPayoutId!), (result) =>
      this.showPayout(result),
    );
  }

  protected failPayout(payout: PayoutResponse, failureReason: string): void {
    this.action.submit(
      this.payouts.failMockPayout(payout.providerPayoutId!, { failureReason }),
      (result) => this.showPayout(result),
    );
  }

  private showPayout(payout: PayoutResponse): void {
    this.payout.set(payout);
    this.account.refresh();
  }
}
