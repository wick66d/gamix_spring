import { Currency, Instant, Uuid } from './common.model';

export type RefundStatus = 'REQUESTED' | 'IN_PROGRESS' | 'COMPLETED' | 'FAILED';

export interface RefundResponse {
  id: Uuid;
  orderId: Uuid;
  provider: string;
  providerRefundId: string | null;
  refundStatus: RefundStatus;
  amount: number;
  currency: Currency;
  failureReason: string | null;
  createdAt: Instant;
}

/** Why an admin refunds a completed order. */
export interface RefundReasonRequest {
  reason: string;
}

/** Why the mock provider refuses a refund. */
export interface RefundFailureReason {
  reason: string;
}
