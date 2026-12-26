import { Component } from '@angular/core';
import { RouterLink, RouterOutlet } from '@angular/router';

@Component({
  selector: 'app-admin',
  imports: [RouterLink, RouterOutlet],
  template: `
    <nav aria-label="Admin">
      <a routerLink="/admin/disputes">Disputes</a>
      <a routerLink="/admin/refunds">Refunds</a>
      <a routerLink="/admin/listings">Listings</a>
      <a routerLink="/admin/sellers">Sellers</a>
      <a routerLink="/admin/catalog">Catalog</a>
    </nav>
    <router-outlet />
  `,
})
export class AdminComponent {}
