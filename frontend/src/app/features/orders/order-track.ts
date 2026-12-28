import { Instant } from '../../core/models/common.model';
import { OrderBuyerResponse } from '../../core/models/order.model';

export interface TrackStep {
  label: string;
  /** When it happened. Missing for steps that are still ahead, and where the backend doesn't tell. */
  at: Instant | null;
}

export interface OrderTrack {
  steps: TrackStep[];
  /** Index of the step the order is at. */
  current: number;
}

const ahead = (label: string): TrackStep => ({ label, at: null });

/** The way of an order as a row of steps: what has happened so far, and what comes next if nothing goes wrong. */
export function orderTrack(order: OrderBuyerResponse): OrderTrack {
  const isTrade = order.orderItem.listingType === 'INGAMEMANUALTRADE';

  const happened: TrackStep[] = [
    { label: 'Ordered', at: order.createdAt },
    { label: 'Paid', at: order.paidAt },
    { label: 'Delivered', at: order.deliveredAt },
    { label: 'Completed', at: order.completedAt },
    { label: 'Disputed', at: order.disputedAt },
    { label: 'Refunded', at: order.refundedAt },
  ]
    .filter(({ at }) => at !== null)
    .sort((a, b) => Date.parse(a.at!) - Date.parse(b.at!));

  const next: string[] = [];
  switch (order.orderStatus) {
    case 'PENDING_PAYMENT':
    case 'PROCESSING_PAYMENT':
      next.push('Paid', ...(isTrade ? ['Started'] : []), 'Delivered', 'Completed');
      break;
    case 'CONFIRMED':
      next.push(...(isTrade ? ['Started'] : []), 'Delivered', 'Completed');
      break;
    case 'IN_FULFILLMENT':
      // a seller who wins a dispute before delivering goes back to work
      happened.push(ahead(order.disputedAt ? 'Continued' : 'Started'));
      next.push('Delivered', 'Completed');
      break;
    case 'DELIVERED':
      next.push('Completed');
      break;
    case 'DISPUTED':
      next.push('Decided');
      break;
    case 'REFUND_PENDING':
      next.push('Refunded');
      break;
    case 'CANCELLED':
      happened.push(ahead('Cancelled'));
      break;
    case 'EXPIRED':
      happened.push(ahead('Expired'));
      break;
    case 'COMPLETED':
    case 'REFUNDED':
      break;
  }

  return { steps: [...happened, ...next.map(ahead)], current: happened.length - 1 };
}
