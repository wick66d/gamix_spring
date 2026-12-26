import { CurrencyPipe } from '@angular/common';
import { Component, effect, inject, input, signal, untracked } from '@angular/core';
import { Router, RouterLink } from '@angular/router';
import { Page } from '../../core/models/common.model';
import { ListingDTO } from '../../core/models/listing.model';
import { SellerListingService } from '../../core/services/seller-listing.service';
import { LabelPipe } from '../../shared/label.pipe';
import { PagerComponent } from '../../shared/pager.component';
import { RequestState } from '../../shared/request-state';
import { toPageIndex } from '../../shared/route-inputs';

@Component({
  selector: 'app-my-listings',
  imports: [CurrencyPipe, LabelPipe, PagerComponent, RouterLink],
  templateUrl: './my-listings.component.html',
})
export class MyListingsComponent {
  private readonly listingService = inject(SellerListingService);
  private readonly router = inject(Router);

  readonly page = input<number, unknown>(0, { transform: toPageIndex });

  protected readonly listings = signal<Page<ListingDTO> | null>(null);
  protected readonly loading = new RequestState();

  constructor() {
    effect(() => {
      const request = this.listingService.getOwnListings({ page: this.page(), size: 20 });
      untracked(() => this.loading.load(request, (listings) => this.listings.set(listings)));
    });
  }

  protected goToPage(page: number): void {
    void this.router.navigate([], { queryParams: { page } });
  }
}
