import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { SellerOnboardingStatus, SellerProfileResponse } from '../core/models/seller.model';
import { SellerAccountService } from './seller-account.service';

const PROFILE_URL = '/api/seller/me';
const BALANCE_URL = '/api/balance';

const profile = (status: SellerOnboardingStatus, verifiedAt: string | null) =>
  ({ status, verifiedAt }) as SellerProfileResponse;
const balance = (available: number) => ({
  available,
  pending: 0,
  payoutPending: 0,
  currency: 'EUR',
});

describe('SellerAccountService', () => {
  let account: SellerAccountService;
  let backend: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    account = TestBed.inject(SellerAccountService);
    backend = TestBed.inject(HttpTestingController);
  });

  // also fails when a balance was asked for that the test didn't expect
  afterEach(() => backend.verify());

  it('shows no balance to someone who never started selling', () => {
    account.refresh();
    backend.expectOne(PROFILE_URL).flush('No profile', { status: 404, statusText: 'Not Found' });

    expect(account.profile()).toBeNull();
    expect(account.balance()).toBeNull();
    expect(account.canPay()).toBe(false);
  });

  it('shows no balance before the first verification', () => {
    account.refresh();
    backend.expectOne(PROFILE_URL).flush(profile('PENDING_REVIEW', null));

    expect(account.balance()).toBeNull();
  });

  it('lets a verified seller pay with what they earned', () => {
    account.refresh();
    backend.expectOne(PROFILE_URL).flush(profile('VERIFIED', '2026-01-01T10:00:00Z'));
    backend.expectOne(BALANCE_URL).flush(balance(20));

    expect(account.balance()?.available).toBe(20);
    expect(account.canPay()).toBe(true);
  });

  it('shows a suspended seller their balance, but they cannot pay with it', () => {
    account.refresh();
    backend.expectOne(PROFILE_URL).flush(profile('SUSPENDED', '2026-01-01T10:00:00Z'));
    backend.expectOne(BALANCE_URL).flush(balance(20));

    expect(account.balance()?.available).toBe(20);
    expect(account.canPay()).toBe(false);
  });

  it('asks only for the balance once it knows the profile', () => {
    account.setProfile(profile('VERIFIED', '2026-01-01T10:00:00Z'));
    backend.expectOne(BALANCE_URL).flush(balance(20));

    account.refresh();
    backend.expectOne(BALANCE_URL).flush(balance(5));

    expect(account.balance()?.available).toBe(5);
  });
});
