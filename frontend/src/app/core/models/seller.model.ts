import { Instant, Uuid } from './common.model';

export type SellerOnboardingStatus =
  'DRAFT' | 'PENDING_REVIEW' | 'VERIFIED' | 'REJECTED' | 'SUSPENDED';

export interface SellerProfileResponse {
  userId: Uuid;
  username: string;
  status: SellerOnboardingStatus;
  createdAt: Instant;
  submittedAt: Instant | null;
  verifiedAt: Instant | null;
  rejectedAt: Instant | null;
  suspendedAt: Instant | null;
  rejectionReason: string | null;
}
