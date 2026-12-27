import { CurrencyPipe, DatePipe } from '@angular/common';
import { Component, input } from '@angular/core';
import { OrderAdminResponse } from '../../core/models/order.model';
import { LabelPipe } from '../../shared/label.pipe';
import { StatusComponent } from '../../shared/status.component';

/** The facts and the timeline an admin decides on. */
@Component({
  selector: 'app-order-summary',
  imports: [CurrencyPipe, DatePipe, LabelPipe, StatusComponent],
  template: `
    @let o = order();
    <div class="card">
      <div class="row">
        <h3>{{ o.orderItem.listingTitle }}</h3>
        <app-status [value]="o.orderStatus" />
      </div>
      <p>
        {{ o.orderItem.listingType | label }}, {{ o.orderItem.categoryType | label }}, sold by
        {{ o.orderItem.sellerName }}
      </p>
      <p>
        The buyer paid {{ o.totalAmount | currency: o.currency }} ({{ o.paymentMethod | label }}).
        The seller gets {{ o.sellerNet | currency: o.currency }}, Gamix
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
      <ol class="timeline">
        @for (change of o.statusHistory; track $index) {
          <li>
            <strong>{{ change.toStatus | label }}</strong>, by {{ change.actorType | label }},
            {{ change.occurredAt | date: 'medium' }}
            @if (change.reason) {
              <br />{{ change.reason }}
            }
          </li>
        }
      </ol>
    </div>
  `,
})
export class OrderSummaryComponent {
  readonly order = input.required<OrderAdminResponse>();
}
