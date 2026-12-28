import { CurrencyPipe, DatePipe } from '@angular/common';
import { Component, input } from '@angular/core';
import { OrderAdminResponse } from '../../core/models/order.model';
import { LabelPipe } from '../../shared/label.pipe';
import { OrderIdComponent } from '../../shared/order-id.component';
import { StatusComponent } from '../../shared/status.component';

/** An order as an admin sees it: the facts, where the money is, what happens next, and everything that happened. */
@Component({
  selector: 'app-order-summary',
  imports: [CurrencyPipe, DatePipe, LabelPipe, OrderIdComponent, StatusComponent],
  templateUrl: './order-summary.component.html',
})
export class OrderSummaryComponent {
  readonly order = input.required<OrderAdminResponse>();
}
