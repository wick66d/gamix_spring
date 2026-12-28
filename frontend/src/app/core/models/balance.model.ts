import { Currency } from './common.model';

export interface SellerBalanceResponse {
  /** Paid by buyers, held until the orders complete. */
  pending: number;
  /** Can be withdrawn or spent. Negative after a refund the seller had already withdrawn. */
  available: number;
  /** On its way to the seller. */
  payoutPending: number;
  currency: Currency;
}
