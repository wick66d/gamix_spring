import { CurrencyPipe } from '@angular/common';
import { Component, inject } from '@angular/core';
import { RouterLink } from '@angular/router';
import { AuthService } from './core/auth/auth.service';
import { SpriteComponent } from './shared/pixel/sprite.component';
import { SellerAccountService } from './shared/seller-account.service';

/** Who is logged in, and for sellers what they can spend. */
@Component({
  selector: 'app-account-badge',
  imports: [CurrencyPipe, RouterLink, SpriteComponent],
  template: `
    @if (auth.user(); as user) {
      <app-sprite name="player" [size]="32" />
      <div>
        <span class="unseen">Logged in as </span>
        <span class="name" [title]="user.username">{{ user.username }}</span>
        @if (account.balance(); as balance) {
          <a routerLink="/seller" title="Your seller balance">
            <span class="unseen">Your seller balance: </span
            >{{ balance.available | currency: balance.currency }}</a
          >
        }
      </div>
    }
  `,
  styles: `
    :host {
      display: flex;
      align-items: center;
      gap: 0.7rem;
      min-height: 3rem;
      padding: 0.2rem 0.9rem 0.2rem 0.7rem;
      border-radius: var(--corner);
      corner-shape: notch;
      background: var(--green-deep);
      font-size: 1rem;
      font-weight: 650;
      line-height: 1.3;
    }

    .name,
    a {
      display: block;
    }

    .name {
      overflow: hidden;
      max-width: 10rem;
      text-overflow: ellipsis;
      white-space: nowrap;
    }
  `,
})
export class AccountBadgeComponent {
  protected readonly auth = inject(AuthService);
  protected readonly account = inject(SellerAccountService);
}
