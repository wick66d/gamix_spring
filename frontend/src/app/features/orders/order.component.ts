import { CurrencyPipe, DatePipe } from '@angular/common';
import { Component, computed, effect, inject, input, signal, untracked } from '@angular/core';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router } from '@angular/router';
import { Observable } from 'rxjs';
import { nullIfNotFound } from '../../core/http/null-if-not-found';
import { Uuid } from '../../core/models/common.model';
import { DisputeReason, DisputeResponse } from '../../core/models/dispute.model';
import { DeliveryCodeResponse, OrderBuyerResponse } from '../../core/models/order.model';
import { RefundResponse } from '../../core/models/refund.model';
import { DisputeService } from '../../core/services/dispute.service';
import { OrderService } from '../../core/services/order.service';
import { RefundService } from '../../core/services/refund.service';
import { LabelPipe } from '../../shared/label.pipe';
import { LoadingComponent } from '../../shared/loading.component';
import { OrderIdComponent } from '../../shared/order-id.component';
import { SpriteComponent } from '../../shared/pixel/sprite.component';
import { CATEGORY_SPRITES } from '../../shared/pixel/sprites';
import { ReasonFormComponent } from '../../shared/reason-form.component';
import { RequestState } from '../../shared/request-state';
import { SellerAccountService } from '../../shared/seller-account.service';
import { StatusComponent } from '../../shared/status.component';
import { CheckoutService } from './checkout.service';
import { buyerActions, disputeReasons, isOverdue } from './order-rules';
import { OrderTrackComponent } from './order-track.component';
import { PriceBreakdownComponent } from './price-breakdown.component';

/** One purchase from payment to refund. What it offers follows from the order's status. */
@Component({
  selector: 'app-order',
  imports: [
    CurrencyPipe,
    DatePipe,
    LabelPipe,
    LoadingComponent,
    OrderIdComponent,
    OrderTrackComponent,
    PriceBreakdownComponent,
    ReactiveFormsModule,
    ReasonFormComponent,
    SpriteComponent,
    StatusComponent,
  ],
  templateUrl: './order.component.html',
  styleUrl: './order.component.css',
})
export class OrderComponent {
  private readonly orderService = inject(OrderService);
  private readonly checkout = inject(CheckoutService);
  private readonly disputeService = inject(DisputeService);
  private readonly refundService = inject(RefundService);
  private readonly router = inject(Router);

  readonly orderId = input.required<Uuid>();

  protected readonly account = inject(SellerAccountService);
  protected readonly categorySprites = CATEGORY_SPRITES;

  protected readonly order = signal<OrderBuyerResponse | null>(null);
  protected readonly dispute = signal<DisputeResponse | null>(null);
  protected readonly refunds = signal<RefundResponse[]>([]);
  protected readonly delivery = signal<DeliveryCodeResponse | null>(null);

  protected readonly can = computed(() => {
    const order = this.order();
    return order && buyerActions(order);
  });
  protected readonly overdue = computed(() => {
    const order = this.order();
    return order !== null && isOverdue(order);
  });
  protected readonly reasons = computed(() => {
    const order = this.order();
    return order ? disputeReasons(order) : [];
  });
  /** Without the service fee, which the backend doesn't charge for a payment with the balance. */
  protected readonly balanceCoversOrder = computed(() => {
    const order = this.order();
    const balance = this.account.balance();
    return order !== null && balance !== null && balance.available >= order.lineTotal;
  });

  protected readonly loading = new RequestState();
  protected readonly loadingDispute = new RequestState();
  protected readonly loadingRefunds = new RequestState();
  protected readonly action = new RequestState();

  protected readonly disputeForm = inject(NonNullableFormBuilder).group({
    // reload() picks the first reason that fits the order
    reason: ['' as DisputeReason, Validators.required],
    evidence: ['', [Validators.required, Validators.pattern(/\S/), Validators.maxLength(2000)]],
  });

  constructor() {
    effect(() => {
      this.orderId();
      untracked(() => {
        this.order.set(null);
        this.delivery.set(null);
        this.reload();
      });
    });
  }

  protected reload(): void {
    this.loading.load(this.orderService.getBuyerOrder(this.orderId()), (order) => {
      this.order.set(order);
      const { reason } = this.disputeForm.controls;
      if (!this.reasons().includes(reason.value)) {
        reason.setValue(this.reasons()[0]);
      }
      this.loadDispute(order);
      this.loadRefunds(order);
    });
  }

  protected payByCard(): void {
    this.action.submit(
      this.checkout.payByCard(this.orderId()),
      (payment) => void this.router.navigate(['/checkout/mock', payment.providerPaymentId]),
    );
  }

  protected payWithBalance(): void {
    this.action.submit(this.checkout.payWithBalance(this.orderId()), () => {
      this.reload();
      this.account.refresh();
    });
  }

  protected cancel(): void {
    this.submit(this.orderService.cancelOrder(this.orderId()));
  }

  protected confirmDelivery(): void {
    this.submit(this.orderService.confirmDelivery(this.orderId()));
  }

  protected revealCodes(): void {
    this.action.submit(this.orderService.revealDelivery(this.orderId()), (delivery) =>
      this.delivery.set(delivery),
    );
  }

  protected openDispute(): void {
    if (this.disputeForm.invalid) {
      this.disputeForm.markAllAsTouched();
      return;
    }
    this.submit(this.disputeService.openDispute(this.orderId(), this.disputeForm.getRawValue()));
  }

  protected succeedRefund(refund: RefundResponse): void {
    this.submit(this.refundService.succeedMockRefund(refund.providerRefundId!));
  }

  protected failRefund(refund: RefundResponse, reason: string): void {
    this.submit(this.refundService.failMockRefund(refund.providerRefundId!, { reason }));
  }

  /** Every action can change the status, so the order is loaded again afterwards. */
  private submit(request: Observable<unknown>): void {
    this.action.submit(request, () => this.reload());
  }

  private loadDispute(order: OrderBuyerResponse): void {
    if (order.disputedAt === null) {
      this.dispute.set(null);
      return;
    }
    this.loadingDispute.load(
      this.disputeService.getOrderDispute(order.id).pipe(nullIfNotFound()),
      (dispute) => this.dispute.set(dispute),
    );
  }

  private loadRefunds(order: OrderBuyerResponse): void {
    if (order.orderStatus !== 'REFUND_PENDING' && order.orderStatus !== 'REFUNDED') {
      this.refunds.set([]);
      return;
    }
    this.loadingRefunds.load(this.refundService.getOrderRefunds(order.id), (refunds) =>
      this.refunds.set(refunds),
    );
  }
}
