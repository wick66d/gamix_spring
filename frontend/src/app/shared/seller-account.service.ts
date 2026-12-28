import { computed, inject, Injectable, signal } from '@angular/core';
import { nullIfNotFound } from '../core/http/null-if-not-found';
import { SellerBalanceResponse } from '../core/models/balance.model';
import { SellerProfileResponse } from '../core/models/seller.model';
import { BalanceService } from '../core/services/balance.service';
import { SellerProfileService } from '../core/services/seller-profile.service';
import { RequestState } from './request-state';

/**
 * The logged-in user's seller profile and balance. The header, the selling page and the button to pay with it all read
 * the balance from here, so they can't show different amounts.
 */
@Injectable({ providedIn: 'root' })
export class SellerAccountService {
  private readonly profiles = inject(SellerProfileService);
  private readonly balances = inject(BalanceService);
  private readonly currentProfile = signal<SellerProfileResponse | null | undefined>(undefined);
  private readonly currentBalance = signal<SellerBalanceResponse | null>(null);

  /** undefined while loading, null when the user never started selling. */
  readonly profile = this.currentProfile.asReadonly();
  /** null for everyone who was never verified as a seller, because they can't have one. */
  readonly balance = this.currentBalance.asReadonly();
  /** A suspended seller still has a balance, but the backend doesn't let them pay with it. */
  readonly canPay = computed(
    () => this.profile()?.status === 'VERIFIED' && this.balance() !== null,
  );

  readonly loadingProfile = new RequestState();
  readonly loadingBalance = new RequestState();

  /** Loads everything again. An admin may have verified or suspended the seller in the meantime. */
  reload(): void {
    this.loadingProfile.load(this.profiles.getMyProfile().pipe(nullIfNotFound()), (profile) =>
      this.setProfile(profile),
    );
  }

  /** Loads the balance again. Others move this money too: buyers who confirm, admins who decide a dispute. */
  refresh(): void {
    const profile = this.profile();
    if (profile === undefined) {
      this.reload();
    } else if (profile?.verifiedAt) {
      this.loadingBalance.load(this.balances.getBalance(), (balance) =>
        this.currentBalance.set(balance),
      );
    }
  }

  setProfile(profile: SellerProfileResponse | null): void {
    this.currentProfile.set(profile);
    this.refresh();
  }
}
