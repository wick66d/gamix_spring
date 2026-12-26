import { Currency, Uuid } from './common.model';

export type PaymentStatus = 'NOT_STARTED' | 'PROCESSING' | 'CAPTURED' | 'FAILED' | 'REFUNDED';

export interface PaymentResponse {
  paymentId: Uuid;
  orderId: Uuid;
  provider: string;
  providerPaymentId: string | null;
  status: PaymentStatus;
  amount: number;
  currency: Currency;
  /** Null when the order was paid with the seller balance. */
  checkoutUrl: string | null;
}
