import { Component, input, signal } from '@angular/core';
import { Uuid } from '../core/models/common.model';

const SHOW_COPIED_FOR = 2000;

/** The full ID, because this is what an admin has to search for. */
@Component({
  selector: 'app-order-id',
  template: `
    <span>
      Order ID <span class="pixel" data-testid="order-id">{{ id() }}</span>
    </span>
    <button class="small" type="button" aria-live="polite" (click)="copy()">
      {{ copied() ? 'Copied' : 'Copy' }}
    </button>
  `,
  styles: `
    :host {
      display: flex;
      align-items: center;
      gap: 1rem;
    }

    .pixel {
      margin-left: 0.4rem;
      user-select: all;
    }
  `,
})
export class OrderIdComponent {
  readonly id = input.required<Uuid>();

  protected readonly copied = signal(false);

  protected async copy(): Promise<void> {
    await navigator.clipboard.writeText(this.id());
    this.copied.set(true);
    setTimeout(() => this.copied.set(false), SHOW_COPIED_FOR);
  }
}
