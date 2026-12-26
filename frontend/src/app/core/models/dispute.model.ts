import { Instant, Uuid } from './common.model';

export type DisputeStatus = 'OPEN' | 'SELLER_CONTESTED' | 'RESOLVED_BUYER' | 'RESOLVED_SELLER';

export const DISPUTE_REASONS = [
  'LATE_DELIVERY',
  'NOT_RECEIVED',
  'NOT_AS_DESCRIBED',
  'CODE_NOT_WORKING',
  'ACCOUNT_RECOVERED',
  'OTHER',
] as const;

export type DisputeReason = (typeof DISPUTE_REASONS)[number];

export interface DisputeResponse {
  id: Uuid;
  orderId: Uuid;
  buyerId: Uuid;
  sellerId: Uuid;
  status: DisputeStatus;
  reason: DisputeReason;
  buyerEvidence: string;
  sellerResponse: string | null;
  /** The buyer is refunded automatically when the seller hasn't answered by then. */
  sellerResponseDeadline: Instant;
  resolutionNote: string | null;
  createdAt: Instant;
  resolvedAt: Instant | null;
}

export interface OpenDisputeRequest {
  reason: DisputeReason;
  evidence: string;
}

export interface ContestDisputeRequest {
  response: string;
}

export interface ResolveDisputeRequest {
  note: string;
}
