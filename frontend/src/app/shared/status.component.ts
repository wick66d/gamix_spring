import { Component, computed, input } from '@angular/core';
import { DisputeStatus } from '../core/models/dispute.model';
import { ListingStatus } from '../core/models/listing.model';
import { OrderStatus } from '../core/models/order.model';
import { PaymentStatus } from '../core/models/payment.model';
import { PayoutStatus } from '../core/models/payout.model';
import { RefundStatus } from '../core/models/refund.model';
import { SellerOnboardingStatus } from '../core/models/seller.model';
import { LabelPipe } from './label.pipe';
import { SpriteComponent } from './pixel/sprite.component';
import { SpriteName } from './pixel/sprites';

export type AnyStatus =
  | OrderStatus
  | DisputeStatus
  | RefundStatus
  | PaymentStatus
  | PayoutStatus
  | ListingStatus
  | SellerOnboardingStatus;

/** waiting: somebody still has to do something. problem: something went wrong. stopped: nothing more will happen. */
type Kind = 'waiting' | 'done' | 'problem' | 'stopped' | 'paused' | 'draft';

const KINDS: Record<AnyStatus, Kind> = {
  PENDING_PAYMENT: 'waiting',
  PROCESSING_PAYMENT: 'waiting',
  CONFIRMED: 'waiting',
  IN_FULFILLMENT: 'waiting',
  DELIVERED: 'done',
  COMPLETED: 'done',
  EXPIRED: 'stopped',
  CANCELLED: 'stopped',
  DISPUTED: 'problem',
  REFUND_PENDING: 'waiting',
  REFUNDED: 'done',

  OPEN: 'waiting',
  SELLER_CONTESTED: 'problem',
  RESOLVED_BUYER: 'done',
  RESOLVED_SELLER: 'done',

  NOT_STARTED: 'waiting',
  PROCESSING: 'waiting',
  CAPTURED: 'done',
  REQUESTED: 'waiting',
  IN_PROGRESS: 'waiting',
  FAILED: 'problem',

  DRAFT: 'draft',
  PENDING_REVIEW: 'waiting',
  REJECTED: 'problem',
  ACTIVE: 'done',
  PAUSED: 'paused',
  DELETED: 'stopped',

  VERIFIED: 'done',
  SUSPENDED: 'problem',
};

const ICONS: Record<Kind, SpriteName | null> = {
  waiting: 'hourglass',
  done: 'check',
  problem: 'bang',
  stopped: 'cross',
  paused: 'pause',
  draft: null,
};

/** The status of an order, a listing, a refund and so on, with an icon that tells how it is going. */
@Component({
  selector: 'app-status',
  imports: [LabelPipe, SpriteComponent],
  host: { class: 'badge', '[attr.data-kind]': 'kind()' },
  template: `
    @if (icon(); as icon) {
      <app-sprite [name]="icon" [size]="15" />
    }
    {{ value() | label }}
  `,
  styles: `
    :host([data-kind='done']) {
      background: var(--green-deep);
      color: white;
    }

    :host([data-kind='problem']) {
      background: var(--error-tint);
      color: var(--error);
    }

    :host([data-kind='waiting']) app-sprite {
      animation: turn 4s steps(1) infinite;
    }

    :host([data-kind='stopped']),
    :host([data-kind='draft']) {
      color: var(--quiet);
    }

    /* The hourglass is turned over now and then. */
    @keyframes turn {
      92% {
        rotate: 90deg;
      }
      96% {
        rotate: 180deg;
      }
    }
  `,
})
export class StatusComponent {
  readonly value = input.required<AnyStatus>();

  protected readonly kind = computed(() => KINDS[this.value()]);
  protected readonly icon = computed(() => ICONS[this.kind()]);
}
