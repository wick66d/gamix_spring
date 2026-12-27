import { CurrencyPipe, DatePipe } from '@angular/common';
import {
  Component,
  computed,
  effect,
  inject,
  input,
  numberAttribute,
  signal,
  untracked,
} from '@angular/core';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router } from '@angular/router';
import { forkJoin, Observable } from 'rxjs';
import { DeliveryCodeView, ListingDTO } from '../../core/models/listing.model';
import { SearchPlatform, SearchRegion } from '../../core/models/search.model';
import { SearchService } from '../../core/services/search.service';
import { SellerListingService } from '../../core/services/seller-listing.service';
import { LabelPipe } from '../../shared/label.pipe';
import { LoadingComponent } from '../../shared/loading.component';
import { ReasonFormComponent } from '../../shared/reason-form.component';
import { RequestState } from '../../shared/request-state';
import { StatusComponent } from '../../shared/status.component';

/** A listing's life: draft, review, for sale, paused. Auto-delivery listings also manage their codes here. */
@Component({
  selector: 'app-edit-listing',
  imports: [
    CurrencyPipe,
    DatePipe,
    LabelPipe,
    LoadingComponent,
    ReactiveFormsModule,
    ReasonFormComponent,
    StatusComponent,
  ],
  templateUrl: './edit-listing.component.html',
})
export class EditListingComponent {
  private readonly listingService = inject(SellerListingService);
  private readonly searchService = inject(SearchService);
  private readonly router = inject(Router);

  readonly listingId = input.required({ transform: numberAttribute });

  protected readonly listing = signal<ListingDTO | null>(null);
  /** Nothing about a listing can change while an admin is reviewing it, its codes included. */
  protected readonly canEdit = computed(() => this.listing()?.status !== 'PENDING_REVIEW');
  protected readonly codes = signal<DeliveryCodeView[]>([]);
  protected readonly platforms = signal<SearchPlatform[]>([]);
  protected readonly regions = signal<SearchRegion[]>([]);
  protected readonly loading = new RequestState();
  protected readonly loadingOptions = new RequestState();
  protected readonly loadingCodes = new RequestState();
  protected readonly action = new RequestState();

  protected readonly form = inject(NonNullableFormBuilder).group({
    title: ['', [Validators.required, Validators.minLength(8), Validators.maxLength(120)]],
    description: ['', [Validators.required, Validators.minLength(8), Validators.maxLength(2000)]],
    price: [0, Validators.min(0.01)],
    platformId: [0],
    regionId: [0],
    quantityInStock: [0, Validators.min(0)],
  });

  constructor() {
    effect(() => {
      this.listingId();
      untracked(() => this.reload());
    });
  }

  protected save(listing: ListingDTO): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }

    const { quantityInStock, ...changes } = this.form.getRawValue();
    this.action.submit(
      this.listingService.updateListing(
        listing.id,
        // the stock of an auto-delivery listing is its codes, the backend rejects a number here
        listing.listingType === 'AUTODELIVERY' ? changes : { ...changes, quantityInStock },
      ),
      (updated) => this.show(updated),
    );
  }

  protected submitForReview(): void {
    this.submit(this.listingService.submitForReview(this.listingId()));
  }

  protected pause(reason: string): void {
    this.submit(this.listingService.pauseListing(this.listingId(), { reason }));
  }

  protected resume(): void {
    this.submit(this.listingService.resumeListing(this.listingId()));
  }

  protected delete(reason: string): void {
    this.action.submit(
      this.listingService.deleteListing(this.listingId(), { reason }),
      () => void this.router.navigate(['/seller/listings']),
    );
  }

  protected uploadCodes(event: Event, field: HTMLTextAreaElement): void {
    event.preventDefault();
    const codes = field.value
      .split('\n')
      .map((code) => code.trim())
      .filter((code) => code !== '');
    if (codes.length === 0) {
      return;
    }

    this.action.submit(this.listingService.uploadCodes(this.listingId(), { codes }), () => {
      field.value = '';
      this.reload();
    });
  }

  protected removeCode(code: DeliveryCodeView): void {
    this.submit(this.listingService.removeCode(this.listingId(), code.id));
  }

  private submit(request: Observable<unknown>): void {
    this.action.submit(request, () => this.reload());
  }

  private reload(): void {
    this.loading.load(this.listingService.getOwnListing(this.listingId()), (listing) => {
      this.show(listing);
      this.loadOptions(listing.productId);
      if (listing.listingType === 'AUTODELIVERY') {
        this.loadingCodes.load(this.listingService.getCodes(listing.id), (codes) =>
          this.codes.set(codes),
        );
      }
    });
  }

  private show(listing: ListingDTO): void {
    this.listing.set(listing);
    this.form.reset({
      title: listing.title,
      description: listing.description,
      price: listing.price,
      platformId: listing.platformId,
      regionId: listing.regionId,
      quantityInStock: listing.quantityInStock,
    });
  }

  private loadOptions(productId: number): void {
    this.loadingOptions.load(
      forkJoin({
        platforms: this.searchService.getPlatforms(productId),
        regions: this.searchService.getRegions(productId),
      }),
      ({ platforms, regions }) => {
        this.platforms.set(platforms);
        this.regions.set(regions);
      },
    );
  }
}
