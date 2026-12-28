import { Component, effect, inject, input, signal, untracked } from '@angular/core';
import { Router } from '@angular/router';
import { Uuid } from '../../core/models/common.model';
import { OrderAdminResponse } from '../../core/models/order.model';
import { AdminOrderService } from '../../core/services/admin-order.service';
import { LoadingComponent } from '../../shared/loading.component';
import { RequestState } from '../../shared/request-state';
import { OrderSummaryComponent } from './order-summary.component';

/** Finds any order by its ID. The ID is part of the address, so other pages can link to an order. */
@Component({
  selector: 'app-admin-orders',
  imports: [LoadingComponent, OrderSummaryComponent],
  templateUrl: './admin-orders.component.html',
})
export class AdminOrdersComponent {
  private readonly orderService = inject(AdminOrderService);
  private readonly router = inject(Router);

  readonly id = input<Uuid>();

  protected readonly order = signal<OrderAdminResponse | null>(null);
  protected readonly loading = new RequestState();

  constructor() {
    effect(() => {
      this.id();
      untracked(() => {
        this.order.set(null);
        this.load();
      });
    });
  }

  protected find(event: Event, text: string): void {
    event.preventDefault();
    const id = text.trim().toLowerCase();
    if (id === this.id()) {
      this.load();
    } else {
      void this.router.navigate([], { queryParams: { id } });
    }
  }

  private load(): void {
    const id = this.id();
    if (id) {
      this.loading.load(this.orderService.getOrder(id), (order) => this.order.set(order));
    }
  }
}
