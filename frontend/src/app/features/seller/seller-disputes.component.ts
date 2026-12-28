import { DatePipe } from '@angular/common';
import { Component, effect, inject, input, signal, untracked } from '@angular/core';
import { Router, RouterLink } from '@angular/router';
import { Page } from '../../core/models/common.model';
import { DisputeResponse, DisputeStatus } from '../../core/models/dispute.model';
import { DisputeService } from '../../core/services/dispute.service';
import { LabelPipe } from '../../shared/label.pipe';
import { LoadingComponent } from '../../shared/loading.component';
import { PagerComponent } from '../../shared/pager.component';
import { SpriteComponent } from '../../shared/pixel/sprite.component';
import { ReasonFormComponent } from '../../shared/reason-form.component';
import { RequestState } from '../../shared/request-state';
import { toOneOf, toPageIndex } from '../../shared/route-inputs';

const STATUSES = ['OPEN', 'SELLER_CONTESTED', 'RESOLVED_BUYER', 'RESOLVED_SELLER'] as const;

@Component({
  selector: 'app-seller-disputes',
  imports: [
    DatePipe,
    LabelPipe,
    LoadingComponent,
    PagerComponent,
    ReasonFormComponent,
    RouterLink,
    SpriteComponent,
  ],
  templateUrl: './seller-disputes.component.html',
})
export class SellerDisputesComponent {
  private readonly disputeService = inject(DisputeService);
  private readonly router = inject(Router);

  readonly status = input<DisputeStatus, unknown>('OPEN', { transform: toOneOf(STATUSES) });
  readonly page = input<number, unknown>(0, { transform: toPageIndex });

  protected readonly statuses = STATUSES;
  protected readonly disputes = signal<Page<DisputeResponse> | null>(null);
  protected readonly loading = new RequestState();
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

  protected accept(dispute: DisputeResponse): void {
    this.action.submit(this.disputeService.acceptDispute(dispute.id), () => this.reload());
  }

  protected contest(dispute: DisputeResponse, response: string): void {
    this.action.submit(this.disputeService.contestDispute(dispute.id, { response }), () =>
      this.reload(),
    );
  }

  protected goToPage(page: number): void {
    void this.router.navigate([], { queryParams: { page }, queryParamsHandling: 'merge' });
  }

  private reload(): void {
    this.loading.load(
      this.disputeService.getSellerDisputes(this.status(), { page: this.page(), size: 20 }),
      (disputes) => this.disputes.set(disputes),
    );
  }
}
