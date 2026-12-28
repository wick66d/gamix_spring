import { CurrencyPipe, PercentPipe } from '@angular/common';
import { Component, input } from '@angular/core';
import { OrderBuyerResponse } from '../../core/models/order.model';

/**
 * How the price of an order comes about. The amount of the commission isn't here on purpose: it comes out of the
 * seller's share, and the backend doesn't tell it to buyers.
 */
@Component({
  selector: 'app-price-breakdown',
  imports: [CurrencyPipe, PercentPipe],
  template: `
    @let o = order();
    <dl>
      <dt>{{ o.orderItem.quantity }} × {{ o.orderItem.unitPrice | currency: o.currency }}</dt>
      <dd>{{ o.lineTotal | currency: o.currency }}</dd>
      <dt>
        Service fee
        @if (o.buyerFee > 0) {
          ({{ o.buyerPercentageRate | percent: '1.0-2' }} +
          {{ o.buyerFixedRate | currency: o.currency }})
        }
      </dt>
      <dd data-testid="service-fee">{{ o.buyerFee | currency: o.currency }}</dd>
    </dl>
    <p class="total">
      Total <strong class="price">{{ o.totalAmount | currency: o.currency }}</strong>
    </p>
    <p class="meta">
      Gamix also earns a commission. The seller pays it out of this price, so it costs you nothing
      extra.
    </p>
  `,
  styles: `
    :host {
      display: grid;
      gap: 0.85rem;
    }

    dl {
      display: grid;
      grid-template-columns: minmax(0, 1fr) auto;
      gap: 0.6rem 1.5rem;
      margin: 0;
    }

    dt {
      color: var(--quiet);
    }

    dd {
      margin: 0;
      font-weight: 600;
      text-align: right;
    }

    .total {
      display: flex;
      align-items: baseline;
      justify-content: space-between;
      padding-top: 0.85rem;
      border-top: 2px dashed var(--line);
      font-weight: 650;
    }

    .price {
      color: var(--accent);
      font-size: 2rem;
    }
  `,
})
export class PriceBreakdownComponent {
  readonly order = input.required<OrderBuyerResponse>();
}
