import { CurrencyPipe, DatePipe } from '@angular/common';
import { Component, effect, inject, input, signal, untracked } from '@angular/core';
import { Router, RouterLink } from '@angular/router';
import { Page } from '../../core/models/common.model';
import { DisputeResponse, DisputeStatus } from '../../core/models/dispute.model';
import { OrderAdminResponse } from '../../core/models/order.model';
import { AdminDisputeService } from '../../core/services/admin-dispute.service';
import { AdminOrderService } from '../../core/services/admin-order.service';
import { LabelPipe } from '../../shared/label.pipe';
import { LoadingComponent } from '../../shared/loading.component';
import { PagerComponent } from '../../shared/pager.component';
import { SpriteComponent } from '../../shared/pixel/sprite.component';
import { ReasonFormComponent } from '../../shared/reason-form.component';
import { RequestState } from '../../shared/request-state';
import { toOneOf, toPageIndex } from '../../shared/route-inputs';
import { OrderSummaryComponent } from './order-summary.component';

/** SELLER_CONTESTED first: those wait for an admin. */
const STATUSES = ['SELLER_CONTESTED', 'OPEN', 'RESOLVED_BUYER', 'RESOLVED_SELLER'] as const;

@Component({
  selector: 'app-admin-disputes',
  imports: [
    CurrencyPipe,
    DatePipe,
    LabelPipe,
    LoadingComponent,
    OrderSummaryComponent,
    PagerComponent,
    ReasonFormComponent,
    RouterLink,
    SpriteComponent,
  ],
  templateUrl: './admin-disputes.component.html',
})
export class AdminDisputesComponent {
  private readonly disputeService = inject(AdminDisputeService);
  private readonly orderService = inject(AdminOrderService);
  private readonly router = inject(Router);

  readonly status = input<DisputeStatus, unknown>('SELLER_CONTESTED', {
    transform: toOneOf(STATUSES),
  });
  readonly page = input<number, unknown>(0, { transform: toPageIndex });

  protected readonly statuses = STATUSES;
  protected readonly disputes = signal<Page<DisputeResponse> | null>(null);
  protected readonly order = signal<OrderAdminResponse | null>(null);
  protected readonly loading = new RequestState();
  protected readonly loadingOrder = new RequestState();
  protected readonly action = new RequestState();

  constructor() {
    effect(() => {
      this.status();
      this.page();
      untracked(() => {
        this.disputes.set(null);
        this.reload();
      });
    });
  }

  /** The order of this dispute, once it was opened. An admin has to see it before they can decide. */
  protected orderOf(dispute: DisputeResponse): OrderAdminResponse | null {
    const order = this.order();
    return order?.id === dispute.orderId ? order : null;
  }

  protected showOrder(dispute: DisputeResponse): void {
    this.loadingOrder.load(this.orderService.getOrder(dispute.orderId), (order) =>
      this.order.set(order),
    );
  }

  protected resolveForBuyer(dispute: DisputeResponse, note: string): void {
    this.action.submit(this.disputeService.resolveForBuyer(dispute.id, { note }), () =>
      this.reload(),
    );
  }

  protected resolveForSeller(dispute: DisputeResponse, note: string): void {
    this.action.submit(this.disputeService.resolveForSeller(dispute.id, { note }), () =>
      this.reload(),
    );
  }

  protected goToPage(page: number): void {
    void this.router.navigate([], { queryParams: { page }, queryParamsHandling: 'merge' });
  }

  private reload(): void {
    this.order.set(null);
    this.loading.load(
      this.disputeService.getDisputes(this.status(), { page: this.page(), size: 20 }),
      (disputes) => this.disputes.set(disputes),
    );
  }
}
