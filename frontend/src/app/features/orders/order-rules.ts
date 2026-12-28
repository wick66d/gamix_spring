import { DISPUTE_REASONS, DisputeReason } from '../../core/models/dispute.model';
import { OrderBuyerResponse, OrderSellerResponse } from '../../core/models/order.model';

// What someone can do with an order right now. These follow the state checks in Order.java, so the pages only offer
// what the backend will accept. The backend still decides: the order may have changed since it was loaded.

type AnyOrder = OrderBuyerResponse | OrderSellerResponse;

export interface BuyerActions {
  pay: boolean;
  continuePayment: boolean;
  cancel: boolean;
  revealCodes: boolean;
  confirmDelivery: boolean;
  dispute: boolean;
}

export function buyerActions({ orderStatus, orderItem }: OrderBuyerResponse): BuyerActions {
  const delivered = orderStatus === 'DELIVERED';
  return {
    pay: orderStatus === 'PENDING_PAYMENT',
    continuePayment: orderStatus === 'PROCESSING_PAYMENT',
    cancel: orderStatus === 'PENDING_PAYMENT',
    revealCodes:
      orderItem.listingType === 'AUTODELIVERY' && (delivered || orderStatus === 'COMPLETED'),
    confirmDelivery: delivered,
    // not for CONFIRMED: when the seller doesn't start in time, the order is refunded by itself
    dispute: delivered || orderStatus === 'IN_FULFILLMENT',
  };
}

export interface SellerActions {
  start: boolean;
  deliver: boolean;
}

export function sellerActions(order: OrderSellerResponse, now = new Date()): SellerActions {
  return {
    // after acceptBy the order is on its way to an automatic refund
    start:
      order.orderStatus === 'CONFIRMED' &&
      order.acceptBy !== null &&
      new Date(order.acceptBy) > now,
    // being late doesn't matter here, the seller can deliver until the buyer disputes
    deliver: order.orderStatus === 'IN_FULFILLMENT',
  };
}

export function isOverdue(order: AnyOrder, now = new Date()): boolean {
  return (
    order.orderStatus === 'IN_FULFILLMENT' &&
    order.deliverBy !== null &&
    new Date(order.deliverBy) <= now
  );
}

/**
 * The same table as in DisputeReason.java. While the seller still has time to deliver, only OTHER is left: the buyer has
 * to explain what is wrong.
 */
export function disputeReasons(order: OrderBuyerResponse, now = new Date()): DisputeReason[] {
  const delivered = order.orderStatus === 'DELIVERED';
  const overdue = isOverdue(order, now);
  return DISPUTE_REASONS.filter((reason) => {
    switch (reason) {
      case 'LATE_DELIVERY':
        return overdue;
      case 'NOT_RECEIVED':
        return delivered || overdue;
      case 'NOT_AS_DESCRIBED':
      case 'ACCOUNT_RECOVERED':
        return delivered;
      case 'CODE_NOT_WORKING':
        return delivered && order.orderItem.listingType === 'AUTODELIVERY';
      case 'OTHER':
        return true;
    }
  });
}
