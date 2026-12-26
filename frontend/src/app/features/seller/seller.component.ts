import { Component } from '@angular/core';
import { RouterLink, RouterOutlet } from '@angular/router';

@Component({
  selector: 'app-seller',
  imports: [RouterLink, RouterOutlet],
  template: `
    <nav aria-label="Selling">
      <a routerLink="/seller">Overview</a>
      <a routerLink="/seller/listings">My listings</a>
      <a routerLink="/seller/sales">Sales</a>
      <a routerLink="/seller/disputes">Disputes</a>
    </nav>
    <router-outlet />
  `,
})
export class SellerComponent {}
