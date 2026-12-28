import { CurrencyPipe } from '@angular/common';
import { Component, effect, inject, input, signal, untracked } from '@angular/core';
import { Router, RouterLink } from '@angular/router';
import { OrderBuyerResponse } from '../../core/models/order.model';
import { PaymentResponse } from '../../core/models/payment.model';
import { OrderService } from '../../core/services/order.service';
import { PaymentService } from '../../core/services/payment.service';
import { LoadingComponent } from '../../shared/loading.component';
import { HoverAreaDirective } from '../../shared/pixel/hover-area.directive';
import { VoxelComponent } from '../../shared/pixel/voxel.component';
import { RequestState } from '../../shared/request-state';
import { StatusComponent } from '../../shared/status.component';
import { CheckoutService } from './checkout.service';
import { PriceBreakdownComponent } from './price-breakdown.component';

/** Stands in for the page of a real payment provider, where the buyer would enter their card. */
@Component({
  selector: 'app-mock-checkout',
  imports: [
    CurrencyPipe,
    HoverAreaDirective,
    LoadingComponent,
    PriceBreakdownComponent,
    RouterLink,
    StatusComponent,
    VoxelComponent,
  ],
  templateUrl: './mock-checkout.component.html',
})
export class MockCheckoutComponent {
  private readonly paymentService = inject(PaymentService);
  private readonly orderService = inject(OrderService);
  private readonly checkout = inject(CheckoutService);
  private readonly router = inject(Router);

  readonly providerPaymentId = input.required<string>();

  protected readonly payment = signal<PaymentResponse | null>(null);
  /** Only for the details. Without it the buyer can still pay. */
  protected readonly order = signal<OrderBuyerResponse | null>(null);
  protected readonly loading = new RequestState();
  protected readonly loadingOrder = new RequestState();
  protected readonly action = new RequestState();

  constructor() {
    effect(() => {
      const request = this.paymentService.getMockCheckout(this.providerPaymentId());
      untracked(() =>
        this.loading.load(request, (payment) => {
          this.payment.set(payment);
          this.loadingOrder.load(this.orderService.getBuyerOrder(payment.orderId), (order) =>
            this.order.set(order),
          );
        }),
      );
    });
  }

  protected finish(succeeded: boolean): void {
    this.action.submit(
      this.checkout.finishMockPayment(this.providerPaymentId(), succeeded),
      (payment) => void this.router.navigate(['/orders', payment.orderId]),
    );
  }
}
