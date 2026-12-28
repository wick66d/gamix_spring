import { CurrencyPipe, DatePipe } from '@angular/common';
import { Component, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { IdempotencyKeys } from '../../core/http/idempotency-keys';
import { Page, Uuid } from '../../core/models/common.model';
import { OrderAdminResponse } from '../../core/models/order.model';
import { RefundResponse } from '../../core/models/refund.model';
import { AdminOrderService } from '../../core/services/admin-order.service';
import { AdminRefundService } from '../../core/services/admin-refund.service';
import { LabelPipe } from '../../shared/label.pipe';
import { LoadingComponent } from '../../shared/loading.component';
import { PagerComponent } from '../../shared/pager.component';
import { ReasonFormComponent } from '../../shared/reason-form.component';
import { RequestState } from '../../shared/request-state';
import { OrderSummaryComponent } from './order-summary.component';

/** Refunds that got stuck, and refunds for orders that were already completed. */
@Component({
  selector: 'app-admin-refunds',
  imports: [
    CurrencyPipe,
    DatePipe,
    LabelPipe,
    LoadingComponent,
    OrderSummaryComponent,
    PagerComponent,
    ReasonFormComponent,
    RouterLink,
  ],
  templateUrl: './admin-refunds.component.html',
})
export class AdminRefundsComponent {
  private readonly refundService = inject(AdminRefundService);
  private readonly orderService = inject(AdminOrderService);
  private readonly keys = inject(IdempotencyKeys);

  protected readonly failed = signal<Page<RefundResponse> | null>(null);
  protected readonly order = signal<OrderAdminResponse | null>(null);
  protected readonly started = signal<RefundResponse | null>(null);
  protected readonly loading = new RequestState();
  protected readonly loadingOrder = new RequestState();
  protected readonly action = new RequestState();

  constructor() {
    this.loadFailed(0);
  }

  protected loadFailed(page: number): void {
    this.loading.load(this.refundService.getFailedRefunds({ page, size: 20 }), (failed) =>
      this.failed.set(failed),
    );
  }

  protected retry(refund: RefundResponse): void {
    // tied to the attempt that failed, so retrying a second failure counts as new
    const action = `refund:retry:${refund.id}`;
    this.action.submit(
      this.refundService.retryRefund(refund.orderId, this.keys.keyFor(action)),
      (retried) => {
        this.keys.forget(action);
        this.started.set(retried);
        this.loadFailed(0);
      },
    );
  }

  protected findOrder(event: Event, orderId: Uuid): void {
    event.preventDefault();
    this.order.set(null);
    this.showOrder(orderId.trim());
  }

  protected refundCompleted(order: OrderAdminResponse, reason: string): void {
    const action = `refund:completed:${order.id}`;
    this.action.submit(
      this.refundService.refundCompletedOrder(order.id, { reason }, this.keys.keyFor(action)),
      (refund) => {
        this.keys.forget(action);
        this.started.set(refund);
        this.showOrder(order.id);
      },
    );
  }

  private showOrder(orderId: Uuid): void {
    this.loadingOrder.load(this.orderService.getOrder(orderId), (order) => this.order.set(order));
  }
}
