import { CurrencyPipe, DatePipe } from '@angular/common';
import { Component, inject, signal } from '@angular/core';
import { IdempotencyKeys } from '../../core/http/idempotency-keys';
import { nullIfNotFound } from '../../core/http/null-if-not-found';
import { SellerBalanceResponse } from '../../core/models/balance.model';
import { PayoutResponse } from '../../core/models/payout.model';
import { SellerProfileResponse } from '../../core/models/seller.model';
import { BalanceService } from '../../core/services/balance.service';
import { PayoutService } from '../../core/services/payout.service';
import { SellerProfileService } from '../../core/services/seller-profile.service';
import { LoadingComponent } from '../../shared/loading.component';
import { HoverAreaDirective } from '../../shared/pixel/hover-area.directive';
import { SpriteComponent } from '../../shared/pixel/sprite.component';
import { VoxelComponent } from '../../shared/pixel/voxel.component';
import { ReasonFormComponent } from '../../shared/reason-form.component';
import { RequestState } from '../../shared/request-state';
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
  private readonly balances = inject(BalanceService);
  private readonly payouts = inject(PayoutService);
  private readonly keys = inject(IdempotencyKeys);

  /** undefined while loading, null when the user never started selling. */
  protected readonly profile = signal<SellerProfileResponse | null | undefined>(undefined);
  protected readonly balance = signal<SellerBalanceResponse | null>(null);
  protected readonly payout = signal<PayoutResponse | null>(null);
  protected readonly loading = new RequestState();
  protected readonly loadingBalance = new RequestState();
  protected readonly action = new RequestState();

  constructor() {
    this.loading.load(this.profiles.getMyProfile().pipe(nullIfNotFound()), (profile) => {
      this.profile.set(profile);
      // nobody has a balance before they were verified for the first time
      if (profile?.verifiedAt) {
        this.loadBalance();
      }
    });
  }

  protected createProfile(): void {
    this.action.submit(this.profiles.createProfile(), (profile) => this.profile.set(profile));
  }

  protected submitForReview(): void {
    this.action.submit(this.profiles.submitForReview(), (profile) => this.profile.set(profile));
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
    this.loadBalance();
  }

  private loadBalance(): void {
    this.loadingBalance.load(this.balances.getBalance(), (balance) => this.balance.set(balance));
  }
}
