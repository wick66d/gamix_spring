import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { Observable } from 'rxjs';
import { AdminCatalogService } from './admin-catalog.service';
import { AdminDisputeService } from './admin-dispute.service';
import { AdminListingService } from './admin-listing.service';
import { AdminOrderService } from './admin-order.service';
import { AdminRefundService } from './admin-refund.service';
import { AdminSellerService } from './admin-seller.service';
import { BalanceService } from './balance.service';
import { DisputeService } from './dispute.service';
import { OrderService } from './order.service';
import { PaymentService } from './payment.service';
import { PayoutService } from './payout.service';
import { RefundService } from './refund.service';
import { SearchService } from './search.service';
import { SellerListingService } from './seller-listing.service';
import { SellerProfileService } from './seller-profile.service';

interface ApiCall {
  /** What the backend must receive, like "POST /orders/buy-now". */
  request: string;
  send: () => Observable<unknown>;
  body?: unknown;
  key?: string;
}

/** Every call of every service, next to the request the Spring controllers expect. */
describe('API calls', () => {
  let backend: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    backend = TestBed.inject(HttpTestingController);
  });

  const reason = { reason: 'Restocking' };
  const note = { note: 'The key was used' };
  const listing = {
    categoryId: 1,
    productId: 2,
    title: '10k WoW gold',
    description: 'Fast delivery',
    price: 9.99,
    quantityInStock: 5,
    platformId: 3,
    regionId: 4,
    listingType: 'INGAMEMANUALTRADE' as const,
  };

  const calls: ApiCall[] = [
    // Search
    {
      request: 'GET /search/products/navbar-categories?marketType=INGAME',
      send: () => TestBed.inject(SearchService).getNavbarEntries('INGAME'),
    },
    {
      request: 'GET /search/products/global?marketType=DIGITAL&searchTerm=elden%20ring',
      send: () => TestBed.inject(SearchService).searchProducts('elden ring', 'DIGITAL'),
    },
    {
      request: 'GET /search/products/1/categories?marketType=INGAME',
      send: () => TestBed.inject(SearchService).getCategories(1, 'INGAME'),
    },
    {
      request: 'GET /search/platforms/1',
      send: () => TestBed.inject(SearchService).getPlatforms(1),
    },
    { request: 'GET /search/regions/1', send: () => TestBed.inject(SearchService).getRegions(1) },
    {
      request:
        'GET /search/listings/1/2?marketType=INGAME&regions=3&regions=4&searchTerm=gold&page=0&sort=price,asc',
      send: () =>
        TestBed.inject(SearchService).getListings(1, 2, {
          marketType: 'INGAME',
          regions: [3, 4],
          platforms: [],
          searchTerm: 'gold',
          page: 0,
          sort: 'price,asc',
        }),
    },
    { request: 'GET /search/listing/7', send: () => TestBed.inject(SearchService).getListing(7) },
    {
      request: 'GET /search/s1/7/more-listings',
      send: () => TestBed.inject(SearchService).getMoreListingsFromSeller('s1', 7),
    },

    // Orders
    {
      request: 'POST /orders/buy-now',
      send: () => TestBed.inject(OrderService).buyNow({ listingId: 7, quantity: 2 }),
      body: { listingId: 7, quantity: 2 },
    },
    {
      request: 'GET /orders/my-purchases?page=1&size=20',
      send: () => TestBed.inject(OrderService).getMyPurchases({ page: 1, size: 20 }),
    },
    { request: 'GET /orders/o1', send: () => TestBed.inject(OrderService).getBuyerOrder('o1') },
    {
      request: 'POST /orders/o1/cancel',
      send: () => TestBed.inject(OrderService).cancelOrder('o1'),
    },
    {
      request: 'POST /orders/o1/delivery',
      send: () => TestBed.inject(OrderService).revealDelivery('o1'),
    },
    {
      request: 'POST /orders/o1/delivery/confirm',
      send: () => TestBed.inject(OrderService).confirmDelivery('o1'),
    },
    {
      request: 'GET /orders/my-sales?page=0&status=DISPUTED',
      send: () => TestBed.inject(OrderService).getMySales('DISPUTED', { page: 0 }),
    },
    {
      request: 'GET /orders/awaiting-seller-sales',
      send: () => TestBed.inject(OrderService).getAwaitingSellerSales(),
    },
    {
      request: 'GET /orders/o1/seller',
      send: () => TestBed.inject(OrderService).getSellerOrder('o1'),
    },
    {
      request: 'POST /orders/o1/fulfillment/start',
      send: () => TestBed.inject(OrderService).startFulfillment('o1'),
    },
    {
      request: 'POST /orders/o1/fulfillment/deliver',
      send: () => TestBed.inject(OrderService).deliverOrder('o1'),
    },
    {
      request: 'GET /admin/orders/o1',
      send: () => TestBed.inject(AdminOrderService).getOrder('o1'),
    },

    // Payments and refunds
    {
      request: 'POST /payments/orders/o1',
      send: () => TestBed.inject(PaymentService).startPayment('o1', 'key-1'),
      key: 'key-1',
    },
    {
      request: 'POST /payments/orders/o1/balance',
      send: () => TestBed.inject(PaymentService).startPaymentWithBalance('o1', 'key-1'),
      key: 'key-1',
    },
    {
      request: 'GET /payments/mock/checkout/p1',
      send: () => TestBed.inject(PaymentService).getMockCheckout('p1'),
    },
    {
      request: 'POST /payments/mock/checkout/p1/succeed',
      send: () => TestBed.inject(PaymentService).succeedMockPayment('p1'),
    },
    {
      request: 'POST /payments/mock/checkout/p1/fail',
      send: () => TestBed.inject(PaymentService).failMockPayment('p1'),
    },
    {
      request: 'GET /refunds/orders/o1',
      send: () => TestBed.inject(RefundService).getOrderRefunds('o1'),
    },
    {
      request: 'POST /refunds/mock/r1/succeed',
      send: () => TestBed.inject(RefundService).succeedMockRefund('r1'),
    },
    {
      request: 'POST /refunds/mock/r1/fail',
      send: () => TestBed.inject(RefundService).failMockRefund('r1', reason),
      body: reason,
    },
    {
      request: 'GET /admin/refunds/failed?page=0',
      send: () => TestBed.inject(AdminRefundService).getFailedRefunds({ page: 0 }),
    },
    {
      request: 'POST /admin/refunds/orders/o1',
      send: () => TestBed.inject(AdminRefundService).refundCompletedOrder('o1', reason, 'key-2'),
      body: reason,
      key: 'key-2',
    },
    {
      request: 'POST /admin/refunds/orders/o1/retry',
      send: () => TestBed.inject(AdminRefundService).retryRefund('o1', 'key-3'),
      key: 'key-3',
    },

    // Disputes
    {
      request: 'POST /orders/o1/dispute',
      send: () =>
        TestBed.inject(DisputeService).openDispute('o1', {
          reason: 'NOT_RECEIVED',
          evidence: 'Nothing',
        }),
      body: { reason: 'NOT_RECEIVED', evidence: 'Nothing' },
    },
    {
      request: 'GET /orders/o1/dispute',
      send: () => TestBed.inject(DisputeService).getOrderDispute('o1'),
    },
    {
      request: 'GET /seller/disputes?status=OPEN',
      send: () => TestBed.inject(DisputeService).getSellerDisputes('OPEN'),
    },
    {
      request: 'POST /seller/disputes/d1/accept',
      send: () => TestBed.inject(DisputeService).acceptDispute('d1'),
    },
    {
      request: 'POST /seller/disputes/d1/contest',
      send: () => TestBed.inject(DisputeService).contestDispute('d1', { response: 'I delivered' }),
      body: { response: 'I delivered' },
    },
    {
      request: 'GET /admin/disputes?status=SELLER_CONTESTED',
      send: () => TestBed.inject(AdminDisputeService).getDisputes('SELLER_CONTESTED'),
    },
    {
      request: 'POST /admin/disputes/d1/resolve-for-buyer',
      send: () => TestBed.inject(AdminDisputeService).resolveForBuyer('d1', note),
      body: note,
    },
    {
      request: 'POST /admin/disputes/d1/resolve-for-seller',
      send: () => TestBed.inject(AdminDisputeService).resolveForSeller('d1', note),
      body: note,
    },

    // Balance and payouts
    { request: 'GET /balance', send: () => TestBed.inject(BalanceService).getBalance() },
    {
      request: 'POST /payout/start',
      send: () => TestBed.inject(PayoutService).startPayout({ amount: 5 }, 'key-4'),
      body: { amount: 5 },
      key: 'key-4',
    },
    {
      request: 'POST /payout/capture/p1',
      send: () => TestBed.inject(PayoutService).captureMockPayout('p1'),
    },
    {
      request: 'POST /payout/fail/p1',
      send: () =>
        TestBed.inject(PayoutService).failMockPayout('p1', { failureReason: 'Closed account' }),
      body: { failureReason: 'Closed account' },
    },

    // Sellers
    {
      request: 'POST /seller/create',
      send: () => TestBed.inject(SellerProfileService).createProfile(),
    },
    { request: 'GET /seller/me', send: () => TestBed.inject(SellerProfileService).getMyProfile() },
    {
      request: 'POST /seller/submit-for-review',
      send: () => TestBed.inject(SellerProfileService).submitForReview(),
    },
    {
      request: 'GET /admin/seller/profiles',
      send: () => TestBed.inject(AdminSellerService).getPendingProfiles(),
    },
    {
      request: 'POST /admin/seller/s1/verify',
      send: () => TestBed.inject(AdminSellerService).verifySeller('s1'),
    },
    {
      request: 'POST /admin/seller/s1/reject',
      send: () => TestBed.inject(AdminSellerService).rejectSeller('s1', 'Blurry ID'),
      body: 'Blurry ID',
    },
    {
      request: 'POST /admin/seller/s1/suspend',
      send: () => TestBed.inject(AdminSellerService).suspendSeller('s1', 'Fraud'),
      body: 'Fraud',
    },

    // Listings
    {
      request: 'GET /seller/listings?page=2',
      send: () => TestBed.inject(SellerListingService).getOwnListings({ page: 2 }),
    },
    {
      request: 'GET /seller/listings/7',
      send: () => TestBed.inject(SellerListingService).getOwnListing(7),
    },
    {
      request: 'POST /seller/listings',
      send: () => TestBed.inject(SellerListingService).createListing(listing),
      body: listing,
    },
    {
      request: 'PATCH /seller/listings/7',
      send: () => TestBed.inject(SellerListingService).updateListing(7, { price: 8 }),
      body: { price: 8 },
    },
    {
      request: 'DELETE /seller/listings/7',
      send: () => TestBed.inject(SellerListingService).deleteListing(7, reason),
      body: reason,
    },
    {
      request: 'POST /seller/listings/7/submission',
      send: () => TestBed.inject(SellerListingService).submitForReview(7),
    },
    {
      request: 'POST /seller/listings/7/pause',
      send: () => TestBed.inject(SellerListingService).pauseListing(7, reason),
      body: reason,
    },
    {
      request: 'POST /seller/listings/7/resume',
      send: () => TestBed.inject(SellerListingService).resumeListing(7),
    },
    {
      request: 'POST /seller/listings/7/codes',
      send: () => TestBed.inject(SellerListingService).uploadCodes(7, { codes: ['A', 'B'] }),
      body: { codes: ['A', 'B'] },
    },
    {
      request: 'GET /seller/listings/7/codes',
      send: () => TestBed.inject(SellerListingService).getCodes(7),
    },
    {
      request: 'DELETE /seller/listings/7/codes/c1',
      send: () => TestBed.inject(SellerListingService).removeCode(7, 'c1'),
    },
    {
      request: 'GET /admin/listings/pending',
      send: () => TestBed.inject(AdminListingService).getPendingListings(),
    },
    {
      request: 'GET /admin/listings/pending/7',
      send: () => TestBed.inject(AdminListingService).getPendingListing(7),
    },
    {
      request: 'POST /admin/listings/7/approve',
      send: () => TestBed.inject(AdminListingService).approveListing(7),
    },
    {
      request: 'POST /admin/listings/7/reject',
      send: () => TestBed.inject(AdminListingService).rejectListing(7, reason),
      body: reason,
    },
    {
      request: 'POST /admin/listings/7/pause',
      send: () => TestBed.inject(AdminListingService).pauseListing(7, reason),
      body: reason,
    },
    {
      request: 'POST /admin/listings/7/resume',
      send: () => TestBed.inject(AdminListingService).resumeListing(7),
    },
    {
      request: 'POST /admin/listings/7/delete',
      send: () => TestBed.inject(AdminListingService).deleteListing(7, reason),
      body: reason,
    },

    // Catalog
    {
      request: 'POST /products',
      send: () =>
        TestBed.inject(AdminCatalogService).createProduct({
          name: 'Hades',
          marketType: 'DIGITAL',
          searchKeywords: ['rogue'],
        }),
      body: { name: 'Hades', marketType: 'DIGITAL', searchKeywords: ['rogue'] },
    },
    {
      request: 'PATCH /products/2',
      send: () => TestBed.inject(AdminCatalogService).updateProduct(2, { name: 'Hades II' }),
      body: { name: 'Hades II' },
    },
    {
      request: 'POST /categories/create-category',
      send: () =>
        TestBed.inject(AdminCatalogService).createCategory({
          productId: 2,
          name: 'Keys',
          type: 'GAMES',
        }),
      body: { productId: 2, name: 'Keys', type: 'GAMES' },
    },
    {
      request: 'PUT /categories/update-category/3',
      send: () => TestBed.inject(AdminCatalogService).updateCategory(3, { name: 'CD keys' }),
      body: { name: 'CD keys' },
    },
    {
      request: 'DELETE /categories/delete-category/3',
      send: () => TestBed.inject(AdminCatalogService).deleteCategory(3),
    },
    {
      request: 'POST /platforms/create-platform',
      send: () => TestBed.inject(AdminCatalogService).createPlatform({ productId: 2, name: 'PC' }),
      body: { productId: 2, name: 'PC' },
    },
    {
      request: 'PUT /platforms/update-platform/4',
      send: () => TestBed.inject(AdminCatalogService).updatePlatform(4, { name: 'Steam' }),
      body: { name: 'Steam' },
    },
    {
      request: 'DELETE /platforms/delete-platform/4',
      send: () => TestBed.inject(AdminCatalogService).deletePlatform(4),
    },
    {
      request: 'POST /regions/create-region',
      send: () => TestBed.inject(AdminCatalogService).createRegion({ productId: 2, name: 'EU' }),
      body: { productId: 2, name: 'EU' },
    },
    {
      request: 'PUT /regions/update-region/5',
      send: () => TestBed.inject(AdminCatalogService).updateRegion(5, { name: 'Europe' }),
      body: { name: 'Europe' },
    },
    {
      request: 'DELETE /regions/delete-region/5',
      send: () => TestBed.inject(AdminCatalogService).deleteRegion(5),
    },
  ];

  it.each(calls)('$request', ({ request, send, body = null, key = null }) => {
    send().subscribe();

    const sent = backend.expectOne(() => true).request;
    expect(`${sent.method} ${sent.urlWithParams}`).toBe(request.replace(' /', ' /api/'));
    expect(sent.body).toEqual(body);
    expect(sent.headers.get('Idempotency-Key')).toBe(key);
  });

  it('reads the plain text answer of startFulfillment instead of failing to parse it', () => {
    let answer: string | undefined;
    TestBed.inject(OrderService)
      .startFulfillment('o1')
      .subscribe((text) => (answer = text));

    const sent = backend.expectOne('/api/orders/o1/fulfillment/start');
    expect(sent.request.responseType).toBe('text');
    sent.flush('Starting fulfillment');
    expect(answer).toBe('Starting fulfillment');
  });

  it('sends the reasons for sellers as plain text, which is what @RequestBody String reads', () => {
    TestBed.inject(AdminSellerService).suspendSeller('s1', 'Fraud').subscribe();

    const { request } = backend.expectOne('/api/admin/seller/s1/suspend');
    expect(request.serializeBody()).toBe('Fraud');
    expect(request.detectContentTypeHeader()).toBe('text/plain');
  });
});
