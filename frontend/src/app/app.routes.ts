import { Routes } from '@angular/router';
import { adminGuard, authGuard } from './core/auth/auth.guard';

export const routes: Routes = [
  // Shop, open to everyone
  {
    path: '',
    pathMatch: 'full',
    loadComponent: () => import('./features/catalog/home.component').then((m) => m.HomeComponent),
  },
  {
    path: 'listings/:productId/:categoryId',
    loadComponent: () =>
      import('./features/catalog/listings.component').then((m) => m.ListingsComponent),
  },
  {
    path: 'listing/:listingId',
    loadComponent: () =>
      import('./features/catalog/listing-details.component').then((m) => m.ListingDetailsComponent),
  },

  // Buyer
  {
    path: 'orders',
    canActivate: [authGuard],
    loadComponent: () =>
      import('./features/orders/purchases.component').then((m) => m.PurchasesComponent),
  },
  {
    path: 'orders/:orderId',
    canActivate: [authGuard],
    loadComponent: () => import('./features/orders/order.component').then((m) => m.OrderComponent),
  },
  {
    path: 'checkout/mock/:providerPaymentId',
    canActivate: [authGuard],
    loadComponent: () =>
      import('./features/orders/mock-checkout.component').then((m) => m.MockCheckoutComponent),
  },

  // Seller
  {
    path: 'seller',
    canActivate: [authGuard],
    loadComponent: () =>
      import('./features/seller/seller.component').then((m) => m.SellerComponent),
    children: [
      {
        path: '',
        pathMatch: 'full',
        loadComponent: () =>
          import('./features/seller/seller-overview.component').then(
            (m) => m.SellerOverviewComponent,
          ),
      },
      {
        path: 'listings',
        loadComponent: () =>
          import('./features/seller/my-listings.component').then((m) => m.MyListingsComponent),
      },
      {
        path: 'listings/new',
        loadComponent: () =>
          import('./features/seller/create-listing.component').then(
            (m) => m.CreateListingComponent,
          ),
      },
      {
        path: 'listings/:listingId',
        loadComponent: () =>
          import('./features/seller/edit-listing.component').then((m) => m.EditListingComponent),
      },
      {
        path: 'sales',
        loadComponent: () =>
          import('./features/seller/sales.component').then((m) => m.SalesComponent),
      },
      {
        path: 'disputes',
        loadComponent: () =>
          import('./features/seller/seller-disputes.component').then(
            (m) => m.SellerDisputesComponent,
          ),
      },
    ],
  },

  // Admin
  {
    path: 'admin',
    canActivate: [adminGuard],
    loadComponent: () => import('./features/admin/admin.component').then((m) => m.AdminComponent),
    children: [
      { path: '', pathMatch: 'full', redirectTo: 'disputes' },
      {
        path: 'disputes',
        loadComponent: () =>
          import('./features/admin/admin-disputes.component').then((m) => m.AdminDisputesComponent),
      },
      {
        path: 'orders',
        loadComponent: () =>
          import('./features/admin/admin-orders.component').then((m) => m.AdminOrdersComponent),
      },
      {
        path: 'refunds',
        loadComponent: () =>
          import('./features/admin/admin-refunds.component').then((m) => m.AdminRefundsComponent),
      },
      {
        path: 'listings',
        loadComponent: () =>
          import('./features/admin/admin-listings.component').then((m) => m.AdminListingsComponent),
      },
      {
        path: 'sellers',
        loadComponent: () =>
          import('./features/admin/admin-sellers.component').then((m) => m.AdminSellersComponent),
      },
      {
        path: 'catalog',
        loadComponent: () =>
          import('./features/admin/admin-catalog.component').then((m) => m.AdminCatalogComponent),
      },
    ],
  },

  { path: '**', redirectTo: '' },
];
