import { ListingType } from '../../core/models/listing.model';
import {
  OrderBuyerResponse,
  OrderSellerResponse,
  OrderStatus,
} from '../../core/models/order.model';
import {
  buyerActions,
  BuyerActions,
  disputeReasons,
  isOverdue,
  sellerActions,
} from './order-rules';

const NOW = new Date('2026-12-26T10:00:00Z');
const BEFORE = '2026-12-26T09:59:59Z';
const AFTER = '2026-12-26T10:00:01Z';

function purchase(
  orderStatus: OrderStatus,
  listingType: ListingType = 'INGAMEMANUALTRADE',
  deliverBy: string | null = null,
) {
  return { orderStatus, deliverBy, orderItem: { listingType } } as OrderBuyerResponse;
}

function sale(orderStatus: OrderStatus, acceptBy: string | null = null) {
  return { orderStatus, acceptBy } as OrderSellerResponse;
}

describe('buyerActions', () => {
  // one row per status, like the state table of Order.java
  const table: Record<OrderStatus, (keyof BuyerActions)[]> = {
    PENDING_PAYMENT: ['pay', 'cancel'],
    PROCESSING_PAYMENT: ['continuePayment'],
    CONFIRMED: ['dispute'],
    IN_FULFILLMENT: ['dispute'],
    DELIVERED: ['confirmDelivery', 'dispute'],
    COMPLETED: [],
    EXPIRED: [],
    CANCELLED: [],
    DISPUTED: [],
    REFUND_PENDING: [],
    REFUNDED: [],
  };

  it.each(Object.entries(table))('%s allows %j', (status, expected) => {
    const actions = buyerActions(purchase(status as OrderStatus));

    const allowed = Object.entries(actions).filter(([, isAllowed]) => isAllowed);
    expect(allowed.map(([name]) => name).sort()).toEqual([...expected].sort());
  });

  it('shows codes only for a delivered or completed auto-delivery order', () => {
    expect(buyerActions(purchase('DELIVERED', 'AUTODELIVERY')).revealCodes).toBe(true);
    expect(buyerActions(purchase('COMPLETED', 'AUTODELIVERY')).revealCodes).toBe(true);
    expect(buyerActions(purchase('DISPUTED', 'AUTODELIVERY')).revealCodes).toBe(false);
    expect(buyerActions(purchase('REFUNDED', 'AUTODELIVERY')).revealCodes).toBe(false);
    expect(buyerActions(purchase('DELIVERED', 'INGAMEMANUALTRADE')).revealCodes).toBe(false);
  });
});

describe('sellerActions', () => {
  it('lets the seller start only before acceptBy', () => {
    expect(sellerActions(sale('CONFIRMED', AFTER), NOW)).toEqual({ start: true, deliver: false });
    expect(sellerActions(sale('CONFIRMED', NOW.toISOString()), NOW).start).toBe(false);
    expect(sellerActions(sale('CONFIRMED', BEFORE), NOW).start).toBe(false);
  });

  it('lets a late seller deliver until the buyer disputes', () => {
    expect(sellerActions(sale('IN_FULFILLMENT'), NOW).deliver).toBe(true);
    expect(sellerActions(sale('DISPUTED'), NOW).deliver).toBe(false);
  });
});

describe('late orders', () => {
  it('is overdue from deliverBy on, but only while the seller is still delivering', () => {
    expect(isOverdue(purchase('IN_FULFILLMENT', 'INGAMEMANUALTRADE', AFTER), NOW)).toBe(false);
    expect(isOverdue(purchase('IN_FULFILLMENT', 'INGAMEMANUALTRADE', NOW.toISOString()), NOW)).toBe(
      true,
    );
    expect(isOverdue(purchase('DELIVERED', 'INGAMEMANUALTRADE', BEFORE), NOW)).toBe(false);
    expect(isOverdue(purchase('IN_FULFILLMENT'), NOW)).toBe(false);
  });

  it('offers late delivery as a dispute reason only for an overdue order', () => {
    const onTime = purchase('IN_FULFILLMENT', 'INGAMEMANUALTRADE', AFTER);
    const late = purchase('IN_FULFILLMENT', 'INGAMEMANUALTRADE', BEFORE);

    expect(disputeReasons(onTime, NOW)).not.toContain('LATE_DELIVERY');
    expect(disputeReasons(late, NOW)).toContain('LATE_DELIVERY');
  });

  it('offers a broken code as a reason only when there are codes', () => {
    expect(disputeReasons(purchase('DELIVERED', 'AUTODELIVERY'), NOW)).toContain(
      'CODE_NOT_WORKING',
    );
    expect(disputeReasons(purchase('DELIVERED'), NOW)).not.toContain('CODE_NOT_WORKING');
  });
});
