import { CategoryType } from './catalog.model';
import { Currency, Instant, Uuid } from './common.model';
import { ListingType } from './listing.model';

export type OrderStatus =
  | 'PENDING_PAYMENT'
  | 'PROCESSING_PAYMENT'
  | 'CONFIRMED'
  | 'IN_FULFILLMENT'
  | 'DELIVERED'
  | 'COMPLETED'
  | 'EXPIRED'
  | 'CANCELLED'
  | 'DISPUTED'
  | 'REFUND_PENDING'
  | 'REFUNDED';

export type OrderActorType = 'BUYER' | 'SELLER' | 'ADMIN' | 'SYSTEM';

export type PaymentMethod = 'EXTERNAL' | 'BALANCE';

export interface BuyNowRequest {
  listingId: number;
  quantity: number;
}

export interface OrderItemResponse {
  id: Uuid;
  listingId: number;
  listingTitle: string;
  listingType: ListingType;
  sellerId: Uuid;
  sellerName: string;
  productId: number;
  productName: string;
  categoryId: number;
  categoryName: string;
  categoryType: CategoryType;
  platformId: number;
  platformName: string;
  regionId: number;
  regionName: string;
  quantity: number;
  unitPrice: number;
  lineTotal: number;
}

/** The answer to buy-now. */
export interface OrderResponse {
  id: Uuid;
  buyerId: Uuid;
  orderStatus: OrderStatus;
  currency: Currency;
  totalAmount: number;
  createdAt: Instant;
  expiresAt: Instant;
  completedAt: Instant | null;
  orderItem: OrderItemResponse;
}

export interface OrderBuyerResponse {
  id: Uuid;
  buyerId: Uuid;
  orderStatus: OrderStatus;
  paymentMethod: PaymentMethod | null;
  currency: Currency;
  lineTotal: number;
  buyerFee: number;
  buyerPercentageRate: number;
  buyerFixedRate: number;
  totalAmount: number;
  createdAt: Instant;
  /** Pay before this. */
  expiresAt: Instant;
  paidAt: Instant | null;
  /** The seller has to start before this, otherwise the buyer is refunded automatically. */
  acceptBy: Instant | null;
  /** After this the buyer may dispute for being late. The seller can still deliver. */
  deliverBy: Instant | null;
  deliveredAt: Instant | null;
  firstRevealedAt: Instant | null;
  /** The order completes by itself at this moment. */
  autoCompleteAt: Instant | null;
  completedAt: Instant | null;
  disputedAt: Instant | null;
  refundedAt: Instant | null;
  orderItem: OrderItemResponse;
}

export interface OrderSellerResponse {
  id: Uuid;
  buyerId: Uuid;
  orderStatus: OrderStatus;
  currency: Currency;
  lineTotal: number;
  commission: number;
  /** What the seller earns: lineTotal minus commission. */
  sellerNet: number;
  sellerPercentageRate: number;
  sellerFixedRate: number;
  totalAmount: number;
  createdAt: Instant;
  expiresAt: Instant;
  paidAt: Instant | null;
  acceptBy: Instant | null;
  deliverBy: Instant | null;
  deliveredAt: Instant | null;
  autoCompleteAt: Instant | null;
  completedAt: Instant | null;
  disputedAt: Instant | null;
  refundedAt: Instant | null;
  orderItem: OrderItemResponse;
}

export interface OrderStatusChangeResponse {
  fromStatus: OrderStatus | null;
  toStatus: OrderStatus;
  actorType: OrderActorType;
  actorId: Uuid | null;
  reason: string | null;
  occurredAt: Instant;
}

export interface OrderAdminResponse {
  id: Uuid;
  buyerId: Uuid;
  orderStatus: OrderStatus;
  paymentMethod: PaymentMethod | null;
  currency: Currency;
  lineTotal: number;
  buyerFee: number;
  commission: number;
  sellerNet: number;
  totalAmount: number;
  createdAt: Instant;
  paidAt: Instant | null;
  acceptBy: Instant | null;
  deliverBy: Instant | null;
  deliveredAt: Instant | null;
  /** Set when the buyer opened their codes for the first time. */
  firstRevealedAt: Instant | null;
  autoCompleteAt: Instant | null;
  completedAt: Instant | null;
  disputedAt: Instant | null;
  resolvedDisputeAt: Instant | null;
  refundStartedAt: Instant | null;
  refundedAt: Instant | null;
  orderItem: OrderItemResponse;
  statusHistory: OrderStatusChangeResponse[];
}

/** Secrets: keep them in memory only, never in storage or logs. */
export interface DeliveryCodeResponse {
  orderId: Uuid;
  codes: string[];
  firstRevealedAt: Instant;
}
