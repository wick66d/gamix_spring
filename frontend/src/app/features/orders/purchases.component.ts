import { CurrencyPipe, DatePipe } from '@angular/common';
import { Component, effect, inject, input, signal, untracked } from '@angular/core';
import { Router, RouterLink } from '@angular/router';
import { Page } from '../../core/models/common.model';
import { OrderBuyerResponse } from '../../core/models/order.model';
import { OrderService } from '../../core/services/order.service';
import { LabelPipe } from '../../shared/label.pipe';
import { PagerComponent } from '../../shared/pager.component';
import { RequestState } from '../../shared/request-state';
import { toPageIndex } from '../../shared/route-inputs';

@Component({
  selector: 'app-purchases',
  imports: [CurrencyPipe, DatePipe, LabelPipe, PagerComponent, RouterLink],
  templateUrl: './purchases.component.html',
})
export class PurchasesComponent {
  private readonly orderService = inject(OrderService);
  private readonly router = inject(Router);

  readonly page = input<number, unknown>(0, { transform: toPageIndex });

  protected readonly orders = signal<Page<OrderBuyerResponse> | null>(null);
  protected readonly loading = new RequestState();

  constructor() {
    effect(() => {
      const request = this.orderService.getMyPurchases({ page: this.page(), size: 20 });
      untracked(() => this.loading.load(request, (orders) => this.orders.set(orders)));
    });
  }

  protected goToPage(page: number): void {
    void this.router.navigate([], { queryParams: { page } });
  }
}
