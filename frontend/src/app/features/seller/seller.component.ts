import { Component } from '@angular/core';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';

@Component({
  selector: 'app-seller',
  imports: [RouterLink, RouterLinkActive, RouterOutlet],
  template: `
    <nav class="sections on-green" aria-label="Selling">
      <a
        routerLink="/seller"
        routerLinkActive
        [routerLinkActiveOptions]="{ exact: true }"
        ariaCurrentWhenActive="page"
        >Overview</a
      >
      <a routerLink="/seller/listings" routerLinkActive ariaCurrentWhenActive="page">My listings</a>
      <a routerLink="/seller/sales" routerLinkActive ariaCurrentWhenActive="page">Sales</a>
      <a routerLink="/seller/disputes" routerLinkActive ariaCurrentWhenActive="page">Disputes</a>
    </nav>
    <router-outlet />
  `,
})
export class SellerComponent {}
