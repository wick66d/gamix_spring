import { inject, Injectable } from '@angular/core';
import { Observable, of, switchMap, tap } from 'rxjs';
import { IdempotencyKeys } from '../../core/http/idempotency-keys';
import { Uuid } from '../../core/models/common.model';
import { PaymentResponse } from '../../core/models/payment.model';
import { PaymentService } from '../../core/services/payment.service';

/** Paying for an order. Decides when a click repeats the running payment and when it starts a new one. */
@Injectable({ providedIn: 'root' })
export class CheckoutService {
  private readonly payments = inject(PaymentService);
  private readonly keys = inject(IdempotencyKeys);

  /** Starts a card payment, or returns the one that is already running for this order. */
  payByCard(orderId: Uuid): Observable<PaymentResponse> {
    const action = cardPayment(orderId);
    return this.payments.startPayment(orderId, this.keys.keyFor(action)).pipe(
      switchMap((payment) => {
        if (payment.status !== 'FAILED') {
          return of(payment);
        }
        // the remembered payment has timed out since, so this click is a new attempt
        this.keys.forget(action);
        return this.payments.startPayment(orderId, this.keys.keyFor(action));
      }),
    );
  }

  payWithBalance(orderId: Uuid): Observable<PaymentResponse> {
    const action = `payment:balance:${orderId}`;
    return this.payments
      .startPaymentWithBalance(orderId, this.keys.keyFor(action))
      .pipe(tap(() => this.keys.forget(action)));
  }

  /** What the payment provider would report: the card was charged, or it was declined. */
  finishMockPayment(providerPaymentId: string, succeeded: boolean): Observable<PaymentResponse> {
    const result = succeeded
      ? this.payments.succeedMockPayment(providerPaymentId)
      : this.payments.failMockPayment(providerPaymentId);
    return result.pipe(tap((payment) => this.keys.forget(cardPayment(payment.orderId))));
  }
}

function cardPayment(orderId: Uuid): string {
  return `payment:card:${orderId}`;
}
