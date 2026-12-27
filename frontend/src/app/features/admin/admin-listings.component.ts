import { CurrencyPipe } from '@angular/common';
import { Component, inject, signal } from '@angular/core';
import { Observable } from 'rxjs';
import { Page } from '../../core/models/common.model';
import { ListingDTO } from '../../core/models/listing.model';
import { AdminListingService } from '../../core/services/admin-listing.service';
import { LabelPipe } from '../../shared/label.pipe';
import { LoadingComponent } from '../../shared/loading.component';
import { PagerComponent } from '../../shared/pager.component';
import { ReasonFormComponent } from '../../shared/reason-form.component';
import { RequestState } from '../../shared/request-state';
import { StatusComponent } from '../../shared/status.component';

@Component({
  selector: 'app-admin-listings',
  imports: [
    CurrencyPipe,
    LabelPipe,
    LoadingComponent,
    PagerComponent,
    ReasonFormComponent,
    StatusComponent,
  ],
  templateUrl: './admin-listings.component.html',
})
export class AdminListingsComponent {
  private readonly listingService = inject(AdminListingService);

  protected readonly pending = signal<Page<ListingDTO> | null>(null);
  /** Any listing found by its number, to pause, resume or delete it. */
  protected readonly found = signal<ListingDTO | null>(null);
  protected readonly loading = new RequestState();
  protected readonly finding = new RequestState();
  protected readonly action = new RequestState();

  constructor() {
    this.loadPending(0);
  }

  protected loadPending(page: number): void {
    this.loading.load(this.listingService.getPendingListings({ page, size: 20 }), (pending) =>
      this.pending.set(pending),
    );
  }

  protected find(event: Event, listingId: number): void {
    event.preventDefault();
    this.found.set(null);
    this.showListing(listingId);
  }

  protected approve(listing: ListingDTO): void {
    this.submit(listing, this.listingService.approveListing(listing.id));
  }

  protected reject(listing: ListingDTO, reason: string): void {
    this.submit(listing, this.listingService.rejectListing(listing.id, { reason }));
  }

  protected pause(listing: ListingDTO, reason: string): void {
    this.submit(listing, this.listingService.pauseListing(listing.id, { reason }));
  }

  protected resume(listing: ListingDTO): void {
    this.submit(listing, this.listingService.resumeListing(listing.id));
  }

  protected delete(listing: ListingDTO, reason: string): void {
    this.submit(listing, this.listingService.deleteListing(listing.id, { reason }));
  }

  private submit(listing: ListingDTO, request: Observable<void>): void {
    this.action.submit(request, () => {
      this.loadPending(this.pending()?.number ?? 0);
      if (this.found()?.id === listing.id) {
        this.showListing(listing.id);
      }
    });
  }

  private showListing(listingId: number): void {
    this.finding.load(this.listingService.getPendingListing(listingId), (listing) =>
      this.found.set(listing),
    );
  }
}
