import { Component } from '@angular/core';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';

@Component({
  selector: 'app-admin',
  imports: [RouterLink, RouterLinkActive, RouterOutlet],
  template: `
    <nav class="sections on-green" aria-label="Admin">
      <a routerLink="/admin/disputes" routerLinkActive ariaCurrentWhenActive="page">Disputes</a>
      <a routerLink="/admin/orders" routerLinkActive ariaCurrentWhenActive="page">Orders</a>
      <a routerLink="/admin/refunds" routerLinkActive ariaCurrentWhenActive="page">Refunds</a>
      <a routerLink="/admin/listings" routerLinkActive ariaCurrentWhenActive="page">Listings</a>
      <a routerLink="/admin/sellers" routerLinkActive ariaCurrentWhenActive="page">Sellers</a>
      <a routerLink="/admin/catalog" routerLinkActive ariaCurrentWhenActive="page">Catalog</a>
    </nav>
    <router-outlet />
  `,
})
export class AdminComponent {}
