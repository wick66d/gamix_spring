import { OrderBuyerResponse, OrderStatus } from '../../core/models/order.model';
import { orderTrack } from './order-track';

const order = (orderStatus: OrderStatus, values: object = {}, listingType = 'INGAMEMANUALTRADE') =>
  ({
    orderStatus,
    createdAt: '2026-01-01T10:00:00Z',
    paidAt: null,
    deliveredAt: null,
    completedAt: null,
    disputedAt: null,
    refundedAt: null,
    ...values,
    orderItem: { listingType },
  }) as OrderBuyerResponse;

/** "[Ordered] Paid" means: ordered is the current step, paid comes next. */
const asText = (value: OrderBuyerResponse) => {
  const { steps, current } = orderTrack(value);
  return steps.map(({ label }, index) => (index === current ? `[${label}]` : label)).join(' ');
};

const paid = { paidAt: '2026-01-01T10:05:00Z' };
const delivered = { ...paid, deliveredAt: '2026-01-01T12:00:00Z' };

describe('orderTrack', () => {
  it('shows the whole way of a trade that is not paid yet', () => {
    expect(asText(order('PENDING_PAYMENT'))).toBe('[Ordered] Paid Started Delivered Completed');
  });

  it('has no start by the seller when the robot delivers', () => {
    expect(asText(order('PENDING_PAYMENT', {}, 'AUTODELIVERY'))).toBe(
      '[Ordered] Paid Delivered Completed',
    );
  });

  it.each<[OrderStatus, object, string]>([
    ['CONFIRMED', paid, 'Ordered [Paid] Started Delivered Completed'],
    ['IN_FULFILLMENT', paid, 'Ordered Paid [Started] Delivered Completed'],
    ['DELIVERED', delivered, 'Ordered Paid [Delivered] Completed'],
    [
      'COMPLETED',
      { ...delivered, completedAt: '2026-01-02T12:00:00Z' },
      'Ordered Paid Delivered [Completed]',
    ],
    ['CANCELLED', {}, 'Ordered [Cancelled]'],
    ['EXPIRED', {}, 'Ordered [Expired]'],
  ])('knows the way of an order that is %s', (status, values, expected) => {
    expect(asText(order(status, values))).toBe(expected);
  });

  it('leads from a dispute to a refund', () => {
    const disputed = { ...delivered, disputedAt: '2026-01-01T13:00:00Z' };

    expect(asText(order('DISPUTED', disputed))).toBe('Ordered Paid Delivered [Disputed] Decided');
    expect(asText(order('REFUND_PENDING', disputed))).toBe(
      'Ordered Paid Delivered [Disputed] Refunded',
    );
    expect(asText(order('REFUNDED', { ...disputed, refundedAt: '2026-01-03T09:00:00Z' }))).toBe(
      'Ordered Paid Delivered Disputed [Refunded]',
    );
  });

  it('puts the steps in the order they happened', () => {
    const decidedForSeller = {
      ...delivered,
      disputedAt: '2026-01-01T13:00:00Z',
      completedAt: '2026-01-02T09:00:00Z',
    };

    expect(asText(order('COMPLETED', decidedForSeller))).toBe(
      'Ordered Paid Delivered Disputed [Completed]',
    );
  });

  it('continues when the seller wins a dispute before delivering', () => {
    const disputed = { ...paid, disputedAt: '2026-01-01T11:00:00Z' };

    expect(asText(order('IN_FULFILLMENT', disputed))).toBe(
      'Ordered Paid Disputed [Continued] Delivered Completed',
    );
  });

  it('refunds an order that the seller never started', () => {
    expect(asText(order('REFUND_PENDING', paid))).toBe('Ordered [Paid] Refunded');
  });
});
