import { provideHttpClient } from '@angular/common/http';
import {
  HttpTestingController,
  provideHttpClientTesting,
  TestRequest,
} from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { PaymentResponse, PaymentStatus } from '../../core/models/payment.model';
import { CheckoutService } from './checkout.service';

const CARD_URL = '/api/payments/orders/order-1';
const BALANCE_URL = '/api/payments/orders/order-1/balance';

describe('CheckoutService', () => {
  let checkout: CheckoutService;
  let backend: HttpTestingController;

  beforeEach(() => {
    sessionStorage.clear();
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    checkout = TestBed.inject(CheckoutService);
    backend = TestBed.inject(HttpTestingController);
  });

  afterEach(() => backend.verify());

  function keyOf(request: TestRequest): string {
    return request.request.headers.get('Idempotency-Key')!;
  }

  function payment(status: PaymentStatus) {
    return { orderId: 'order-1', providerPaymentId: 'mock_1', status } as PaymentResponse;
  }

  function clickPay(status: PaymentStatus): string {
    checkout.payByCard('order-1').subscribe();
    const request = backend.expectOne(CARD_URL);
    request.flush(payment(status));
    return keyOf(request);
  }

  it('repeats the same payment while it is running', () => {
    expect(clickPay('PROCESSING')).toBe(clickPay('PROCESSING'));
  });

  it('starts a new payment after the last one was declined', () => {
    const first = clickPay('PROCESSING');

    checkout.finishMockPayment('mock_1', false).subscribe();
    backend.expectOne('/api/payments/mock/checkout/mock_1/fail').flush(payment('FAILED'));

    expect(clickPay('PROCESSING')).not.toBe(first);
  });

  it('starts a new payment at once when the remembered one has timed out', () => {
    let result: PaymentResponse | undefined;
    checkout.payByCard('order-1').subscribe((value) => (result = value));

    const remembered = backend.expectOne(CARD_URL);
    remembered.flush(payment('FAILED'));
    const retry = backend.expectOne(CARD_URL);
    retry.flush(payment('PROCESSING'));

    expect(keyOf(retry)).not.toBe(keyOf(remembered));
    expect(result?.status).toBe('PROCESSING');
  });

  it('uses another key for a balance payment, because the backend ties a key to one provider', () => {
    const cardKey = clickPay('PROCESSING');

    checkout.payWithBalance('order-1').subscribe();
    const balance = backend.expectOne(BALANCE_URL);
    balance.flush(payment('CAPTURED'));

    expect(keyOf(balance)).not.toBe(cardKey);
  });

  it('keeps the key when the answer got lost, so trying again cannot charge twice', () => {
    checkout.payByCard('order-1').subscribe({ error: () => undefined });
    const lost = backend.expectOne(CARD_URL);
    lost.error(new ProgressEvent('error'));

    expect(clickPay('PROCESSING')).toBe(keyOf(lost));
  });
});
