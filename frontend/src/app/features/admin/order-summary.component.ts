import { CurrencyPipe, DatePipe } from '@angular/common';
import { Component, input } from '@angular/core';
import { OrderAdminResponse } from '../../core/models/order.model';
import { LabelPipe } from '../../shared/label.pipe';

/** The facts and the timeline an admin decides on. */
@Component({
  selector: 'app-order-summary',
  imports: [CurrencyPipe, DatePipe, LabelPipe],
  template: `
    @let o = order();
    <h3>{{ o.orderItem.listingTitle }}</h3>
    <p>
      {{ o.orderStatus | label }}, {{ o.orderItem.listingType | label }},
      {{ o.orderItem.categoryType | label }}, sold by {{ o.orderItem.sellerName }}
    </p>
    <p>
      The buyer paid {{ o.totalAmount | currency: o.currency }} ({{ o.paymentMethod | label }}). The
      seller gets {{ o.sellerNet | currency: o.currency }}, Gamix
      {{ o.commission + o.buyerFee | currency: o.currency }}.
    </p>
    @if (o.orderItem.listingType === 'AUTODELIVERY') {
      <p>
        @if (o.firstRevealedAt) {
          The buyer opened the codes on {{ o.firstRevealedAt | date: 'medium' }}.
        } @else {
          The buyer never opened the codes.
        }
      </p>
    }
    <ol>
      @for (change of o.statusHistory; track $index) {
        <li>
          {{ change.occurredAt | date: 'medium' }}: {{ change.toStatus | label }}, by
          {{ change.actorType | label }}
          @if (change.reason) {
            ({{ change.reason }})
          }
        </li>
      }
    </ol>
  `,
})
export class OrderSummaryComponent {
  readonly order = input.required<OrderAdminResponse>();
}
