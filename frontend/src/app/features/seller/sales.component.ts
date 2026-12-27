import { CurrencyPipe, DatePipe } from '@angular/common';
import { Component, effect, inject, input, signal, untracked } from '@angular/core';
import { Router, RouterLink } from '@angular/router';
import { Page } from '../../core/models/common.model';
import { OrderSellerResponse } from '../../core/models/order.model';
import { OrderService } from '../../core/services/order.service';
import { LabelPipe } from '../../shared/label.pipe';
import { LoadingComponent } from '../../shared/loading.component';
import { PagerComponent } from '../../shared/pager.component';
import { HoverAreaDirective } from '../../shared/pixel/hover-area.directive';
import { SpriteComponent } from '../../shared/pixel/sprite.component';
import { CATEGORY_SPRITES } from '../../shared/pixel/sprites';
import { VoxelComponent } from '../../shared/pixel/voxel.component';
import { RequestState } from '../../shared/request-state';
import { toOneOf, toPageIndex } from '../../shared/route-inputs';
import { isOverdue, sellerActions } from '../orders/order-rules';

/** In the order a sale goes through them. */
const SALE_STATUSES = [
  'CONFIRMED',
  'IN_FULFILLMENT',
  'DELIVERED',
  'DISPUTED',
  'COMPLETED',
  'REFUND_PENDING',
  'REFUNDED',
] as const;

type SaleStatus = (typeof SALE_STATUSES)[number];

@Component({
  selector: 'app-sales',
  imports: [
    CurrencyPipe,
    DatePipe,
    HoverAreaDirective,
    LabelPipe,
    LoadingComponent,
    PagerComponent,
    RouterLink,
    SpriteComponent,
    VoxelComponent,
  ],
  templateUrl: './sales.component.html',
})
export class SalesComponent {
  private readonly orderService = inject(OrderService);
  private readonly router = inject(Router);

  readonly status = input<SaleStatus, unknown>('CONFIRMED', { transform: toOneOf(SALE_STATUSES) });
  readonly page = input<number, unknown>(0, { transform: toPageIndex });

  protected readonly statuses = SALE_STATUSES;
  protected readonly categorySprites = CATEGORY_SPRITES;
  protected readonly sales = signal<Page<OrderSellerResponse> | null>(null);
  protected readonly loading = new RequestState();
  protected readonly action = new RequestState();
  protected readonly actionsFor = (sale: OrderSellerResponse) => sellerActions(sale);
  protected readonly isOverdue = (sale: OrderSellerResponse) => isOverdue(sale);

  constructor() {
    effect(() => {
      this.status();
      this.page();
      untracked(() => {
        this.sales.set(null);
        this.reload();
      });
    });
  }

  protected start(sale: OrderSellerResponse): void {
    this.action.submit(this.orderService.startFulfillment(sale.id), () => this.reload());
  }

  protected deliver(sale: OrderSellerResponse): void {
    this.action.submit(this.orderService.deliverOrder(sale.id), () => this.reload());
  }

  protected goToPage(page: number): void {
    void this.router.navigate([], { queryParams: { page }, queryParamsHandling: 'merge' });
  }

  private reload(): void {
    this.loading.load(
      this.orderService.getMySales(this.status(), { page: this.page(), size: 20 }),
      (sales) => this.sales.set(sales),
    );
  }
}
