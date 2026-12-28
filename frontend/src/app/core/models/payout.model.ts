import { Currency, Uuid } from './common.model';

export type PayoutStatus = 'REQUESTED' | 'IN_PROGRESS' | 'COMPLETED' | 'FAILED';

export interface PayoutResponse {
  id: Uuid;
  provider: string;
  providerPayoutId: string | null;
  status: PayoutStatus;
  amount: number;
  currency: Currency;
}

export interface StartPayoutRequest {
  amount: number;
}

export interface FailPayoutRequest {
  failureReason: string;
}
